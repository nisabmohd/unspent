package app.burrow.money.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoundAccountsTest {
    private val hdfc = AccountRef(1, "HDFC Savings", "1234", "BANK")
    private fun said(digits: String, bank: String = "HDFC Bank", kind: AccountKind = AccountKind.ACCOUNT, count: Int = 1, since: Long = 100) =
        AccountMention(digits, bank, kind, count, since)
    private fun find(vararg m: AccountMention, accounts: List<AccountRef> = listOf(hdfc), archived: List<String> = emptyList(), dismissed: Set<String> = emptySet()) =
        foundAccounts(m.toList(), accounts, archived, dismissed)

    @Test fun offersAnAccountItDoesNotHave() =
        assertEquals(listOf(FoundAccount("HDFC Bank", false, "1125", 3, 100)), find(said("XX1125", count = 3), said("XX1234")))

    @Test fun neverAsksAgainOnceDismissed() {
        val f = find(said("XX1125")).single()
        assertEquals(emptyList<FoundAccount>(), find(said("XX1125", count = 9), dismissed = setOf(f.key)))
        // The same digits shown shorter are the same account; another bank's are not.
        assertEquals(emptyList<FoundAccount>(), find(said("XX125"), dismissed = setOf(f.key)))
        assertEquals(1, find(said("XX1125", bank = "Axis Bank"), dismissed = setOf(f.key)).size)
    }

    @Test fun oneAccountHoweverManyDigitsItShows() =
        assertEquals(listOf(FoundAccount("ICICI Bank", false, "1125", 5, 50)), find(said("XX125", "ICICI Bank", count = 2, since = 50), said("XX1125", "ICICI Bank", count = 3)))

    @Test fun anAccountWithoutDigitsIsTheFirstOneFound() {
        val noDigits = listOf(AccountRef(1, "HDFC Savings", null, "BANK"))
        assertEquals(emptyList<FoundAccount>(), find(said("XX1125"), accounts = noDigits))
        assertEquals(listOf("9999"), find(said("XX9999", since = 200), said("XX1125", since = 100), accounts = noDigits).map { it.digits })
        // A card is not that bank account.
        assertEquals(listOf("5678"), find(said("5678", kind = AccountKind.CARD), accounts = noDigits).map { it.digits })
    }

    @Test fun archivedDebitCardsAndTwoDigitsAreNotOffered() {
        assertEquals(emptyList<FoundAccount>(), find(said("XX1125"), archived = listOf("1125")))
        assertEquals(emptyList<FoundAccount>(), find(said("XX5678", kind = AccountKind.DEBIT_CARD)))
        assertEquals(emptyList<FoundAccount>(), find(said("XX12")))
    }

    @Test fun tellsACardFromAnAccount() {
        assertEquals(AccountKind.CARD, accountKind(null, "Spent Rs.1,499.00 On HDFC Bank Card 5678 At MYNTRA", "5678"))
        assertEquals(AccountKind.CARD, accountKind(null, "using your HDFC Bank Credit Card ending in 5678 for", "5678"))
        assertEquals(AccountKind.DEBIT_CARD, accountKind(null, "on your Debit Card XX5678 at", "5678"))
        assertEquals(AccountKind.ACCOUNT, accountKind(null, "Rs.500 debited from A/c XX1125 on", "XX1125"))
        assertEquals(AccountKind.ACCOUNT, accountKind(null, "Card payment from A/c XX1125", "XX1125"))
        // The text is gone after 30 days: the rule still says.
        assertEquals(AccountKind.CARD, accountKind("in.icici.card", "", "9012"))
    }

    @Test fun readsTheBalanceAMessageShows() {
        assertEquals("12345.60", balanceIn("Rs.500 debited from A/c XX1125. Avl Bal Rs.12,345.60")?.toPlainString())
        assertEquals("900", balanceIn("Rs.500 debited. Available balance in A/c XX1125 is INR 900")?.toPlainString())
        assertNull(balanceIn("INR 649.00 spent using ICICI Bank Card XX8890. Avl Limit: INR 1,31,880.00"))
        assertNull(balanceIn("Rs.500 debited from A/c XX1125"))
    }

    @Test fun findsEveryAmount() =
        assertTrue(amountsIn("Rs.1,500.00 debited. Bal INR 20").map { it.stripTrailingZeros().toPlainString() } == listOf("1500", "20"))
}
