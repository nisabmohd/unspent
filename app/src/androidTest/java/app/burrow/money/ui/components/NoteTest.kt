package app.burrow.money.ui.components

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.burrow.money.R
import app.burrow.money.ui.screens.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** The one notice component: paused capture, restricted settings. */
@RunWith(Parameterized::class)
class NoteTest(private val widthDp: Float, private val fontScale: Float) {
    // JUnit builds the test by reflection, which can't pass a Dp (a value class): the width comes in as a Float.
    private val width: Dp get() = widthDp.dp

    companion object {
        @JvmStatic @Parameterized.Parameters(name = "{0} at {1}x") fun sizes() = SIZES.map { arrayOf<Any>(it.first.value, it.second) }
    }

    @get:Rule val rule = createComposeRule()
    private val title = "Auto-capture is paused"
    private val line = "Notification access is off"

    @Test fun wrappedTitleNeverRunsIntoTheLine() {
        // 2026-10-24: the title wrapped to two lines and "Notification access is off" sat on top of it.
        rule.show(width, fontScale) { Note(painterResource(R.drawable.ic_info_regular), title, line = line, action = "Fix it", onAction = {}) }
        val t = rule.onNodeWithText(title, useUnmergedTree = true).assertIsDisplayed().assertNotClipped()
        val l = rule.onNodeWithText(line, useUnmergedTree = true).assertIsDisplayed().assertNotClipped()
        assertNoOverlap(t, l)
        assertNoOverlap(t, rule.onNodeWithText("Fix it", useUnmergedTree = true))
        assertNoOverlap(l, rule.onNodeWithText("Fix it", useUnmergedTree = true))
    }

    @Test fun longTextGrowsTheNoteInsteadOfClipping() {
        val long = "Unspent was installed from a file. In App info tap ⋮ › Allow restricted settings, then turn it on here again"
        rule.show(width, fontScale) { Note(painterResource(R.drawable.ic_info_regular), "Android is blocking access", line = long, action = "App info", onAction = {}) }
        rule.onNodeWithText(long, useUnmergedTree = true).assertNotClipped().assertTextFits()
        rule.onNodeWithText("App info", useUnmergedTree = true).assertIsDisplayed().assertNotClipped()
    }

    @Test fun actionFiresAndANoteWithoutOnClickIsNotTappable() {
        var fixes = 0
        rule.show(width, fontScale) { Note(painterResource(R.drawable.ic_info_regular), title, line = line, action = "Fix it", onAction = { fixes++ }) }
        rule.onNodeWithText("Fix it").performClick()
        assertEquals(1, fixes)
        rule.onNodeWithText(title).assertHasNoClickAction()
    }

    @Test fun wholeNoteTapsWhenItHasOnClick() {
        var taps = 0
        rule.show(width, fontScale) { Note(painterResource(R.drawable.ic_info_regular), title, line = line, onClick = { taps++ }) }
        rule.onNodeWithText(title).performClick()
        assertEquals(1, taps)
    }

    @Test fun titleOnlyNoteHasNoEmptyLine() {
        rule.show(width, fontScale) { Note(painterResource(R.drawable.ic_info_regular), title, bad = true) }
        rule.onNodeWithText(title, useUnmergedTree = true).assertIsDisplayed().assertNotClipped()
    }

    @Test fun aQuestionCanBeTurnedDown() {
        var added = 0; var gone = 0
        rule.show(width, fontScale) { Note(painterResource(R.drawable.ic_info_regular), "New account ••1125", line = "Found in a message from HDFC Bank", action = "Add", onAction = { added++ }, onDismiss = { gone++ }) }
        val t = rule.onNodeWithText("New account ••1125", useUnmergedTree = true).assertIsDisplayed().assertNotClipped()
        val close = rule.onNodeWithText(text(R.string.not_now))
        assertNoOverlap(t, close); assertNoOverlap(t, rule.onNodeWithText("Add", useUnmergedTree = true))
        rule.onNodeWithText("Add").performClick(); close.performClick()
        assertEquals(1 to 1, added to gone)
    }

    @Test fun aNoteForSeveralThingsIsWhole() {
        // The optional extras (286): four small icons in the circle, a long title, both answers.
        val calls = mutableListOf<String>()
        val long = "Bank SMS, payment apps, bank emails and backup"
        rule.show(width, fontScale) {
            Note(List(4) { painterResource(R.drawable.ic_sms_duotone) }, long, line = "All optional.", action = "Set up", onAction = { calls += "go" }, onDismiss = { calls += "later" })
        }
        val t = rule.onNodeWithText(long, useUnmergedTree = true).assertIsDisplayed().assertNotClipped()
        assertNoOverlap(t, rule.onNodeWithText("Set up", useUnmergedTree = true).assertNotClipped())
        assertNoOverlap(rule.onNodeWithText(text(R.string.not_now), useUnmergedTree = true).assertNotClipped(), rule.onNodeWithText("Set up", useUnmergedTree = true))
        rule.onNodeWithText(text(R.string.not_now)).performClick(); rule.onNodeWithText("Set up").performClick()
        assertEquals(listOf("later", "go"), calls)
    }
}
