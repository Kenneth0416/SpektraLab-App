package app.spektralab.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import app.spektralab.isUpdateDialogVisible
import app.spektralab.shouldVolumeKeyTriggerShutter
import app.spektralab.update.AppRelease
import app.spektralab.update.UpdatePrompt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class GlobalVolumeShutterLogicTest {
    @Test
    fun shouldVolumeKeyTriggerShutterAllowsOnlyUnobstructedActiveCamera() {
        assertTrue(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.NONE,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = false,
                hasShutterCollector = true,
            ),
        )
        assertFalse(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = false,
                editId = null,
                sheet = Sheet.NONE,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = false,
                hasShutterCollector = true,
            ),
        )
        assertFalse(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = 42L,
                sheet = Sheet.NONE,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = false,
                hasShutterCollector = true,
            ),
        )
        assertFalse(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.RECIPES,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = false,
                hasShutterCollector = true,
            ),
        )
        assertFalse(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.PROGRESS,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = false,
                hasShutterCollector = true,
            ),
        )
        Sheet.entries.filter { it != Sheet.NONE }.forEach { openSheet ->
            assertFalse(
                "Volume key must not trigger shutter when $openSheet is open",
                shouldVolumeKeyTriggerShutter(
                    cameraOpen = true,
                    editId = null,
                    sheet = openSheet,
                    settingsOpen = false,
                    coffeePrompt = false,
                    hasUpdatePrompt = false,
                    hasShutterCollector = true,
                ),
            )
        }
        assertFalse(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.NONE,
                settingsOpen = true,
                coffeePrompt = false,
                hasUpdatePrompt = false,
                hasShutterCollector = true,
            ),
        )
        assertFalse(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.NONE,
                settingsOpen = false,
                coffeePrompt = true,
                hasUpdatePrompt = false,
                hasShutterCollector = true,
            ),
        )
        assertFalse(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.NONE,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = true,
                hasShutterCollector = true,
            ),
        )
        assertFalse(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.NONE,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = false,
                hasShutterCollector = false,
            ),
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun shutterSharedFlowDeliversTryEmitWhenCollectorIsSubscribed() = runTest {
        val shutterFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        assertEquals(0, shutterFlow.subscriptionCount.value)
        assertFalse(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.NONE,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = false,
                hasShutterCollector = shutterFlow.subscriptionCount.value > 0,
            ),
        )

        var received = 0
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            shutterFlow.collect { received += 1 }
        }
        assertEquals(1, shutterFlow.subscriptionCount.value)
        assertTrue(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.NONE,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = false,
                hasShutterCollector = shutterFlow.subscriptionCount.value > 0,
            ),
        )
        assertTrue(shutterFlow.tryEmit(Unit))
        assertEquals(1, received)

        collector.cancel()
        runCurrent()
        assertEquals(0, shutterFlow.subscriptionCount.value)
        assertFalse(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.NONE,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = false,
                hasShutterCollector = shutterFlow.subscriptionCount.value > 0,
            ),
        )
    }

    @Test
    fun deferredBackgroundUpdatePromptDoesNotBlockCameraVolumeShutter() {
        val release = AppRelease(
            versionCode = 2,
            versionName = "0.1.1",
            minSdk = 29,
            downloadUrl = "https://example.com/native.apk",
            notes = mapOf("en" to "Bug fixes"),
        )
        val backgroundPrompt = UpdatePrompt(release = release, manual = false)

        val visibleInCamera = isUpdateDialogVisible(
            prompt = backgroundPrompt,
            sheet = Sheet.NONE,
            coffeePrompt = false,
            editId = null,
            cameraOpen = true,
            selecting = false,
            importing = false,
            exporting = false,
            merging = false,
            settingsOpen = false,
        )
        assertFalse(visibleInCamera)
        assertTrue(
            shouldVolumeKeyTriggerShutter(
                cameraOpen = true,
                editId = null,
                sheet = Sheet.NONE,
                settingsOpen = false,
                coffeePrompt = false,
                hasUpdatePrompt = visibleInCamera,
                hasShutterCollector = true,
            ),
        )
    }

    @Test
    fun updateDialogVisibilityMatchesLightboxAutoAndSettingsManualRules() {
        val release = AppRelease(
            versionCode = 2,
            versionName = "0.1.1",
            minSdk = 29,
            downloadUrl = "https://example.com/native.apk",
            notes = mapOf("en" to "Bug fixes"),
        )
        val autoPrompt = UpdatePrompt(release = release, manual = false)
        val manualPrompt = UpdatePrompt(release = release, manual = true)

        assertFalse(
            isUpdateDialogVisible(
                prompt = null,
                sheet = Sheet.NONE,
                coffeePrompt = false,
                editId = null,
                cameraOpen = false,
                selecting = false,
                importing = false,
                exporting = false,
                merging = false,
                settingsOpen = false,
            ),
        )
        assertTrue(
            isUpdateDialogVisible(
                prompt = autoPrompt,
                sheet = Sheet.NONE,
                coffeePrompt = false,
                editId = null,
                cameraOpen = false,
                selecting = false,
                importing = false,
                exporting = false,
                merging = false,
                settingsOpen = false,
            ),
        )
        assertFalse(
            isUpdateDialogVisible(
                prompt = autoPrompt,
                sheet = Sheet.NONE,
                coffeePrompt = false,
                editId = null,
                cameraOpen = false,
                selecting = true,
                importing = false,
                exporting = false,
                merging = false,
                settingsOpen = false,
            ),
        )
        assertTrue(
            isUpdateDialogVisible(
                prompt = manualPrompt,
                sheet = Sheet.NONE,
                coffeePrompt = false,
                editId = null,
                cameraOpen = true,
                selecting = false,
                importing = false,
                exporting = false,
                merging = false,
                settingsOpen = true,
            ),
        )
        assertFalse(
            isUpdateDialogVisible(
                prompt = manualPrompt,
                sheet = Sheet.RECIPES,
                coffeePrompt = false,
                editId = null,
                cameraOpen = false,
                selecting = false,
                importing = false,
                exporting = false,
                merging = false,
                settingsOpen = true,
            ),
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w400dp-h900dp-mdpi")
class GlobalAndLibraryUxFixesTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun coffeePromptWrapsContentHeightAndScrimTapCallsOnLater() {
        var later = 0
        rule.setContent {
            Box(Modifier.size(400.dp, 900.dp)) {
                CoffeePromptDialog(onLater = { later += 1 }, onDismissForever = {})
            }
        }
        val scrimBounds = rule.onNodeWithTag("coffee_scrim").fetchSemanticsNode().boundsInRoot
        val cardBounds = rule.onNodeWithTag("coffee_prompt", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

        assertTrue("Expected coffee card height (${cardBounds.height}) <= 640dp", cardBounds.height <= 640f)
        assertTrue(
            "Expected coffee card height (${cardBounds.height}) to leave exposed scrim inside ${scrimBounds.height}",
            cardBounds.height < scrimBounds.height - 100f,
        )
        assertTrue("Expected exposed scrim above coffee card (top=${cardBounds.top})", cardBounds.top > 40f)

        rule.onNodeWithTag("coffee_scrim").performTouchInput {
            click(Offset(centerX, 12f))
        }
        assertEquals(1, later)
    }

    @Test
    fun removeConfirmDialogSupportsCancelConfirmAndScrimDismiss() {
        var canceled = 0
        var confirmed = 0
        rule.setContent {
            Box(Modifier.size(400.dp, 900.dp)) {
                RemoveConfirmDialog(
                    count = 3,
                    onCancel = { canceled += 1 },
                    onConfirm = { confirmed += 1 },
                )
            }
        }
        rule.onNodeWithTag("remove_confirm_dialog").assertIsDisplayed()

        // Tapping inside the dialog card does not fall through to the scrim.
        rule.onNodeWithTag("remove_confirm_dialog").performTouchInput {
            click(Offset(centerX, 10f))
        }
        assertEquals(0, canceled)
        assertEquals(0, confirmed)

        rule.onNodeWithTag("remove_confirm_cancel").performClick()
        assertEquals(1, canceled)
        assertEquals(0, confirmed)

        rule.onNodeWithTag("remove_confirm_scrim").performTouchInput {
            click(Offset(centerX, 12f))
        }
        assertEquals(2, canceled)
        assertEquals(0, confirmed)

        rule.onNodeWithTag("remove_confirm_accept").performClick()
        assertEquals(2, canceled)
        assertEquals(1, confirmed)
    }
}
