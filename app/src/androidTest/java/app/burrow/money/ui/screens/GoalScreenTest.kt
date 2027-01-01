package app.burrow.money.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.burrow.money.R
import app.burrow.money.data.AccountEntity
import app.burrow.money.data.AccountType
import app.burrow.money.data.AccountWithBalance
import app.burrow.money.data.GoalEntity
import app.burrow.money.data.GoalLine
import app.burrow.money.data.TxnEntity
import app.burrow.money.data.TxnType
import app.burrow.money.ui.plan.GoalContent
import app.burrow.money.ui.plan.GoalState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** A goal's page (33, 233, 292) from a made-up state. */
class GoalScreenTest {
    @get:Rule val rule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val now = System.currentTimeMillis()
    private val bank = AccountWithBalance(AccountEntity(id = 1, name = "Bank", type = AccountType.BANK, currency = "INR", openingBalance = 0, colorHue = 0f, icon = "x", createdAt = 0), 90_000_00)

    private fun show(saved: Long) = rule.showScreen {
        val goal = GoalEntity(id = 7, name = "Laptop", target = 50_000_00, accountId = 1, icon = "laptop_mac", colorHue = 215f, reachedAt = now.takeIf { saved >= 50_000_00 })
        val added = if (saved == 0L) emptyList() else listOf(
            TxnEntity(id = 3, type = TxnType.TRANSFER, amount = saved, currency = "INR", baseAmount = saved, accountId = 1, at = now, createdAt = now, updatedAt = now, goalId = 7),
        )
        GoalContent(
            GoalState(GoalLine(goal, saved), added, listOf(bank)), onBack = { calls += "back" }, onEdit = { calls += "edit:$it" }, onOpenTxn = {}, onNewGoal = { calls += "new" },
            onBought = { calls += "bought" }, onAddMoney = { _, _, _ -> }, onDelete = {},
        )
    }

    @Test fun reachedSaysWhatItTookAndWhatNext() {
        show(50_000_00)
        rule.onNodeWithText(text(R.string.goal_reached)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.goal_took)).assertIsDisplayed()
        // No date was set, so nothing about being ahead of it; and nothing left to add.
        rule.onNodeWithText(text(R.string.goal_ahead_by)).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.add_money)).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.i_bought_it)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.keep_saving)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.start_new_goal)).performScrollTo().performClick()
        assertEquals(listOf("bought", "edit:7", "new"), calls)
    }

    @Test fun inProgressOffersAddMoneyOnly() {
        show(20_000_00)
        rule.onNodeWithText(text(R.string.goal_reached)).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.i_bought_it)).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.add_money)).assertIsDisplayed()
    }

    @Test fun emptySaysNothingAdded() {
        show(0)
        rule.onNodeWithText(text(R.string.nothing_added)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.add_money)).assertIsDisplayed()
    }
}
