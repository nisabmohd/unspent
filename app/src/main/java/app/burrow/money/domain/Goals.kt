package app.burrow.money.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/*
 * A goal saved in full (292): what its page says about it, and what "I bought it" spends. Pure, unit-tested.
 */

/** Money put into a goal: [amount] from [accountId] on [day]. */
data class GoalMoney(val accountId: Long, val amount: Long, val day: LocalDate)

/**
 * [months] and [days] it took (whole months first); [ahead] months before the month it was due (negative: late, null: no
 * date set); [aMonth] saved on average; [times] added, the [biggest] of them.
 */
data class GoalStats(val from: LocalDate, val to: LocalDate, val months: Int, val days: Int, val ahead: Int?, val aMonth: Long, val times: Int, val biggest: Long)

fun goalStats(added: List<GoalMoney>, reached: LocalDate?, due: LocalDate?): GoalStats? {
    if (added.isEmpty()) return null
    val from = added.minOf { it.day }
    val to = (reached ?: added.maxOf { it.day }).coerceAtLeast(from)
    val months = ChronoUnit.MONTHS.between(from, to).toInt()
    return GoalStats(
        from, to, months, (ChronoUnit.DAYS.between(from, to).toInt()).coerceAtLeast(1),
        due?.let { ChronoUnit.MONTHS.between(YearMonth.from(to), YearMonth.from(it)).toInt() },
        added.sumOf { it.amount } / months.coerceAtLeast(1), added.size, added.maxOf { it.amount },
    )
}

/**
 * What buying a goal of [target] takes from each account that saved for it, oldest money first. Money saved beyond the
 * target stays in the account it came from.
 */
fun goalSpend(added: List<GoalMoney>, target: Long): Map<Long, Long> {
    var left = target
    val out = LinkedHashMap<Long, Long>()
    added.sortedBy { it.day }.forEach { m ->
        val take = minOf(left, m.amount)
        if (take > 0) out[m.accountId] = (out[m.accountId] ?: 0) + take
        left -= take
    }
    return out
}
