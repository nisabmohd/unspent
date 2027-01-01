package app.burrow.money.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** A goal saved in full: the facts on its page (292) and what buying it takes from each account. */
class GoalsTest {
    private fun d(m: Int, day: Int) = LocalDate.of(2026, m, day)
    private val laptop = listOf(GoalMoney(1, 5_000, d(7, 1)), GoalMoney(1, 10_000, d(8, 1)), GoalMoney(1, 5_000, d(8, 15)), GoalMoney(1, 10_000, d(9, 1)), GoalMoney(1, 20_000, d(10, 1)))

    @Test fun theDesignsLaptop() {
        val s = goalStats(laptop, d(10, 2), d(12, 1))!!
        assertEquals(3, s.months); assertEquals(2, s.ahead); assertEquals(16_666, s.aMonth); assertEquals(5, s.times); assertEquals(20_000, s.biggest)
    }

    @Test fun lateOnTimeAndNoDate() {
        assertEquals(-1, goalStats(laptop, d(10, 2), d(9, 30))!!.ahead)
        assertEquals(0, goalStats(laptop, d(10, 2), d(10, 30))!!.ahead)
        assertNull(goalStats(laptop, d(10, 2), null)!!.ahead)
    }

    @Test fun savedAtOnceTakesADayAndNothingAddedSaysNothing() {
        val s = goalStats(listOf(GoalMoney(1, 900, d(7, 1))), null, null)!!
        assertEquals(0, s.months); assertEquals(1, s.days); assertEquals(900, s.aMonth)
        assertNull(goalStats(emptyList(), null, null))
    }

    @Test fun buyingTakesTheTargetFromTheAccountsThatSavedIt() {
        assertEquals(mapOf(1L to 50_000L), goalSpend(laptop, 50_000))
        // Two accounts, ₹2,000 over the target: the last money in stays where it came from.
        val two = listOf(GoalMoney(1, 30_000, d(7, 1)), GoalMoney(2, 12_000, d(8, 1)), GoalMoney(1, 10_000, d(9, 1)))
        assertEquals(mapOf(1L to 38_000L, 2L to 12_000L), goalSpend(two, 50_000))
        assertEquals(50_000L, goalSpend(two, 50_000).values.sum())
    }
}
