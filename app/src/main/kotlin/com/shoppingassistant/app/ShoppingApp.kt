package com.shoppingassistant.app

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ShellGlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private sealed interface DeleteRequest {
    data class Item(val item: ShoppingItem) : DeleteRequest
    data class List(val list: ShoppingList) : DeleteRequest
    data class Shop(val shop: SavedShop) : DeleteRequest
    data class Account(val account: AuthAccount) : DeleteRequest
    data object SignOut : DeleteRequest
}

@Composable
fun ShoppingAssistantApp(store: ShoppingStore) {
    val context = LocalContext.current
    val appearanceStore = remember { AppearanceStore(context) }
    val authStore = remember { AuthStore(context) }
    var appearance by remember { mutableStateOf(appearanceStore.read()) }
    var accounts by remember { mutableStateOf(authStore.accounts()) }
    var snapshot by remember { mutableStateOf(ShoppingSnapshot(emptyList(), emptyList(), emptyList())) }
    var isInitialLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }

    val onboardingDone = remember {
        context.getSharedPreferences("shopping_ui", Context.MODE_PRIVATE).getBoolean("onboardingComplete", false)
    }
    var activePage by rememberSaveable { mutableStateOf(if (onboardingDone) "Home" else "Onboarding") }
    val pageHistory = remember { mutableStateListOf<String>() }
    var onboardingStep by rememberSaveable { mutableStateOf(0) }
    var selectedList by rememberSaveable { mutableStateOf<Long?>(null) }
    var quickAddOpen by rememberSaveable { mutableStateOf(false) }
    var partialItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var accountMenuOpen by rememberSaveable { mutableStateOf(false) }
    var whatsNewOpen by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<DeleteRequest?>(null) }
    var lastHomeBackPress by remember { mutableLongStateOf(0L) }
    var navigatingBack by remember { mutableStateOf(false) }

    val reducedMotion = appearance.reduceMotion
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appearance.theme) {
        "Light" -> false
        "System" -> systemDark
        else -> true
    }
    var openingVisible by remember { mutableStateOf(!Opening.played && !reducedMotion) }
    var openingDark by remember { mutableStateOf(systemDark) }
    var openingDive by remember { mutableFloatStateOf(if (openingVisible) 0f else 1f) }
    LaunchedEffect(Unit) { Opening.played = true }

    val scope = rememberCoroutineScope()
    val accent = Color(appearance.accent)
    val fontFamily = when (appearance.font) {
        "Serif" -> FontFamily.Serif
        "Monospace" -> FontFamily.Monospace
        "System sans" -> FontFamily.SansSerif
        else -> OutfitFamily
    }
    val weight = when (appearance.weight) {
        "Regular" -> FontWeight.Normal
        "Bold" -> FontWeight.Bold
        else -> FontWeight.SemiBold
    }
    val targetPalette = if (isDark) DarkNeutralPalette else LightNeutralPalette
    val palette = animatedPalette(targetPalette, reducedMotion)
    val activeAccount = accounts.firstOrNull { it.active }

    val view = LocalView.current
    SideEffect {
        val activity = view.context as? Activity ?: return@SideEffect
        val lightIcons = if (openingVisible) !openingDark else (activePage != "Onboarding" && !isDark)
        WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = lightIcons
            isAppearanceLightNavigationBars = lightIcons
        }
    }

    fun navigate(page: String) {
        if (page != activePage) {
            navigatingBack = false
            pageHistory.add(activePage)
            activePage = page
        }
    }

    fun goBack() {
        navigatingBack = true
        if (pageHistory.isNotEmpty()) activePage = pageHistory.removeAt(pageHistory.lastIndex)
        else activePage = "Home"
    }

    fun markOnboardingDone() {
        context.getSharedPreferences("shopping_ui", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("onboardingComplete", true)
            .apply()
    }

    fun finishOnboarding() {
        markOnboardingDone()
        navigatingBack = false
        pageHistory.clear()
        activePage = "Home"
    }

    fun updateAppearance(change: (Appearance) -> Appearance) {
        val previousTheme = appearance.theme
        appearance = change(appearance)
        appearanceStore.write(appearance)
        if (appearance.theme != previousTheme) {
            syncSystemNightMode(context, appearance.theme)
        }
    }

    fun refresh() {
        scope.launch {
            isRefreshing = true
            try {
                snapshot = withContext(Dispatchers.IO) { store.snapshot() }
                if (!reducedMotion) delay(360)
            } finally {
                isRefreshing = false
            }
        }
    }

    fun write(operation: () -> Unit) {
        scope.launch {
            withContext(Dispatchers.IO) { operation() }
            snapshot = withContext(Dispatchers.IO) { store.snapshot() }
        }
    }

    fun checkForUpdates() {
        AppPills.done(
            text = "You're up to date (v${BuildConfig.VERSION_NAME})",
            actionLabel = "What's new",
            onAction = { whatsNewOpen = true },
        )
    }

    LaunchedEffect(store) {
        try {
            val loaded = withContext(Dispatchers.IO) {
                store.seed()
                store.snapshot()
            }
            snapshot = loaded
        } finally {
            isInitialLoading = false
        }
    }

    val rootPages = remember { dockTabs.map { it.page } }
    val shouldHandleBack = quickAddOpen || partialItemId != null || whatsNewOpen ||
        accountMenuOpen || pendingDelete != null || activePage != "Onboarding" || onboardingStep > 0

    BackHandler(shouldHandleBack) {
        when {
            pendingDelete != null -> pendingDelete = null
            accountMenuOpen -> accountMenuOpen = false
            whatsNewOpen -> whatsNewOpen = false
            quickAddOpen -> quickAddOpen = false
            partialItemId != null -> partialItemId = null
            activePage == "Onboarding" -> if (onboardingStep > 0) onboardingStep--
            activePage == "Home" -> {
                val now = System.currentTimeMillis()
                if (now - lastHomeBackPress <= 2000L) (context as? Activity)?.finish()
                else {
                    lastHomeBackPress = now
                    Toast.makeText(context, "Press back again to exit", Toast.LENGTH_SHORT).show()
                }
            }
            activePage in rootPages -> {
                navigatingBack = true
                pageHistory.clear()
                activePage = "Home"
            }
            pageHistory.isNotEmpty() -> goBack()
            else -> {
                navigatingBack = true
                activePage = "Home"
            }
        }
    }

    CompositionLocalProvider(LocalUiPalette provides palette) {
        MaterialTheme(
            colorScheme = if (isDark) {
                darkColorScheme(
                    primary = accent,
                    secondary = accent,
                    background = palette.canvas,
                    surface = palette.card,
                    onSurface = palette.ink,
                )
            } else {
                lightColorScheme(
                    primary = accent,
                    secondary = accent,
                    background = palette.canvas,
                    surface = palette.card,
                    onSurface = palette.ink,
                )
            },
        ) {
            val rootHaze = rememberHazeState()
            val rootBackdrop = rememberLayerBackdrop()
            val glassOn = !appearance.reduceBlur && appearance.glass != "Solid"
            Box(Modifier.fillMaxSize().background(palette.canvas)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(palette.canvas)
                        .graphicsLayer {
                            if (openingDive < 1f) {
                                val s = 1.12f - 0.12f * (1f - (1f - openingDive) * (1f - openingDive))
                                scaleX = s
                                scaleY = s
                            }
                        },
                ) {
                AnimatedContent(
                    targetState = activePage == "Onboarding",
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                        } else if (!targetState) {
                            (fadeIn(tween(400, delayMillis = 60, easing = FastOutSlowInEasing)) +
                                scaleIn(tween(440, easing = ShellGlideEasing), initialScale = 0.96f)) togetherWith
                                (fadeOut(tween(240, easing = FastOutSlowInEasing)) +
                                    scaleOut(tween(300, easing = FastOutSlowInEasing), targetScale = 1.03f))
                        } else {
                            (fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                                scaleIn(tween(380, easing = ShellGlideEasing), initialScale = 1.03f)) togetherWith
                                (fadeOut(tween(220)) +
                                    scaleOut(tween(260), targetScale = 0.97f))
                        }
                    },
                    label = "root-onboarding-shell",
                ) { isOnboarding ->
                    if (isOnboarding) {
                        OnboardingPage(
                            step = onboardingStep,
                            accent = accent,
                            font = fontFamily,
                            reduceMotion = reducedMotion,
                            appearance = appearance,
                            onBack = { if (onboardingStep > 0) onboardingStep-- },
                            onNext = { if (onboardingStep < 2) onboardingStep++ else finishOnboarding() },
                            onSkip = ::finishOnboarding,
                            onSignIn = {
                                markOnboardingDone()
                                navigatingBack = false
                                pageHistory.clear()
                                pageHistory.add("Home")
                                activePage = "Auth"
                            },
                        )
                    } else {
                        MainAppShell(
                            haze = rootHaze,
                            backdrop = rootBackdrop,
                            activePage = activePage,
                            rootPages = rootPages,
                            hasBackStack = activePage !in rootPages && pageHistory.isNotEmpty(),
                            navigatingBack = navigatingBack,
                            snapshot = snapshot,
                            selectedList = selectedList,
                            isLoading = isInitialLoading || isRefreshing,
                            isRefreshing = isRefreshing,
                            quickAddOpen = quickAddOpen,
                            partialItem = snapshot.items.firstOrNull { it.id == partialItemId },
                            accounts = accounts,
                            activeAccount = activeAccount,
                            appearance = appearance,
                            accent = accent,
                            fontFamily = fontFamily,
                            weight = weight,
                            reducedMotion = reducedMotion,
                            context = context,
                            onRefresh = ::refresh,
                            onNavigate = ::navigate,
                            onSelectTab = { tabPage ->
                                if (tabPage != activePage) {
                                    navigatingBack = false
                                    pageHistory.clear()
                                    activePage = tabPage
                                }
                            },
                            onBack = ::goBack,
                            onOpenList = { id ->
                                selectedList = id
                                navigate("List detail")
                            },
                            onQuickAddOpen = { quickAddOpen = true },
                            onQuickAddDismiss = { quickAddOpen = false },
                            onQuickAddSave = { name, listId, quantity, unit ->
                                write { store.addItem(name, listId, quantity, unit) }
                                quickAddOpen = false
                                AppPills.done("Added $name")
                            },
                            onNewList = { name ->
                                write { store.addList(name) }
                                AppPills.done("Created $name")
                            },
                            onToggleItem = { item, value ->
                                write { store.toggleItem(item.id, value) }
                                if (value) AppPills.done("Picked up ${item.name}")
                            },
                            onPartialItem = { item -> partialItemId = item.id },
                            onPartialSave = { item, picked, purchased ->
                                write { store.updatePurchaseProgress(item.id, picked, purchased) }
                                partialItemId = null
                                val unitSuffix = if (item.unit.isNotBlank()) " ${item.unit}" else ""
                                when {
                                    picked.isBlank() -> AppPills.info("Reset ${item.name}")
                                    purchased -> AppPills.done("Completed ${item.name}")
                                    else -> AppPills.done("Saved $picked$unitSuffix of ${item.name}")
                                }
                            },
                            onPartialDismiss = { partialItemId = null },
                            onRequestDeleteItem = { item -> pendingDelete = DeleteRequest.Item(item) },
                            onRequestDeleteList = { list -> pendingDelete = DeleteRequest.List(list) },
                            onSaveShop = { name, address, capabilities ->
                                write { store.addShop(name, address, capabilities) }
                                AppPills.done("Saved $name")
                            },
                            onRequestDeleteShop = { shop -> pendingDelete = DeleteRequest.Shop(shop) },
                            onUpdateAppearance = ::updateAppearance,
                            onOpenAccountMenu = { accountMenuOpen = true },
                            onSignIn = { email, password -> authStore.signIn(email, password).also { if (it.isSuccess) accounts = authStore.accounts() } },
                            onSignUp = { name, email, password -> authStore.signUp(name, email, password).also { if (it.isSuccess) accounts = authStore.accounts() } },
                            onAuthSuccess = { acc, created ->
                                accounts = authStore.accounts()
                                AppPills.done(if (created) "Welcome, ${acc.name}" else "Signed in as ${acc.name}")
                                goBack()
                            },
                            onSwitchAccount = { id ->
                                val switched = authStore.switchTo(id)
                                accounts = authStore.accounts()
                                switched?.let { AppPills.done("Switched to ${it.name}") }
                            },
                            onUpdateProfile = { id, name, email ->
                                authStore.updateProfile(id, name, email).also {
                                    if (it.isSuccess) accounts = authStore.accounts()
                                }
                            },
                            onRequestRemoveAccount = { acc -> pendingDelete = DeleteRequest.Account(acc) },
                            onRequestSignOut = { pendingDelete = DeleteRequest.SignOut },
                            onWhatsNew = { whatsNewOpen = true },
                            onCheckUpdates = ::checkForUpdates,
                            onReplayOnboarding = {
                                onboardingStep = 0
                                if (!reducedMotion) {
                                    Opening.awaitSplashExit = false
                                    openingDark = isDark
                                    openingDive = 0f
                                    openingVisible = true
                                }
                                navigate("Onboarding")
                            },
                        )
                    }
                }

                if (accountMenuOpen) {
                    AccountMenu(
                        accounts = accounts,
                        accent = accent,
                        font = fontFamily,
                        reduceMotion = reducedMotion,
                        onDismiss = { accountMenuOpen = false },
                        onSwitch = { id ->
                            val switched = authStore.switchTo(id)
                            accounts = authStore.accounts()
                            switched?.let { AppPills.done("Switched to ${it.name}") }
                        },
                        onAddAccount = { navigate("Auth") },
                        onManageAccount = { navigate("Account") },
                        onOpenSettings = { navigate("Settings") },
                        onRequestSignOut = { pendingDelete = DeleteRequest.SignOut },
                    )
                }

                CompositionLocalProvider(
                    LocalHazeState provides rootHaze.takeIf { glassOn && activePage != "Onboarding" },
                    LocalLayerBackdrop provides rootBackdrop.takeIf { glassOn && backdropBlurSupported && activePage != "Onboarding" },
                ) {
                    if (whatsNewOpen) {
                        WhatsNewSheet(
                            appearance = appearance,
                            accent = accent,
                            font = fontFamily,
                            onDismiss = { whatsNewOpen = false },
                            onCheckUpdates = ::checkForUpdates,
                        )
                    }

                    pendingDelete?.let { req ->
                        val (title, message, label) = when (req) {
                            is DeleteRequest.Item -> Triple(
                                "Delete \"${req.item.name}\"?",
                                "This removes the item from your list.",
                                "Delete",
                            )
                            is DeleteRequest.List -> Triple(
                                "Delete \"${req.list.name}\"?",
                                "This permanently deletes the list and all its items.",
                                "Delete list",
                            )
                            is DeleteRequest.Shop -> Triple(
                                "Remove \"${req.shop.name}\"?",
                                "This removes the saved shop from this device.",
                                "Remove",
                            )
                            is DeleteRequest.Account -> Triple(
                                "Remove \"${req.account.name}\"?",
                                "This removes the saved local profile (${req.account.email}).",
                                "Remove",
                            )
                            DeleteRequest.SignOut -> Triple(
                                "Sign out?",
                                "You will switch back to guest mode until you sign in again.",
                                "Sign out",
                            )
                        }
                        ConfirmDeleteDialog(
                            title = title,
                            message = message,
                            confirmLabel = label,
                            appearance = appearance,
                            font = fontFamily,
                            onConfirm = {
                                when (req) {
                                    is DeleteRequest.Item -> {
                                        val deleted = req.item
                                        write { store.deleteItem(deleted.id) }
                                        AppPills.info(
                                            text = "Deleted ${deleted.name}",
                                            actionLabel = "Undo",
                                            onAction = {
                                                write {
                                                    store.addItem(deleted.name, deleted.listId, deleted.quantity, deleted.unit)
                                                }
                                            },
                                        )
                                    }
                                    is DeleteRequest.List -> {
                                        val deleted = req.list
                                        write { store.deleteList(deleted.id) }
                                        selectedList = null
                                        if (activePage == "List detail") goBack()
                                        AppPills.info("Deleted ${deleted.name}")
                                    }
                                    is DeleteRequest.Shop -> {
                                        val deleted = req.shop
                                        write { store.deleteShop(deleted.id) }
                                        AppPills.info(
                                            text = "Removed ${deleted.name}",
                                            actionLabel = "Undo",
                                            onAction = {
                                                write {
                                                    store.addShop(deleted.name, deleted.address, deleted.capabilities)
                                                }
                                            },
                                        )
                                    }
                                    is DeleteRequest.Account -> {
                                        authStore.removeAccount(req.account.id)
                                        accounts = authStore.accounts()
                                        AppPills.info("Removed ${req.account.name}")
                                    }
                                    DeleteRequest.SignOut -> {
                                        authStore.signOut()
                                        accounts = authStore.accounts()
                                        AppPills.info("Signed out")
                                    }
                                }
                                pendingDelete = null
                            },
                            onDismiss = { pendingDelete = null },
                        )
                    }

                    PillHost(
                        appearance = appearance,
                        accent = accent,
                        font = fontFamily,
                        reduceMotion = reducedMotion,
                        modifier = Modifier.align(Alignment.TopCenter).zIndex(6f),
                    )
                }
            }

            if (openingVisible) {
                OpeningReveal(
                    isDark = openingDark,
                    accent = accent,
                    onDive = { openingDive = it },
                    onDone = {
                        openingVisible = false
                        openingDive = 1f
                    },
                )
            }
            }
        }
    }
}

