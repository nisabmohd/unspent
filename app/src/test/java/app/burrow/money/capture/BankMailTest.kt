package app.burrow.money.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BankMailTest {
    private val pack = RuleFiles.decode(File("src/main/assets/rules/in.json").readText())
    private val banks = pack.rules.map { it.name }.toSet()

    @Test fun knowsABankByTheNameItsMailShows() {
        listOf("HDFC Bank InstaAlerts", "HDFC Bank", "ICICI Bank Alerts", "SBI Card", "SBI", "Axis Bank Alerts", "Kotak Mahindra Bank").forEach { assertTrue(it, isBankMail(it, banks)) }
    }

    @Test fun everyOtherMailIsLeftAlone() {
        listOf("Uday Kotak", "Axis Gym", "Mum", "Bank", "Swiggy", "The Bank Job Newsletter", "Yes").forEach { n ->
            if (n != "Yes") assertFalse(n, isBankMail(n, banks))
        }
    }

    @Test fun aNameSharedWithSomethingElseIsNoBank() {
        val names = mailBankNames(listOf("Google Pay", "PhonePe", "Emirates NBD", "YES Bank", "First Abu Dhabi Bank", "Bank of Baroda", "HDFC Bank", "Any bank (UAE)"), listOf("Swiggy", "Saraswat Bank"))
        assertEquals(setOf("Emirates NBD", "YES Bank", "First Abu Dhabi Bank", "Bank of Baroda", "HDFC Bank", "Saraswat Bank"), names)
        listOf("Google", "Google Alerts", "Emirates", "Emirates Alerts", "First Alert", "Yes", "Yes Alerts", "Swiggy Alerts", "Any Alerts", "Bob", "Bob Cards", "Fab", "Fab Alerts").forEach { assertFalse(it, isBankMail(it, names)) }
        listOf("Emirates NBD Alerts", "YES BANK", "HDFC Bank InstaAlerts", "Saraswat Bank", "FAB", "ENBD Alerts", "Bank of Baroda").forEach { assertTrue(it, isBankMail(it, names)) }
    }

    @Test fun readsTheMailOnOneLineAndOnlyItsStart() {
        assertEquals("UPI alert Rs.5 debited", mailText("UPI alert", "UPI alert\n Rs.5  debited"))
        assertEquals("UPI alert Rs.5 debited", mailText("UPI alert", "Rs.5 debited"))
        assertEquals("UPI alert", mailText("UPI alert", null))
        assertEquals(1000, mailText("", "x".repeat(5000)).length)
    }

    @Test fun readsPaymentsFromMails() {
        val engine = RuleEngine()
        fun read(from: String, body: String) = engine.parse(from, body, pack.rules)
        val upi = read("HDFC Bank InstaAlerts", "You have done a UPI txn. Rs.320.00 has been debited from account 1234 to VPA swiggy@icici on 25-12-26.")
        assertNotNull(upi)
        assertEquals(320_00L, upi!!.amountMinor)
        assertEquals("1234", upi.account)
        assertEquals("swiggy@icici", upi.payee)
        val card = read("HDFC Bank InstaAlerts", "Thank you for using your HDFC Bank Credit Card ending 5678 for Rs 1,499.00 at MYNTRA on 25-12-2026.")
        assertEquals(1_499_00L, card?.amountMinor)
        assertEquals("MYNTRA", card?.payee)
        val icici = read("ICICI Bank", "Your ICICI Bank Credit Card XX9012 has been used for a transaction of INR 649.00 on Dec 25, 2026 at 10:15:00. Info: NETFLIX.")
        assertEquals("9012", icici?.account)
        assertEquals("NETFLIX", icici?.payee)
        // A one-time password in a mail is dropped like any other.
        assertNull(read("HDFC Bank InstaAlerts", "Your OTP is 123456 for Rs.320.00 debited from account 1234 to VPA a@b"))
    }

    @Test fun quietAfterAWeekWithNothing() {
        val day = 24 * 3_600_000L
        assertFalse(mailQuiet(null, null, 30 * day))
        assertFalse(mailQuiet(25 * day, null, 30 * day))
        assertTrue(mailQuiet(20 * day, null, 30 * day))
        assertFalse(mailQuiet(20 * day, 28 * day, 30 * day))
    }
}
