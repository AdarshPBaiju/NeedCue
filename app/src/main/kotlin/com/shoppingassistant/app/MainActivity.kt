package com.shoppingassistant.app

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

internal fun syncSystemNightMode(context: Context, theme: String) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val mode = when (theme) {
        "Light" -> UiModeManager.MODE_NIGHT_NO
        "Dark" -> UiModeManager.MODE_NIGHT_YES
        else -> UiModeManager.MODE_NIGHT_AUTO
    }
    runCatching {
        context.getSystemService(UiModeManager::class.java)?.setApplicationNightMode(mode)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        GlassPerformance.init(applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!Opening.played) {
                Opening.awaitSplashExit = true
            }
            splashScreen.setOnExitAnimationListener { splashView ->
                splashView.remove()
                Opening.awaitSplashExit = false
            }
        }
        setContent { ShoppingAssistantApp(ShoppingStore(applicationContext)) }
    }

    override fun onStart() {
        super.onStart()
        GlassPerformance.watch(this)
    }

    override fun onStop() {
        super.onStop()
        GlassPerformance.unwatch(this)
    }
}
