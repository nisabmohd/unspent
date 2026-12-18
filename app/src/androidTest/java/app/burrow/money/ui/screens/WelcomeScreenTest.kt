package app.burrow.money.ui.screens

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import app.burrow.money.R
import app.burrow.money.ui.components.assertTextFits
import app.burrow.money.ui.welcome.Pitch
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
}
