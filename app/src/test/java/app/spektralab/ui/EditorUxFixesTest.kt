package app.spektralab.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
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

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class EditorUxFixesTest {
    @get:Rule val rule = createComposeRule()

    private fun appState(): AppState = AppState(ApplicationProvider.getApplicationContext<Application>())

    @Test
    fun editorBackLabelReflectsCameraOrigin() {
        assertEquals(R.string.back_to_camera, editorBackLabelRes(fromCamera = true))
        assertEquals(R.string.back_to_lightbox, editorBackLabelRes(fromCamera = false))
    }

    @Test
    fun modifiedDotHidesPaperAndColorOnlyForPositiveFilm() {
        val modifiedLook = Look.DEFAULT.copy(
            film = "fujifilm_velvia_100",
            paper = "kodak_portra_endura",
            printEv = 0.5,
            glare = 0.25,
            filmEv = 1.0,
            push = 1,
            halation = 1.8,
            grain = 1.5,
            diffusion = "black_pro_mist",
            yFilter = 15.0,
            mFilter = -10.0,
            format = "66",
            dateStamp = true,
        )

        // Negative film: every modified tool shows its modified dot.
        listOf("film", "paper", "exp", "hal", "grain", "diff", "color", "fmt").forEach { id ->
            assertTrue("negative film should show dot for $id", shouldShowToolModifiedDot(id, modifiedLook, positive = false))
        }

        // Reversal (positive) film: paper and color suppress dots; other tools still show dots.
        assertFalse(shouldShowToolModifiedDot("paper", modifiedLook, positive = true))
        assertFalse(shouldShowToolModifiedDot("color", modifiedLook, positive = true))
        listOf("film", "exp", "hal", "grain", "diff", "fmt").forEach { id ->
            assertTrue("positive film should still show dot for $id", shouldShowToolModifiedDot(id, modifiedLook, positive = true))
        }

        // Unmodified default look never shows dots.
        listOf("film", "paper", "exp", "hal", "grain", "diff", "color", "fmt").forEach { id ->
            assertFalse(shouldShowToolModifiedDot(id, Look.DEFAULT, positive = false))
            assertFalse(shouldShowToolModifiedDot(id, Look.DEFAULT, positive = true))
        }

        // Unknown tool id returns false.
        assertFalse(shouldShowToolModifiedDot("unknown", modifiedLook, positive = false))
        assertFalse(shouldShowToolModifiedDot("unknown", modifiedLook, positive = true))
    }

    @Test
    fun positiveColorTabShowsMessageAndHidesFilterSliders() {
        val state = appState()
        val context = ApplicationProvider.getApplicationContext<Application>()
        var tool by mutableStateOf("film")
        val positiveLook = Look.DEFAULT.copy(
            film = "fujifilm_velvia_100",
            yFilter = 20.0,
            mFilter = -15.0,
        )

        rule.setContent {
            Box(Modifier.size(400.dp, 420.dp)) {
                ToolDeck(
                    state = state,
                    tool = tool,
                    onTool = { tool = it },
                    look = positiveLook,
                    accent = Color.Red,
                    positive = true,
                    isVideo = false,
                    onSet = { _, _ -> },
                    onApply = {},
                )
            }
        }

        rule.onNodeWithText(context.getString(R.string.tool_color)).performScrollTo().performClick()
        rule.waitForIdle()

        assertEquals("color", tool)
        rule.onNodeWithText(context.getString(R.string.positive_filter_message)).assertIsDisplayed()
        rule.onAllNodesWithText(context.getString(R.string.yellow_filter)).assertCountEquals(0)
        rule.onAllNodesWithText(context.getString(R.string.magenta_filter)).assertCountEquals(0)
        rule.onAllNodesWithText(context.getString(R.string.color_filter_hint)).assertCountEquals(0)
    }

    @Test
    fun negativeColorTabDisplaysFilterSlidersAndHidesPositiveMessage() {
        val state = appState()
        val context = ApplicationProvider.getApplicationContext<Application>()

        rule.setContent {
            Box(Modifier.size(400.dp, 420.dp)) {
                ToolDeck(
                    state = state,
                    tool = "color",
                    onTool = {},
                    look = Look.DEFAULT,
                    accent = Color.Red,
                    positive = false,
                    isVideo = false,
                    onSet = { _, _ -> },
                    onApply = {},
                    onDismiss = {},
                    animateEntry = false,
                )
            }
        }

        rule.onNodeWithTag("tool_deck_header").assertIsDisplayed()
        rule.onAllNodesWithText(context.getString(R.string.positive_filter_message)).assertCountEquals(0)
        rule.onNodeWithText(context.getString(R.string.yellow_filter)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.magenta_filter)).assertIsDisplayed()
    }
}
