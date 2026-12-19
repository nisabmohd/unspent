package app.burrow.money.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.burrow.money.ResourceStrings
import app.burrow.money.capture.RuleEngine
import app.burrow.money.ui.accounts.NewAccountViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * From a bank message that names an unknown account to that account holding its payments, and a payment that comes by
 * SMS and email staying one. In memory; the few settings it writes are taken back.
 */
@RunWith(AndroidJUnit4::class)
class FoundAccountsFlowTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val context = inst.targetContext
    private lateinit var db: UnspentDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var money: MoneyRepository
    private lateinit var capture: CaptureRepository
    private var savings = 0L
    private val now = System.currentTimeMillis()

    @Before fun open() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, UnspentDatabase::class.java).build()
        settings = SettingsRepository(context)
        money = MoneyRepository(db, settings, ResourceStrings(context))
        capture = CaptureRepository(context, db, settings, money, RuleEngine())
        savings = db.accounts().insert(AccountEntity(name = "HDFC Savings", type = AccountType.BANK, currency = "INR", openingBalance = 10_000_00, colorHue = 0f, icon = "x", number = "1234", createdAt = 0))
    }

    @After fun close() = runBlocking {
        capture.undismissAccounts(capture.foundAccounts.first() + app.burrow.money.capture.FoundAccount("HDFC Bank", false, "1125", 0, 0))
        money.accounts.first().forEach { settings.setBalanceWaits(it.account.id, false) }
        db.close()
    }

    private suspend fun sms(account: String, rupees: Int, at: Long, tail: String = "") =
        capture.handle("SMS", "AX-HDFCBK", "Rs.$rupees.00 debited from A/c $account on 25-12-26 to VPA shop$rupees@okicici.$tail", at)

    private suspend fun balanceOf(id: Long) = money.accounts.first().first { it.account.id == id }.balance

    private suspend fun add(digits: String, name: String, change: (app.burrow.money.ui.accounts.AccountForm) -> app.burrow.money.ui.accounts.AccountForm = { it }): String? {
        lateinit var vm: NewAccountViewModel
        inst.runOnMainSync { vm = NewAccountViewModel(money, ResourceStrings(context), 0, 2, "INR", AccountType.BANK, foundBank = "HDFC Bank", foundDigits = digits, capture = capture) }
        vm.form.filterNotNull().first()
        val done = kotlinx.coroutines.CompletableDeferred<String?>()
        inst.runOnMainSync { vm.edit { change(it.copy(name = name)) }; vm.save { msg, _ -> done.complete(msg) } }
        return done.await()
    }

    @Test fun aFoundAccountTakesItsPaymentsAndTheNextBalance() = runBlocking {
        val ids = (1..3).map { i -> (sms("XX1125", 100 * i, now - i * 3_600_000L) as CaptureResult.Found).capture.id }
        ids.forEach { capture.save(it, null) }
        sms("XX1234", 50, now - 60_000)
        val found = capture.foundAccounts.first().single()
        assertEquals(listOf("HDFC Bank", "1125", 3), listOf(found.bank, found.digits, found.count))
        val before = balanceOf(savings)

        assertTrue(add("1125", "Salary")!!.startsWith("HDFC Salary"))
        val salary = money.accounts.first().first { it.account.name == "HDFC Salary" }
        assertEquals("nothing was typed: 0 until a message says", 0L, salary.balance)
        assertEquals("its payments left HDFC Savings", before + 600_00, balanceOf(savings))
        assertEquals(emptyList<Any>(), capture.foundAccounts.first())

        // The next message shows the balance after its own payment, which still waits in To review.
        val next = (sms("XX1125", 500, now, " Avl Bal Rs.12,000.00") as CaptureResult.Found).capture.id
        assertEquals(12_500_00L, balanceOf(salary.account.id))
        capture.save(next, null)
        assertEquals(12_000_00L, balanceOf(salary.account.id))
        // Only once: a later message doesn't touch it.
        sms("XX1125", 700, now + 1, " Avl Bal Rs.1.00")
        assertEquals(12_000_00L, balanceOf(salary.account.id))
    }

    @Test fun aTypedBalanceStaysAndMovingCanBeOff() = runBlocking {
        capture.save((sms("XX1125", 100, now) as CaptureResult.Found).capture.id, null)
        val before = balanceOf(savings)
        add("1125", "Salary") { it.copy(balance = "5000", move = false) }
        val salary = money.accounts.first().first { it.account.name == "HDFC Salary" }
        assertEquals(5_000_00L, salary.balance)
        assertEquals(before, balanceOf(savings))
        sms("XX1125", 500, now + 1, " Avl Bal Rs.1.00")
        assertEquals(5_000_00L, balanceOf(salary.account.id))
    }

    @Test fun dismissedIsNeverAskedAgain() = runBlocking {
        sms("XX1125", 100, now)
        val found = capture.foundAccounts.first()
        capture.dismissAccounts(found)
        sms("XX1125", 200, now + 1)
        assertEquals(emptyList<Any>(), capture.foundAccounts.first())
        capture.undismissAccounts(found)
        assertEquals(1, capture.foundAccounts.first().size)
    }

    @Test fun smsAndEmailOfOnePaymentAreOne() = runBlocking {
        val mail = "You have done a UPI txn. Rs.320.00 has been debited from account 1234 to VPA shop320@okicici on 25-12-26."
        assertTrue(sms("XX1234", 320, now) is CaptureResult.Found)
        capture.handle("EMAIL", "HDFC Bank InstaAlerts", mail, now + 60_000)
        val waiting = capture.toReview.first()
        assertEquals(1, waiting.size)
        val facts = capture.reviewFacts(waiting, money.categories.first(), money.accounts.first(), capture.activeRules.first())
        assertTrue("shown as SMS and email", facts.getValue(waiting.single().id).twice)
        // An email no rule reads, about that same payment, isn't put in Not understood; another payment's is.
        capture.handle("EMAIL", "HDFC Bank InstaAlerts", "Dear Customer, Rs.320.00 was debited via UPI", now + 90_000)
        assertEquals(0, capture.notUnderstoodCount.first())
        capture.handle("EMAIL", "HDFC Bank InstaAlerts", "Dear Customer, Rs.75.00 was debited via UPI", now + 95_000)
        assertEquals(1, capture.notUnderstoodCount.first())
        // Its SMS comes a minute later: the email leaves Not understood.
        sms("XX1234", 75, now + 120_000)
        assertEquals(0, capture.notUnderstoodCount.first())
        assertNull(capture.toReview.first().firstOrNull { it.source == "EMAIL" })
    }
}
