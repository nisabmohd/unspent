package app.burrow.money.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.burrow.money.ResourceStrings
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** "I bought it" on a goal saved in full: every balance and net worth stay right, and Undo puts all of it back. */
@RunWith(AndroidJUnit4::class)
class BuyGoalTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var db: UnspentDatabase
    private lateinit var money: MoneyRepository
    private lateinit var plan: PlanRepository
    private var bank = 0L
    private var cash = 0L
    private var goal = 0L

    @Before fun open() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, UnspentDatabase::class.java).build()
        val settings = SettingsRepository(context)
        money = MoneyRepository(db, settings, ResourceStrings(context))
        plan = PlanRepository(db, money, ResourceStrings(context))
        fun account(name: String, type: String, opening: Long) = AccountEntity(name = name, type = type, currency = "INR", openingBalance = opening, colorHue = 0f, icon = "x", createdAt = 0)
        bank = db.accounts().insert(account("Bank", AccountType.BANK, 100_000_00))
        cash = db.accounts().insert(account("Cash", AccountType.CASH, 20_000_00))
        goal = plan.saveGoal(GoalEntity(name = "New laptop", target = 50_000_00, accountId = bank, icon = "laptop_mac", colorHue = 215f))
        plan.addMoney(goal, bank, 42_000_00)
        plan.addMoney(goal, cash, 10_000_00)
        Unit
    }

    @After fun close() = db.close()

    private suspend fun balances() = money.accounts.first().associate { it.account.id to it.balance }
    private suspend fun line() = plan.goals.first().firstOrNull { it.goal.id == goal }

    @Test fun boughtIsSpentOnceAndUndoPutsItBack() = runBlocking {
        val before = balances(); val worth = money.netWorth.first().total
        assertEquals(mapOf(bank to 58_000_00L, cash to 10_000_00L), before)
        assertTrue(line()!!.reached)

        val undo = plan.buyGoal(goal)!!
        // ₹50,000 spent in all; the ₹2,000 over the target is back where it came from.
        assertEquals(worth - 50_000_00, money.netWorth.first().total)
        assertEquals(120_000_00L - 50_000_00L, balances().values.sum())
        assertEquals(58_000_00L, balances()[bank])
        assertNull(line())

        undo()
        assertEquals(before, balances()); assertEquals(worth, money.netWorth.first().total)
        assertEquals(52_000_00L, line()!!.saved)
    }

    @Test fun aDoubleTapSpendsItOnce() = runBlocking {
        val before = balances()
        val undos = listOf(1, 2).map { async(kotlinx.coroutines.Dispatchers.Default) { plan.buyGoal(goal) } }.map { it.await() }.filterNotNull()
        assertEquals(1, undos.size)
        assertEquals(120_000_00L - 50_000_00L, balances().values.sum())
        assertNull(plan.buyGoal(goal))
        undos.single()()
        assertEquals(before, balances())
    }

    @Test fun aRaisedTargetIsNotReachedAnyMore() = runBlocking {
        assertNotNull(line()!!.goal.reachedAt)
        plan.saveGoal(line()!!.goal.copy(target = 80_000_00))
        assertNull(line()!!.goal.reachedAt)
        plan.addMoney(goal, bank, 28_000_00)
        assertNotNull(line()!!.goal.reachedAt)
    }
}
