package com.shoppingassistant.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ShoppingAssistantTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun shoppingStore_seedsHeavyData_andHandlesPartialAndDeletes() {
        val ctx = context()
        ctx.deleteDatabase("shopping_assistant.db")
        val store = ShoppingStore(ctx)
        store.seed()
        val snap = store.snapshot()

        assertEquals(6, snap.lists.size)
        assertEquals(49, snap.items.size)
        assertEquals(6, snap.shops.size)

        val rice = snap.items.first { it.name == "Basmati rice" }
        assertTrue(rice.isPartial)
        assertFalse(rice.purchased)
        assertEquals(0, BigDecimal("0.3").compareTo(rice.remainingAmount))
        assertEquals(0.85f, rice.progressFraction, 0.001f)

        // Update partial from 1.7 -> 1.8 -> 2.0 (complete)
        store.updatePurchaseProgress(rice.id, "1.8", false)
        val updatedRice = store.snapshot().items.first { it.id == rice.id }
        assertTrue(updatedRice.isPartial)
        assertEquals(0, BigDecimal("0.2").compareTo(updatedRice.remainingAmount))

        store.updatePurchaseProgress(rice.id, "2", true)
        val completedRice = store.snapshot().items.first { it.id == rice.id }
        assertTrue(completedRice.purchased)
        assertFalse(completedRice.isPartial)

        // Reset via toggle
        store.toggleItem(rice.id, false)
        val resetRice = store.snapshot().items.first { it.id == rice.id }
        assertFalse(resetRice.purchased)
        assertFalse(resetRice.isPartial)

        // Delete item & shop & non-inbox list (inbox stays protected)
        store.deleteItem(rice.id)
        assertNull(store.snapshot().items.firstOrNull { it.id == rice.id })

        val firstShop = snap.shops.first()
        store.deleteShop(firstShop.id)
        assertNull(store.snapshot().shops.firstOrNull { it.id == firstShop.id })

        val inbox = snap.lists.first { it.inbox }
        val customList = snap.lists.first { !it.inbox }
        store.deleteList(inbox.id)
        assertNotNull(store.snapshot().lists.firstOrNull { it.id == inbox.id })
        store.deleteList(customList.id)
        assertNull(store.snapshot().lists.firstOrNull { it.id == customList.id })
    }

    @Test
    fun quantityAndUnitParsing_handlesCombinedAndExplicitUnits() {
        assertEquals("2" to "kg", splitQuantityAndUnit("2kg", ""))
        assertEquals("1.5" to "L", splitQuantityAndUnit("1,5 L", ""))
        assertEquals("500" to "g", splitQuantityAndUnit("500", "g"))
        assertEquals("0.3", formatDecimalAmount(BigDecimal("2").subtract(BigDecimal("1.7"))))
    }

    @Test
    fun authStore_handlesSignUpSignInSwitchUpdateAndSignOut() {
        val ctx = context()
        ctx.getSharedPreferences("shopping_auth", Context.MODE_PRIVATE).edit().clear().commit()
        val auth = AuthStore(ctx)

        assertTrue(auth.signUp("", "bad", "12").isFailure)
        val first = auth.signUp("Adarsh", "adarsh@example.com", "pass123").getOrThrow()
        assertEquals("Adarsh", auth.activeAccount()?.name)

        assertTrue(auth.signUp("Adarsh", "adarsh@example.com", "pass123").isFailure)
        val second = auth.signUp("Maya", "maya@example.com", "secret").getOrThrow()
        assertEquals(second.id, auth.activeAccount()?.id)

        assertTrue(auth.signIn("adarsh@example.com", "wrong").isFailure)
        auth.signIn("adarsh@example.com", "pass123").getOrThrow()
        assertEquals(first.id, auth.activeAccount()?.id)

        auth.updateProfile(first.id, "Adarsh S", "adarsh@example.com").getOrThrow()
        assertEquals("Adarsh S", auth.activeAccount()?.name)

        auth.signOut()
        assertNull(auth.activeAccount())
    }

    @Test
    fun fullAppFlow_onboardingNavigationAppearanceTogglesPartialAndDeletes_areCrashFree() {
        val ctx = context()
        ctx.deleteDatabase("shopping_assistant.db")
        ctx.getSharedPreferences("shopping_ui", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("shopping_auth", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("shopping_family", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("shopping_reminders", Context.MODE_PRIVATE).edit().clear().commit()
        Opening.played = true

        val store = ShoppingStore(ctx)
        composeRule.setContent {
            ShoppingAssistantApp(store)
        }
        composeRule.waitForIdle()

        // 1. Onboarding step transitions
        composeRule.onNodeWithText("Make every shop simpler").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Capture ideas in one tap").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Keep every trip in reach").assertIsDisplayed()
        composeRule.onNodeWithText("Start shopping").performClick()
        composeRule.waitForIdle()

        // 2. Wait for async DB seed & Home screen with partial data
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Quick Inbox").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Quick add").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Basmati rice"))
        composeRule.onNodeWithText("Basmati rice").assertIsDisplayed()

        // Open Partial Purchase sheet & save 1.5 kg
        composeRule.onNodeWithText("Basmati rice").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("List amount: 2 kg").assertIsDisplayed()
        composeRule.onNodeWithText("Save partial (1.7 kg)").assertIsDisplayed()
        composeRule.onNodeWithText("1.5 kg").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save partial (1.5 kg)").performClick()
        composeRule.waitForIdle()

        // Delete alert confirmation on item: Cancel then Confirm
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Basmati rice"))
        composeRule.onAllNodes(hasContentDescription("Delete item")).onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasContentDescription("Delete item")).onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.waitForIdle()

        // 3. Navigate across dock tabs: Lists, Shops, Family, More
        composeRule.onNodeWithText("Lists").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Weekend market").assertIsDisplayed()

        composeRule.onNodeWithText("Shops").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Green Valley Farmers Market").assertIsDisplayed()

        composeRule.onNodeWithText("Family").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Create a household space").assertIsDisplayed()

        composeRule.onNodeWithText("More").performClick()
        composeRule.waitForIdle()

        // 4. Open What's new & Check updates
        composeRule.onNodeWithText("Check for updates").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("What's new in v${BuildConfig.VERSION_NAME}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Got it").performClick()
        composeRule.waitForIdle()

        // 5. Open Auth & Create Account
        composeRule.onNodeWithText("Sign in or create account").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Your name").performTextInput("Adarsh")
        composeRule.onNodeWithText("Email address").performTextInput("adarsh@test.com")
        composeRule.onNodeWithText("Password (4+ characters)").performTextInput("test1234")
        composeRule.onAllNodesWithText("Create account").onLast().performClick()
        composeRule.waitForIdle()

        // 6. Open Appearance & toggle Frosted top edge, Light mode, Glass styles (crash-free test!)
        composeRule.onNodeWithText("Appearance & feel").performScrollTo().performClick()
        composeRule.waitForIdle()

        fun scrollAndClick(label: String) {
            composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(label))
            composeRule.onNodeWithText(label).performClick()
            composeRule.waitForIdle()
        }

        scrollAndClick("Light")
        scrollAndClick("Frosted top edge")
        scrollAndClick("Frosted top edge")
        scrollAndClick("Lighter Liquid Glass")
        scrollAndClick("Lighter Liquid Glass")
        scrollAndClick("Solid system bars")
        scrollAndClick("Solid system bars")
        scrollAndClick("Reduce dynamic blur")
        scrollAndClick("Reduce dynamic blur")
        scrollAndClick("Reduce motion")
        scrollAndClick("Reduce motion")
        scrollAndClick("Center")
        scrollAndClick("Bottom")
        scrollAndClick("Center")
        scrollAndClick("Dark")

        // Verify unified add modal respects "Center" placement & works cleanly across Lists and Shops
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Shopping reminders").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Shopping reminders").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Shopping reminders").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pending item nudges").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pending item nudges").performClick()
        composeRule.waitForIdle()

        // Navigate back to Lists & Shops and verify unified add modals open/close smoothly
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Lists").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("New").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("New shopping list").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Shops").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Add shop").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save a shop").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Home").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun openingReveal_completesCleanlyInLightMode() {
        var done = false
        var lastDive = -1f
        composeRule.setContent {
            OpeningReveal(
                isDark = false,
                accent = Coral,
                onDive = { lastDive = it },
                onDone = { done = true },
            )
        }
        composeRule.waitUntil(5_000) { done }
        assertTrue(done)
        assertEquals(1f, lastDive, 0.001f)
    }

    @Test
    fun deviceOptimizer_adaptsByAndroidVersionHardwareAndFrameMetrics() {
        val android8 = computeAutoAppearanceProfile(
            Appearance(),
            DeviceCapabilities(sdkInt = 26, isLowRam = false, totalRamBytes = 4_000_000_000L, cores = 8),
        )
        assertEquals("Solid", android8.glass)
        assertTrue(android8.reduceBlur)
        assertTrue(android8.lightGlass)

        val android10 = computeAutoAppearanceProfile(
            Appearance(),
            DeviceCapabilities(sdkInt = 29, isLowRam = false, totalRamBytes = 6_000_000_000L, cores = 8),
        )
        assertEquals("Frosted", android10.glass)
        assertFalse(android10.reduceBlur)
        assertEquals("Glide", android10.lens)

        val android12 = computeAutoAppearanceProfile(
            Appearance(),
            DeviceCapabilities(sdkInt = 31, isLowRam = false, totalRamBytes = 8_000_000_000L, cores = 8),
        )
        assertEquals("Frosted", android12.glass)
        assertFalse(android12.lightGlass)
        assertEquals("Glide", android12.lens)

        val android15Flagship = computeAutoAppearanceProfile(
            Appearance(),
            DeviceCapabilities(sdkInt = 35, isLowRam = false, totalRamBytes = 8_000_000_000L, cores = 8),
        )
        assertEquals("Liquid Glass", android15Flagship.glass)
        assertFalse(android15Flagship.lightGlass)
        assertEquals("Stretch", android15Flagship.lens)

        val android15LowRam = computeAutoAppearanceProfile(
            Appearance(),
            DeviceCapabilities(sdkInt = 35, isLowRam = true, totalRamBytes = 2_000_000_000L, cores = 4),
        )
        assertEquals("Solid", android15LowRam.glass)
        assertTrue(android15LowRam.reduceBlur)

        val window = GlassPerformance.FrameWindow(size = 8, share = 0.25f)
        repeat(5) { assertNull(window.add(false)) }
        repeat(2) { assertNull(window.add(true)) } // 2 of 8 = 25% -> not strictly > 25%
        assertEquals(false, window.add(false))

        repeat(5) { assertNull(window.add(false)) }
        repeat(2) { assertNull(window.add(true)) }
        assertEquals(true, window.add(true)) // 3 of 8 > 25% -> slow window
    }
}
