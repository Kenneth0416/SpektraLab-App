package app.spektralab.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import app.spektralab.MainActivity
import app.spektralab.R
import app.spektralab.engine.Look
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class CameraToolsDismissLogicTest {
    @Test
    fun backHandlerOnlyInterceptsWhenToolsOpenWithoutHigherPriorityOverlays() {
        assertTrue(shouldDismissCameraToolsOnBack(toolsOpen = true, activeSheet = Sheet.NONE, coffeePrompt = false, settingsOpen = false))
        assertFalse(shouldDismissCameraToolsOnBack(toolsOpen = false, activeSheet = Sheet.NONE, coffeePrompt = false, settingsOpen = false))
        Sheet.entries.filter { it != Sheet.NONE }.forEach { sheet ->
            assertFalse(shouldDismissCameraToolsOnBack(toolsOpen = true, activeSheet = sheet, coffeePrompt = false, settingsOpen = false))
        }
        assertFalse(shouldDismissCameraToolsOnBack(toolsOpen = true, activeSheet = Sheet.NONE, coffeePrompt = true, settingsOpen = false))
        assertFalse(shouldDismissCameraToolsOnBack(toolsOpen = true, activeSheet = Sheet.NONE, coffeePrompt = false, settingsOpen = true))
    }

    @Test
    fun viewfinderTapDismissesOnlyInOverlayMode() {
        assertTrue(shouldDismissCameraToolsOnViewfinderTap(toolsOpen = true, waistLevel = false))
        assertFalse(shouldDismissCameraToolsOnViewfinderTap(toolsOpen = false, waistLevel = false))
        assertFalse(shouldDismissCameraToolsOnViewfinderTap(toolsOpen = true, waistLevel = true))
        assertFalse(shouldDismissCameraToolsOnViewfinderTap(toolsOpen = false, waistLevel = true))
    }

    @Test
    fun swipeDismissThresholdAndVelocityJudgement() {
        val threshold = 56f
        assertTrue(shouldDismissToolDeckSwipe(ToolDeckDismissDirection.DOWN, 56f, 0f, threshold))
        assertTrue(shouldDismissToolDeckSwipe(ToolDeckDismissDirection.RIGHT, 72f, 10f, threshold))
        assertTrue(shouldDismissToolDeckSwipe(ToolDeckDismissDirection.DOWN, 24f, 600f, threshold))
        assertFalse(shouldDismissToolDeckSwipe(ToolDeckDismissDirection.DOWN, 40f, 100f, threshold))
        assertFalse(shouldDismissToolDeckSwipe(ToolDeckDismissDirection.RIGHT, 10f, 800f, threshold))
        assertFalse(shouldDismissToolDeckSwipe(ToolDeckDismissDirection.DOWN, -20f, 800f, threshold))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class ToolDeckDismissUiTest {
    @get:Rule val rule = createComposeRule()

    private fun appState(): AppState = AppState(ApplicationProvider.getApplicationContext<Application>())

    @Test
    fun editorToolDeckWithoutDismissCallbackRendersNoCloseControls() {
        val state = appState()
        rule.setContent {
            Box(Modifier.size(400.dp, 300.dp)) {
                ToolDeck(
                    state = state,
                    tool = "film",
                    onTool = {},
                    look = Look.DEFAULT,
                    accent = Color.Red,
                    positive = false,
                    isVideo = false,
                    onSet = { _, _ -> },
                    onApply = {},
                )
            }
        }
        rule.onAllNodesWithTag("tool_deck_close").assertCountEquals(0)
        rule.onAllNodesWithTag("tool_deck_header").assertCountEquals(0)
    }

    @Test
    fun portraitToolDeckCloseButtonAndDownSwipeDismissWithoutBreakingTabScrollOrPanelScroll() {
        val state = appState()
        var tool by mutableStateOf("film")
        var dismissed = 0
        val context = ApplicationProvider.getApplicationContext<Application>()
        rule.setContent {
            Box(Modifier.size(400.dp, 300.dp)) {
                ToolDeck(
                    state = state,
                    tool = tool,
                    onTool = { tool = it },
                    look = Look.DEFAULT,
                    accent = Color.Red,
                    positive = false,
                    isVideo = false,
                    onSet = { _, _ -> },
                    onApply = {},
                    onDismiss = { dismissed++ },
                    dismissDirection = ToolDeckDismissDirection.DOWN,
                    enableDismissSwipe = true,
                )
            }
        }

        // Small downward drag below threshold does not dismiss.
        rule.onNodeWithTag("tool_deck_header").performTouchInput {
            swipeDown(startY = 10f, endY = 35f, durationMillis = 300)
        }
        assertEquals(0, dismissed)

        // Horizontal swipe on tab strip scrolls tabs instead of dismissing.
        rule.onNodeWithTag("tool_deck_header").performTouchInput {
            swipeLeft(startX = 300f, endX = 80f)
        }
        assertEquals(0, dismissed)

        // Vertical swipe inside content panel scrolls content instead of dismissing.
        rule.onNodeWithText(context.getString(R.string.film_description)).performTouchInput {
            swipeDown(startY = 20f, endY = 160f)
        }
        assertEquals(0, dismissed)

        // Downward swipe exceeding threshold on header dismisses.
        rule.onNodeWithTag("tool_deck_header").performTouchInput {
            swipeDown(startY = 10f, endY = 100f)
        }
        assertEquals(1, dismissed)

        // Switching to Exposure tab and dragging RulerSlider horizontally must NOT dismiss.
        rule.onNodeWithText(context.getString(R.string.tool_exposure)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(context.getString(R.string.film_exposure)).performTouchInput {
            swipeRight(startX = 40f, endX = 240f)
        }
        assertEquals(1, dismissed)

        // Tapping the accessible close button also dismisses.
        rule.onNodeWithContentDescription(context.getString(R.string.close_adjustments)).performClick()
        assertEquals(2, dismissed)
    }

    @Test
    fun landscapeToolDeckSwipesRightFromStartOrCloseButtonWithoutBlockingTabScrollBack() {
        val state = appState()
        var tool by mutableStateOf("film")
        var dismissed = 0
        rule.setContent {
            Box(Modifier.size(340.dp, 360.dp)) {
                ToolDeck(
                    state = state,
                    tool = tool,
                    onTool = { tool = it },
                    look = Look.DEFAULT,
                    accent = Color.Red,
                    positive = false,
                    isVideo = false,
                    onSet = { _, _ -> },
                    onApply = {},
                    onDismiss = { dismissed++ },
                    dismissDirection = ToolDeckDismissDirection.RIGHT,
                    enableDismissSwipe = true,
                )
            }
        }

        // Scroll tabs forward (swipe left), then swipe right on tabs to scroll back without dismissing.
        rule.onNodeWithTag("tool_deck_header").performTouchInput {
            swipeLeft(startX = 240f, endX = 40f)
        }
        assertEquals(0, dismissed)
        rule.onNodeWithTag("tool_deck_header").performTouchInput {
            swipeRight(startX = 60f, endX = 220f)
        }
        assertEquals(0, dismissed)

        // Scroll tabs forward again and swipe right starting on the close button: should dismiss.
        rule.onNodeWithTag("tool_deck_header").performTouchInput {
            swipeLeft(startX = 240f, endX = 40f)
        }
        rule.onNodeWithTag("tool_deck_close").performTouchInput {
            swipeRight(startX = 22f, endX = 120f)
        }
        assertEquals(1, dismissed)
    }

    @Test
    fun landscapeToolDeckSwipesRightFromInitialTabPositionToDismiss() {
        val state = appState()
        var dismissed = 0
        rule.setContent {
            Box(Modifier.size(340.dp, 360.dp)) {
                ToolDeck(
                    state = state,
                    tool = "film",
                    onTool = {},
                    look = Look.DEFAULT,
                    accent = Color.Red,
                    positive = false,
                    isVideo = false,
                    onSet = { _, _ -> },
                    onApply = {},
                    onDismiss = { dismissed++ },
                    dismissDirection = ToolDeckDismissDirection.RIGHT,
                    enableDismissSwipe = true,
                )
            }
        }
        rule.onNodeWithTag("tool_deck_header").performTouchInput {
            swipeRight(startX = 40f, endX = 160f)
        }
        assertEquals(1, dismissed)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class CameraToolsBackAndViewfinderTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun state(): AppState = ViewModelProvider(rule.activity)[AppState::class.java]

    @Test
    fun adjustButtonTogglesToDoneAndBackHierarchyClosesRecipesThenToolsThenCamera() {
        val state = state()
        rule.runOnUiThread { state.openCamera() }
        rule.waitForIdle()

        // Collapsed: shows Adjust
        rule.onNodeWithTag("camera_adjust_button").assertIsDisplayed()
        rule.onNodeWithText(rule.activity.getString(R.string.adjust)).assertIsDisplayed()

        // Expand: shows Done + tools panel + close button
        rule.onNodeWithTag("camera_adjust_button").performClick()
        rule.waitForIdle()
        rule.onNodeWithText(rule.activity.getString(R.string.done)).assertIsDisplayed()
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()
        rule.onNodeWithTag("tool_deck_close").assertIsDisplayed()

        // Open Recipes sheet while tools are open
        rule.onNodeWithText(rule.activity.getString(R.string.recipes)).performClick()
        rule.waitForIdle()
        assertEquals(Sheet.RECIPES, state.sheet.value)

        // 1st Back: closes Recipes sheet, tools stay open
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertEquals(Sheet.NONE, state.sheet.value)
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()
        rule.onNodeWithText(rule.activity.getString(R.string.done)).assertIsDisplayed()

        // 2nd Back: closes tools panel, stays in Camera
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertTrue(state.cameraOpen.value)
        rule.onAllNodesWithTag("camera_tools_panel").assertCountEquals(0)
        rule.onNodeWithText(rule.activity.getString(R.string.adjust)).assertIsDisplayed()

        // 3rd Back: returns to Lightbox
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertFalse(state.cameraOpen.value)
    }

    @Test
    fun tappingViewfinderDismissesOverlayToolsButTappingInsidePanelDoesNot() {
        val state = state()
        rule.runOnUiThread { state.openCamera() }
        rule.waitForIdle()

        rule.onNodeWithTag("camera_adjust_button").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()

        // Tap blank area inside tools panel: should NOT fall through to viewfinder
        rule.onNodeWithText(rule.activity.getString(R.string.film_description)).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()

        // Tap visible upper part of viewfinder: dismisses tools panel
        rule.onNodeWithTag("camera_viewfinder").performTouchInput {
            click(Offset(centerX, 30f))
        }
        rule.waitForIdle()
        rule.onAllNodesWithTag("camera_tools_panel").assertCountEquals(0)
        rule.onNodeWithText(rule.activity.getString(R.string.adjust)).assertIsDisplayed()
    }

    @Test
    fun shutterClickAndVolumeKeyKeepToolsPanelOpen() {
        val state = state()
        rule.runOnUiThread { state.openCamera() }
        rule.waitForIdle()

        rule.onNodeWithTag("camera_adjust_button").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()

        // Pressing shutter (and emitting hardware volume-key shutter) keeps toolsOpen = true.
        rule.onNodeWithContentDescription(rule.activity.getString(R.string.shutter)).performClick()
        rule.runOnUiThread { state.shutterKey.tryEmit(Unit) }
        rule.waitForIdle()
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()
        rule.onNodeWithText(rule.activity.getString(R.string.done)).assertIsDisplayed()
    }

    @Test
    fun coffeePromptTakesPriorityOverToolsPanelOnBackPress() {
        val state = state()
        rule.runOnUiThread { state.openCamera() }
        rule.waitForIdle()

        rule.onNodeWithTag("camera_adjust_button").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()

        rule.runOnUiThread { state.coffeePrompt.value = true }
        rule.waitForIdle()

        // 1st Back: snoozes coffee prompt while keeping tools panel open
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertFalse(state.coffeePrompt.value)
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()

        // 2nd Back: closes tools panel
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("camera_tools_panel").assertCountEquals(0)
        assertTrue(state.cameraOpen.value)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h800dp-mdpi")
class CameraToolsFoldableTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun tabletopModeKeepsViewfinderInteractiveAndClosesToolsViaCloseButton() {
        val state = AppState(ApplicationProvider.getApplicationContext<Application>())
        rule.setContent {
            CompositionLocalProvider(
                LocalFold provides FoldState(Posture.TABLETOP, Rect(0f, 390f, 800f, 410f)),
                LocalDensity provides androidx.compose.ui.unit.Density(1f, 1f),
            ) {
                Box(Modifier.fillMaxSize()) {
                    CameraScreen(state)
                }
            }
        }

        rule.onNodeWithTag("camera_adjust_button").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()

        // Tapping the ground-glass viewfinder in tabletop mode must NOT close the tools panel.
        rule.onNodeWithTag("camera_viewfinder").performTouchInput {
            click(center)
        }
        rule.waitForIdle()
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()

        // Tapping the close button closes the tools panel back to shutter controls.
        rule.onNodeWithTag("tool_deck_close").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("camera_tools_panel").assertCountEquals(0)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h400dp-land-mdpi")
class CameraToolsLandscapeTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun landscapeViewfinderTapAndHeaderSwipeRightDismissToolsDrawer() {
        val state = AppState(ApplicationProvider.getApplicationContext<Application>())
        rule.setContent {
            CompositionLocalProvider(LocalFold provides FoldState()) {
                Box(Modifier.fillMaxSize()) {
                    CameraScreen(state)
                }
            }
        }

        // Open drawer, then dismiss by tapping left side of viewfinder
        rule.onNodeWithTag("camera_adjust_button").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()

        rule.onNodeWithTag("camera_viewfinder").performTouchInput {
            click(Offset(30f, centerY))
        }
        rule.waitForIdle()
        rule.onAllNodesWithTag("camera_tools_panel").assertCountEquals(0)

        // Open drawer again, then dismiss by swiping right on the header
        rule.onNodeWithTag("camera_adjust_button").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("camera_tools_panel").assertIsDisplayed()

        rule.onNodeWithTag("tool_deck_header").performTouchInput {
            swipeRight(startX = 40f, endX = 180f)
        }
        rule.waitForIdle()
        rule.onAllNodesWithTag("camera_tools_panel").assertCountEquals(0)
    }
}
