package com.shoppingassistant.app

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal data class DeviceCapabilities(
    val sdkInt: Int,
    val isLowRam: Boolean,
    val totalRamBytes: Long,
    val cores: Int,
)

/**
 * Computes optimal default [Appearance] flags for any Android version (API 26–36+)
 * and hardware tier without overriding choices the user has explicitly changed.
 */
internal fun computeAutoAppearanceProfile(
    base: Appearance,
    caps: DeviceCapabilities,
): Appearance {
    val lowRam = caps.isLowRam || (caps.totalRamBytes in 1L until 3_200_000_000L)
    val midRam = caps.totalRamBytes in 1L until 4_800_000_000L
    val lowCoreCount = caps.cores in 1..4

    return when {
        // Android 8–9 or Go/low-RAM devices: disable live backdrop blur cleanly for consistent 60fps.
        caps.sdkInt < Build.VERSION_CODES.Q || lowRam -> base.copy(
            glass = "Solid",
            lightGlass = true,
            frostedEdge = false,
            reduceBlur = true,
            lens = "Glide",
        )
        // Android 10–11: Haze software/blur fallback path — lighter blur & smooth Glide lens.
        caps.sdkInt < Build.VERSION_CODES.S -> base.copy(
            glass = "Frosted",
            lightGlass = true,
            frostedEdge = true,
            reduceBlur = false,
            lens = "Glide",
        )
        // Android 12–12L: RenderEffect blur is hardware-accelerated, AGSL shader lens is unavailable.
        caps.sdkInt < Build.VERSION_CODES.TIRAMISU -> base.copy(
            glass = "Frosted",
            lightGlass = midRam || lowCoreCount,
            frostedEdge = true,
            reduceBlur = false,
            lens = "Glide",
        )
        // Android 13+ (including 14/15/16+): Full Liquid Glass, auto-lightened on modest RAM/cores.
        else -> base.copy(
            glass = "Liquid Glass",
            lightGlass = midRam || lowCoreCount,
            frostedEdge = true,
            reduceBlur = false,
            lens = "Stretch",
        )
    }
}

/**
 * Dynamic runtime + startup optimizer across Android 8 through Android 16+.
 *
 * 1. On first launch, adapts glass/blur/lens defaults based on OS API level, RAM, and CPU cores.
 * 2. During active use on API 26+, observes real frame durations against the display's refresh
 *    rate (60/90/120Hz) and promotes `autoLite` if glass consistently drops frames.
 * 3. Manual Settings choices always take priority over auto-tuning.
 */
internal object GlassPerformance {
    var autoLite by mutableStateOf(false)
        private set

    var isAutoTuned by mutableStateOf(false)
        private set

    @Volatile
    var glassShowing: Int = 0

    private var manuallyChosen = false
    private var prefs: SharedPreferences? = null
    private var thread: HandlerThread? = null
    private var listener: Window.OnFrameMetricsAvailableListener? = null

    fun init(context: Context) {
        val p = context.getSharedPreferences("glass", Context.MODE_PRIVATE)
        prefs = p
        autoLite = p.getBoolean("autoLite", false)
        manuallyChosen = p.getBoolean("chosen", false)
        isAutoTuned = autoLite && !manuallyChosen

        val uiPrefs = context.getSharedPreferences("shopping_ui", Context.MODE_PRIVATE)
        if (!uiPrefs.getBoolean("deviceOptimized", false)) {
            val am = context.getSystemService(ActivityManager::class.java)
            val memInfo = ActivityManager.MemoryInfo()
            runCatching { am?.getMemoryInfo(memInfo) }
            val caps = DeviceCapabilities(
                sdkInt = Build.VERSION.SDK_INT,
                isLowRam = am?.isLowRamDevice == true,
                totalRamBytes = memInfo.totalMem,
                cores = Runtime.getRuntime().availableProcessors(),
            )
            val store = AppearanceStore(context)
            val tuned = computeAutoAppearanceProfile(store.read(), caps)
            store.write(tuned)
            uiPrefs.edit().putBoolean("deviceOptimized", true).apply()
            if (tuned.lightGlass && !manuallyChosen) {
                autoLite = true
                isAutoTuned = true
                p.edit().putBoolean("autoLite", true).apply()
            }
        }
    }

    fun chooseLightGlass(enabled: Boolean) {
        manuallyChosen = true
        autoLite = enabled
        isAutoTuned = false
        prefs?.edit()?.putBoolean("autoLite", enabled)?.putBoolean("chosen", true)?.apply()
    }

    private fun promoteAutoLite() {
        if (autoLite || manuallyChosen) return
        autoLite = true
        isAutoTuned = true
        prefs?.edit()?.putBoolean("autoLite", true)?.apply()
    }

    fun watch(activity: Activity) {
        if (autoLite || manuallyChosen || listener != null) return
        val bgThread = thread ?: HandlerThread("needcue-glass-frames").also { it.start(); thread = it }
        val handler = Handler(bgThread.looper)

        @Suppress("DEPRECATION")
        val hz = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) activity.display?.refreshRate
            else activity.windowManager.defaultDisplay.refreshRate
        }.getOrNull()?.takeIf { it > 1f } ?: 60f

        val lateNs = (1_000_000_000f / hz * 1.5f).toLong()
        val window = FrameWindow(SAMPLE_FRAMES, SLOW_SHARE)
        var consecutiveSlowWindows = 0

        val frameListener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
            if (glassShowing <= 0) return@OnFrameMetricsAvailableListener
            if (metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L) return@OnFrameMetricsAvailableListener
            val isSlowWindow = window.add(metrics.getMetric(FrameMetrics.TOTAL_DURATION) > lateNs)
                ?: return@OnFrameMetricsAvailableListener
            consecutiveSlowWindows = if (isSlowWindow) consecutiveSlowWindows + 1 else 0
            if (consecutiveSlowWindows >= CONSECUTIVE_WINDOWS) {
                activity.runOnUiThread {
                    promoteAutoLite()
                    unwatch(activity)
                }
            }
        }
        listener = frameListener
        runCatching { activity.window.addOnFrameMetricsAvailableListener(frameListener, handler) }
    }

    fun unwatch(activity: Activity) {
        val current = listener ?: return
        listener = null
        runCatching { activity.window.removeOnFrameMetricsAvailableListener(current) }
    }

    internal class FrameWindow(private val size: Int, private val share: Float) {
        private var count = 0
        private var late = 0

        fun add(wasLate: Boolean): Boolean? {
            count++
            if (wasLate) late++
            if (count < size) return null
            val slow = late > size * share
            count = 0
            late = 0
            return slow
        }
    }

    private const val SAMPLE_FRAMES = 90
    private const val SLOW_SHARE = 0.25f
    private const val CONSECUTIVE_WINDOWS = 3
}
