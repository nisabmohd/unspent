package app.burrow.money.ui.add

import org.junit.Assert.assertEquals
import org.junit.Test

/** From and To of a transfer are never the same account (user, 2026-12-30: "SBI → SBI", Save off). */
class TransferAccountsTest {
    private val form = AddForm(accountId = 1, toAccountId = 2)

    @Test fun payingFromTheOneItGoesToSwapsThem() {
        val f = form.paidFrom(2)
        assertEquals(2L to 1L, f.accountId to f.toAccountId)
    }

    @Test fun anotherAccountLeavesToAlone() {
        val f = form.paidFrom(3)
        assertEquals(3L to 2L, f.accountId to f.toAccountId)
    }

    @Test fun theSameAccountAgainChangesNothing() = assertEquals(form, form.paidFrom(1))
}
