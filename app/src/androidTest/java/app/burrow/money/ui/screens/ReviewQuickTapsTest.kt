package app.burrow.money.ui.screens

import android.os.SystemClock
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.burrow.money.ResourceStrings
import app.burrow.money.capture.RuleEngine
import app.burrow.money.data.AccountEntity
import app.burrow.money.data.AccountType
import app.burrow.money.data.CaptureEntity
import app.burrow.money.data.CaptureRepository
import app.burrow.money.data.CaptureStatus
import app.burrow.money.data.MoneyRepository
import app.burrow.money.data.SettingsRepository
import app.burrow.money.data.TxnEntity
import app.burrow.money.data.TxnType
import app.burrow.money.data.UnspentDatabase
import app.burrow.money.ui.review.ReviewViewModel
import app.burrow.money.ui.teach.MissedViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Saving and ignoring Review's cards quickly (user, 2026-12-25): each card leaves on its tap, not when the work
 * behind it is done, and every payment is saved exactly once. In memory, so the app's own data is never touched.
 */
@RunWith(AndroidJUnit4::class)
class ReviewQuickTapsTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val scope = CoroutineScope(Dispatchers.Main)
    private lateinit var db: UnspentDatabase
    private lateinit var capture: CaptureRepository
    private lateinit var money: MoneyRepository
    private val engine = RuleEngine()

    @Before fun seed() = runBlocking {
        val context = inst.targetContext
        db = Room.inMemoryDatabaseBuilder(context, UnspentDatabase::class.java).build()
        val settings = SettingsRepository(context)
        money = MoneyRepository(db, settings, ResourceStrings(context))
        capture = CaptureRepository(context, db, settings, money, engine)
        val category = money.categories.first().first { it.kind == "EXPENSE" }.id
        val account = db.accounts().insert(AccountEntity(name = "HDFC", type = AccountType.BANK, currency = "INR", openingBalance = 0, colorHue = 0f, icon = "x", number = "1234", createdAt = 0))
        val now = System.currentTimeMillis()
        // A long history, so each lookup costs what it does on a phone in use.
        db.txns().insertAll((1..HISTORY).map { TxnEntity(type = TxnType.EXPENSE, amount = 100, currency = "INR", baseAmount = 100, accountId = account, categoryId = category, payee = "Shop ${it % 200}", at = now - it * 3_600_000L, createdAt = now, updatedAt = now) })
        repeat(CARDS) { i ->
            db.captures().insert(CaptureEntity(source = "SMS", sender = "JM-HDFCBK-S", body = "Rs.${i + 1}.00 debited from A/c XX1234 to Shop $i", receivedAt = now - i, status = CaptureStatus.REVIEW, amount = 100L + i, currency = "INR", payee = "Shop $i", account = "1234", direction = "OUT", categoryId = category, categoryPicked = true))
            db.captures().insert(CaptureEntity(source = "SMS", sender = "XX-BANK$i-S", body = "Paid INR ${i + 1}.00 at Store$i, card 55$i", receivedAt = now - i, status = CaptureStatus.UNREAD))
        }
    }

    @After fun close() { scope.cancel(); db.close() }

    private fun await(what: String, ms: Long = 20_000, done: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + ms
        while (!done()) { assertTrue("waited too long: $what", SystemClock.uptimeMillis() < end); SystemClock.sleep(2) }
    }

    @Test fun savingFastTakesEachCardOffAtOnceAndSavesItOnce() {
        lateinit var vm: ReviewViewModel
        inst.runOnMainSync { vm = ReviewViewModel(capture, money, engine); scope.launch { vm.state.collect {} } }
        await("the list") { vm.state.value?.size == CARDS }
        val before = runBlocking { db.txns().count().first() }
        val undos = java.util.concurrent.ConcurrentHashMap<Long, suspend () -> Unit>()
        var slowest = 0L
        vm.state.value!!.map { it.capture.id }.forEach { id ->
            val t = SystemClock.uptimeMillis()
            // Two taps on the same card: the second does nothing.
            inst.runOnMainSync { repeat(2) { vm.save(id) { undo -> undos[id] = undo } } }
            await("card $id to leave") { vm.state.value!!.none { it.capture.id == id } }
            slowest = maxOf(slowest, SystemClock.uptimeMillis() - t)
        }
        android.util.Log.i("ReviewQuickTapsTest", "to review: slowest card left after $slowest ms")
        await("every save") { undos.size == CARDS }
        assertEquals(before + CARDS, runBlocking { db.txns().count().first() })
        assertTrue("slowest card took $slowest ms to leave (budget $LEAVE_MS)", slowest < LEAVE_MS)
        val (id, undo) = undos.entries.first()
        runBlocking { undo() }
        await("Undo to bring it back") { vm.state.value!!.map { it.capture.id } == listOf(id) }
    }

    @Test fun ignoringNotUnderstoodFastTakesEachCardOffAtOnce() {
        lateinit var vm: MissedViewModel
        inst.runOnMainSync { vm = MissedViewModel(capture, engine, "My rule"); scope.launch { vm.state.collect {} } }
        await("the list") { vm.state.value?.size == CARDS }
        val undos = java.util.concurrent.ConcurrentHashMap<Long, suspend () -> Unit>()
        var slowest = 0L
        vm.state.value!!.map { it.capture.id }.forEach { id ->
            val t = SystemClock.uptimeMillis()
            inst.runOnMainSync { vm.ignore(id) { undo -> undos[id] = undo } }
            await("card $id to leave") { vm.state.value!!.none { it.capture.id == id } }
            slowest = maxOf(slowest, SystemClock.uptimeMillis() - t)
        }
        android.util.Log.i("ReviewQuickTapsTest", "not understood: slowest card left after $slowest ms")
        await("every ignore") { undos.size == CARDS }
        assertTrue("slowest card took $slowest ms to leave (budget $LEAVE_MS)", slowest < LEAVE_MS)
        val (id, undo) = undos.entries.first()
        runBlocking { undo() }
        await("Undo to bring it back") { vm.state.value!!.map { it.capture.id } == listOf(id) }
    }

    private companion object {
        const val CARDS = 30
        const val HISTORY = 5_000
        const val LEAVE_MS = 100L
    }
}
