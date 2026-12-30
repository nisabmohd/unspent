package app.burrow.money.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import app.burrow.money.R
import app.burrow.money.ui.components.assertTextFits
import app.burrow.money.ui.welcome.Pitch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Welcome's first page (01): what the app does, in words that fit, with nothing that only looks tappable. */
class WelcomeScreenTest {
    @get:Rule val rule = createComposeRule()

    @Test fun saysWhatTheAppCovers() {
        rule.showScreen { Pitch(onRestore = {}) }
        rule.onNodeWithText(text(R.string.welcome_headline)).assertTextFits()
        listOf(R.string.bank_sms, R.string.bills, R.string.budgets).forEach {
            rule.onNodeWithText(text(it)).performScrollTo().assertTextFits().assertHasNoClickAction()
        }
    }

    /** A shorter phone (user, 2026-12-30): the pills sat half under Get started. Whole, or not there. */
    @Test fun factsAreNeverCutByTheButton() {
        var height by mutableStateOf(700.dp)
        rule.showScreen { Box(Modifier.width(348.dp).height(height)) { Pitch(onRestore = {}) } }
        for (h in 700 downTo 440 step 20) {
            height = h.dp
            rule.waitForIdle()
            rule.onAllNodesWithText(text(R.string.budgets)).fetchSemanticsNodes().filter { it.boundsInRoot.height > 0f }.forEach { // 0: left out
                assertEquals("cut at $h dp", it.size.height.toFloat(), it.boundsInRoot.height, 1f)
            }
        }
        rule.onNodeWithText(text(R.string.budgets)).assertIsNotDisplayed()
    }

    /** A short phone: the line under the headline is whole too, without scrolling. */
    @Test fun wordsFitAShortPhone() {
        rule.showScreen { Box(Modifier.width(348.dp).height(490.dp)) { Pitch(onRestore = {}) } }
        val line = rule.onNodeWithText(text(R.string.welcome_line)).fetchSemanticsNode()
        assertEquals(line.size.height.toFloat(), line.boundsInRoot.height, 1f)
    }
}