@Composable
private fun MainAppShell(
    haze: HazeState,
    backdrop: LayerBackdrop,
    activePage: String,
    rootPages: List<String>,
    hasBackStack: Boolean,
    navigatingBack: Boolean,
    snapshot: ShoppingSnapshot,
    selectedList: Long?,
    isLoading: Boolean,
    isRefreshing: Boolean,
    quickAddOpen: Boolean,
    partialItem: ShoppingItem?,
    accounts: List<AuthAccount>,
    activeAccount: AuthAccount?,
    appearance: Appearance,
    accent: Color,
    fontFamily: FontFamily,
    weight: FontWeight,
    reducedMotion: Boolean,
    context: Context,
    onRefresh: () -> Unit,
    onNavigate: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onBack: () -> Unit,
    onOpenList: (Long) -> Unit,
    onQuickAddOpen: () -> Unit,
    onQuickAddDismiss: () -> Unit,
    onQuickAddSave: (String, Long, String, String) -> Unit,
    onNewList: (String) -> Unit,
    onToggleItem: (ShoppingItem, Boolean) -> Unit,
    onPartialItem: (ShoppingItem) -> Unit,
    onPartialSave: (ShoppingItem, String, Boolean) -> Unit,
    onPartialDismiss: () -> Unit,
    onRequestDeleteItem: (ShoppingItem) -> Unit,
    onRequestDeleteList: (ShoppingList) -> Unit,
    onSaveShop: (String, String, String) -> Unit,
    onRequestDeleteShop: (SavedShop) -> Unit,
    onUpdateAppearance: ((Appearance) -> Appearance) -> Unit,
    onOpenAccountMenu: () -> Unit,
    onSignIn: (String, String) -> Result<AuthAccount>,
    onSignUp: (String, String, String) -> Result<AuthAccount>,
    onAuthSuccess: (AuthAccount, Boolean) -> Unit,
    onSwitchAccount: (String) -> Unit,
    onUpdateProfile: (String, String, String) -> Result<AuthAccount>,
    onRequestRemoveAccount: (AuthAccount) -> Unit,
    onRequestSignOut: () -> Unit,
    onWhatsNew: () -> Unit,
    onCheckUpdates: () -> Unit,
    onReplayOnboarding: () -> Unit,
) {
    val glassOn = !appearance.reduceBlur && appearance.glass != "Solid"
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val isRootTab = activePage in rootPages
    val dockAway = keyboardVisible || !isRootTab
    val canvas = Canvas

    Box(Modifier.fillMaxSize().background(canvas)) {
        // Content layer recorded for Liquid Glass / Haze. Top pills, Back button, Dock, and Sheets sit outside it.
        Box(
            Modifier
                .fillMaxSize()
                .then(if (glassOn && backdropBlurSupported) Modifier.layerBackdrop(backdrop) else Modifier)
                .background(canvas)
                .hazeSource(haze),
        ) {
            AnimatedContent(
                targetState = activePage,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(110)) togetherWith fadeOut(tween(90))
                    } else {
                        val initTab = rootPages.indexOf(initialState)
                        val targetTab = rootPages.indexOf(targetState)
                        when {
                            initTab >= 0 && targetTab >= 0 -> {
                                val dir = if (targetTab >= initTab) 1 else -1
                                (fadeIn(tween(220, delayMillis = 25, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(260, easing = ShellGlideEasing)) { w -> dir * (w / 10) }) togetherWith
                                    (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { w -> -dir * (w / 12) })
                            }
                            navigatingBack || (initTab < 0 && targetTab >= 0) -> {
                                (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(280, easing = ShellGlideEasing)) { w -> -w / 6 }) togetherWith
                                    (fadeOut(tween(190, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { w -> w / 4 })
                            }
                            else -> {
                                (fadeIn(tween(240, delayMillis = 20, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(280, easing = ShellGlideEasing)) { w -> w / 4 }) togetherWith
                                    (fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { w -> -w / 7 })
                            }
                        }
                    }
                },
                label = "page-transition",
            ) { page ->
                when (page) {
                    "Home" -> PullRefreshContent(isRefreshing, onRefresh) {
                        HomePage(
                            data = snapshot,
                            account = activeAccount,
                            isLoading = isLoading,
                            reduceMotion = reducedMotion,
                            accent = accent,
                            font = fontFamily,
                            weight = weight,
                            onQuickAdd = onQuickAddOpen,
                            onLists = { onSelectTab("Lists") },
                            onShop = { onNavigate("Smart shop") },
                            onOpenList = onOpenList,
                            onToggle = onToggleItem,
                            onPartial = onPartialItem,
                            onRequestDeleteItem = onRequestDeleteItem,
                        )
                    }
                    "Lists" -> PullRefreshContent(isRefreshing, onRefresh) {
                        ListsPage(
                            data = snapshot,
                            isLoading = isLoading,
                            appearance = appearance,
                            accent = accent,
                            font = fontFamily,
                            weight = weight,
                            onQuickAdd = onQuickAddOpen,
                            onNewList = onNewList,
                            onOpenList = onOpenList,
                        )
                    }
                    "List detail" -> PullRefreshContent(isRefreshing, onRefresh) {
                        ListDetailPage(
                            data = snapshot,
                            listId = selectedList,
                            isLoading = isLoading,
                            reduceMotion = reducedMotion,
                            accent = accent,
                            font = fontFamily,
                            weight = weight,
                            onAdd = onQuickAddOpen,
                            onToggle = onToggleItem,
                            onPartial = onPartialItem,
                            onRequestDeleteItem = onRequestDeleteItem,
                            onRequestDeleteList = onRequestDeleteList,
                        )
                    }
                    "Shops" -> PullRefreshContent(isRefreshing, onRefresh) {
                        ShopsPage(
                            data = snapshot,
                            isLoading = isLoading,
                            appearance = appearance,
                            accent = accent,
                            font = fontFamily,
                            weight = weight,
                            onSave = onSaveShop,
                            onRequestDeleteShop = onRequestDeleteShop,
                        )
                    }
                    "Family" -> FamilyPage(context, appearance, accent, fontFamily, weight)
                    "More" -> MorePage(
                        account = activeAccount,
                        accent = accent,
                        font = fontFamily,
                        weight = weight,
                        onAuth = { onNavigate("Auth") },
                        onAccount = { onNavigate("Account") },
                        onSettings = { onNavigate("Settings") },
                        onSearch = { onNavigate("Search") },
                        onReminders = { onNavigate("Reminders") },
                        onWhatsNew = onWhatsNew,
                        onCheckUpdates = onCheckUpdates,
                        onReplay = onReplayOnboarding,
                    )
                    "Settings" -> SettingsPage(
                        appearance = appearance,
                        accent = accent,
                        font = fontFamily,
                        weight = weight,
                        onChange = onUpdateAppearance,
                        onCheckUpdates = onCheckUpdates,
                        onWhatsNew = onWhatsNew,
                    )
                    "Search" -> PullRefreshContent(isRefreshing, onRefresh) {
                        SearchPage(
                            data = snapshot,
                            isLoading = isLoading,
                            reduceMotion = reducedMotion,
                            accent = accent,
                            font = fontFamily,
                            weight = weight,
                            onOpenList = onOpenList,
                            onQuickAdd = onQuickAddOpen,
                            onToggle = onToggleItem,
                            onPartial = onPartialItem,
                            onRequestDeleteItem = onRequestDeleteItem,
                        )
                    }
                    "Smart shop" -> PullRefreshContent(isRefreshing, onRefresh) {
                        SmartShopPage(
                            data = snapshot,
                            isLoading = isLoading,
                            reduceMotion = reducedMotion,
                            accent = accent,
                            font = fontFamily,
                            weight = weight,
                            onBack = onBack,
                            onToggle = onToggleItem,
                            onPartial = onPartialItem,
                            onRequestDeleteItem = onRequestDeleteItem,
                        )
                    }
                    "Reminders" -> RemindersPage(context, reducedMotion, accent, fontFamily, weight)
                    "Auth" -> AuthPage(
                        existingAccountsCount = accounts.size,
                        accent = accent,
                        font = fontFamily,
                        weight = weight,
                        onSignIn = onSignIn,
                        onSignUp = onSignUp,
                        onGuest = onBack,
                        onSuccess = onAuthSuccess,
                    )
                    "Account" -> AccountPage(
                        accounts = accounts,
                        accent = accent,
                        font = fontFamily,
                        weight = weight,
                        onSwitch = onSwitchAccount,
                        onUpdateProfile = onUpdateProfile,
                        onRequestRemove = onRequestRemoveAccount,
                        onRequestSignOut = onRequestSignOut,
                        onAddAccount = { onNavigate("Auth") },
                    )
                    else -> HomePage(
                        data = snapshot,
                        account = activeAccount,
                        isLoading = isLoading,
                        reduceMotion = reducedMotion,
                        accent = accent,
                        font = fontFamily,
                        weight = weight,
                        onQuickAdd = onQuickAddOpen,
                        onLists = { onSelectTab("Lists") },
                        onShop = { onNavigate("Smart shop") },
                        onOpenList = onOpenList,
                        onToggle = onToggleItem,
                        onPartial = onPartialItem,
                        onRequestDeleteItem = onRequestDeleteItem,
                    )
                }
            }
        }

        CompositionLocalProvider(
            LocalHazeState provides haze.takeIf { glassOn },
            LocalLayerBackdrop provides backdrop.takeIf { glassOn && backdropBlurSupported },
        ) {
            TopEdgeFrost(appearance, Modifier.align(Alignment.TopCenter).zIndex(1f))
            SystemBarBackdrops(appearance)

            // OpenTune-style grouped top-right GlassPill on root tabs
            AnimatedVisibility(
                visible = isRootTab,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 8.dp, end = 16.dp)
                    .zIndex(2f),
                enter = if (reducedMotion) fadeIn(tween(80)) else fadeIn(tween(200, delayMillis = 50)),
                exit = if (reducedMotion) fadeOut(tween(80)) else fadeOut(tween(150)),
            ) {
                GlassPill(appearance) {
                    AnimatedContent(
                        targetState = activePage == "Home",
                        transitionSpec = {
                            if (reducedMotion) fadeIn(tween(80)) togetherWith fadeOut(tween(80))
                            else (fadeIn(tween(180, delayMillis = 50)) togetherWith fadeOut(tween(120)))
                                .using(SizeTransform(clip = false) { _, _ -> tween(280, easing = ShellGlideEasing) })
                        },
                        label = "grouped-pill-actions",
                    ) { isHome ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlassPillAction(Icons.Rounded.Search, "Search", onClick = { onNavigate("Search") })
                            if (isHome) {
                                GlassPillAction(Icons.Rounded.NotificationsNone, "Reminders", onClick = { onNavigate("Reminders") })
                            }
                        }
                    }
                    Spacer(Modifier.width(2.dp))
                    AccountPillAvatar(
                        account = activeAccount,
                        accent = accent,
                        font = fontFamily,
                        onClick = onOpenAccountMenu,
                    )
                }
            }

            // OpenTune-style floating top-left GlassBackButton on sub-pages
            AnimatedVisibility(
                visible = !isRootTab && hasBackStack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 8.dp, start = 16.dp)
                    .zIndex(2f),
                enter = if (reducedMotion) fadeIn(tween(80)) else fadeIn(tween(200)) + scaleIn(tween(220), initialScale = 0.88f),
                exit = if (reducedMotion) fadeOut(tween(80)) else fadeOut(tween(140)) + scaleOut(tween(160), targetScale = 0.88f),
            ) {
                FloatingBackButton(appearance = appearance, onBack = onBack)
            }

            BottomDock(
                activePage = activePage,
                dockAway = dockAway,
                accent = accent,
                font = fontFamily,
                appearance = appearance,
                onTab = onSelectTab,
                onQuickAdd = onQuickAddOpen,
                modifier = Modifier.align(Alignment.BottomCenter).zIndex(2f),
            )

            AnimatedVisibility(
                visible = quickAddOpen,
                enter = fadeIn(tween(if (reducedMotion) 100 else 200)),
                exit = fadeOut(tween(if (reducedMotion) 90 else 170)),
                modifier = Modifier.zIndex(4f),
            ) {
                QuickAddLayer(
                    lists = snapshot.lists,
                    preferredList = selectedList,
                    appearance = appearance,
                    accent = accent,
                    font = fontFamily,
                    onDismiss = onQuickAddDismiss,
                    onSave = onQuickAddSave,
                )
            }

            var retainedPartialItem by remember { mutableStateOf<ShoppingItem?>(null) }
            LaunchedEffect(partialItem) {
                if (partialItem != null) retainedPartialItem = partialItem
            }
            val shownPartial = partialItem ?: retainedPartialItem
            AnimatedVisibility(
                visible = partialItem != null && shownPartial != null,
                enter = fadeIn(tween(if (reducedMotion) 100 else 200)),
                exit = fadeOut(tween(if (reducedMotion) 90 else 170)),
                modifier = Modifier.zIndex(4f),
            ) {
                shownPartial?.let { current ->
                    PartialPurchaseLayer(
                        item = current,
                        appearance = appearance,
                        accent = accent,
                        font = fontFamily,
                        onDismiss = onPartialDismiss,
                        onSave = { picked, purchased -> onPartialSave(current, picked, purchased) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PullRefreshContent(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = rememberPullToRefreshState()
    val haptics = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    var pulled by remember { mutableStateOf(false) }

    LaunchedEffect(isRefreshing) { if (!isRefreshing) pulled = false }
    val showing = isRefreshing && pulled
    val loading by rememberUpdatedState(showing)

    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction >= 1f }.distinctUntilChanged().collect { past ->
            if (past && !loading) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    var tucked by remember { mutableStateOf(false) }
    val tuck by animateFloatAsState(if (tucked) 1f else 0f, tween(220), label = "tuck")
    LaunchedEffect(showing) { if (!showing) tucked = false }
    val watchScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (loading && available.y < 0f) tucked = true
                return Offset.Zero
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = showing,
        onRefresh = {
            pulled = true
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onRefresh()
        },
        state = state,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            NeedCueMarkIndicator(
                state = state,
                refreshing = showing,
                accent = accent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer { alpha = 1f - tuck },
            )
        },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .nestedScroll(watchScroll)
                .graphicsLayer {
                    val f = state.distanceFraction
                    translationY = (1f - tuck) * 72.dp.toPx() * (if (f <= 1f) f else 1f + (1f - 1f / f) * 0.6f)
                },
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NeedCueMarkIndicator(
    state: PullToRefreshState,
    refreshing: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val mark = remember { needcueMarkPath() }
    val faint = Ink.copy(alpha = 0.22f)
    val pop = remember { Animatable(0f) }

    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction >= 1f }.distinctUntilChanged().collect { past ->
            if (past) {
                pop.snapTo(1f)
                pop.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 500f))
            }
        }
    }

    val swayClock = if (refreshing) {
        rememberInfiniteTransition(label = "refresh-mark").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1_100, easing = LinearEasing), RepeatMode.Restart),
            label = "sway",
        )
    } else null

    ComposeCanvas(
        modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 18.dp)
            .size(width = 52.dp, height = 40.dp)
            .graphicsLayer {
                val f = state.distanceFraction.coerceIn(0f, 1.6f)
                alpha = (f * 1.6f).coerceIn(0f, 1f)
                val grow = 0.55f + 0.45f * f.coerceAtMost(1f) + 0.1f * (f - 1f).coerceAtLeast(0f) + 0.18f * pop.value
                scaleX = grow
                scaleY = grow
                translationY = -20.dp.toPx() * (1f - f.coerceAtMost(1f))
            },
    ) {
        val mw = MARK_RIGHT - MARK_LEFT
        val mh = MARK_BOTTOM - MARK_TOP
        val s = minOf(size.width / mw, size.height / mh)
        val ox = (size.width - mw * s) / 2f - MARK_LEFT * s
        val oy = (size.height - mh * s) / 2f - MARK_TOP * s
        val t = swayClock?.value ?: 0f
        val fill = if (refreshing) 1f else state.distanceFraction.coerceIn(0f, 1f)
        val sway = if (refreshing) 1f + 0.12f * kotlin.math.sin(2f * kotlin.math.PI.toFloat() * t) else 1f

        translate(ox, oy) {
            scale(s, s, pivot = Offset.Zero) {
                scale(1f, sway, pivot = Offset((MARK_LEFT + MARK_RIGHT) / 2f, (MARK_TOP + MARK_BOTTOM) / 2f)) {
                    drawPath(mark, faint)
                    clipRect(right = MARK_LEFT + mw * fill) {
                        drawPath(
                            mark,
                            Brush.horizontalGradient(
                                listOf(accent, accent.copy(alpha = 0.78f)),
                                startX = MARK_LEFT,
                                endX = MARK_RIGHT,
                            ),
                        )
                    }
                    if (refreshing) {
                        val x = MARK_LEFT - 20f + (mw + 40f) * t
                        drawPath(
                            mark,
                            Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0f)),
                                start = Offset(x - 12f, 36f),
                                end = Offset(x + 12f, 72f),
                            ),
                        )
                    }
                }
            }
        }
    }
}
