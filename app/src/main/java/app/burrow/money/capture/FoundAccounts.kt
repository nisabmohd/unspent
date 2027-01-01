package app.burrow.money.capture

/*
 * Accounts and cards that messages name but Unspent doesn't have ("XX1125 debited by Rs.500"): offered once on
 * Today and in To review (docs/CAPTURE.md § Accounts found in messages). Pure and unit-tested.
 */

/** What the digits in a message belong to. A debit card is only another way into a bank account, so it is never offered. */
enum class AccountKind { ACCOUNT, CARD, DEBIT_CARD }

/** Payments read from one account's messages, before any matching: [count] of them, the first at [since]. */
data class AccountMention(val account: String, val bank: String, val kind: AccountKind, val count: Int, val since: Long, val named: Boolean = true)

/** An account or card to offer: "New account ••1125 · Found in a message from HDFC Bank". Not [named]: [bank] is only the sender's code. */
data class FoundAccount(val bank: String, val card: Boolean, val digits: String, val count: Int, val since: Long, val named: Boolean = true) {
    /** What "never ask again" remembers: the bank and the digits, nothing from the message. */
    val key: String get() = "${bankShortName(bank).lowercase()}|$digits"
}

/** Two digits fit too many accounts to ask about; banks that show fewer than three are left alone. */
private const val MIN_DIGITS = 3

/** How far before the digits the word "card" may stand ("Credit Card ending in 1234"). */
private const val CARD_WORD_REACH = 28

/** Account or card, from the words just before the digits; the rule's name once the text is gone (30 days). */
fun accountKind(ruleId: String?, body: String, account: String): AccountKind {
    val at = body.indexOf(account)
    if (at < 0) return if (ruleId?.contains(".card") == true) AccountKind.CARD else AccountKind.ACCOUNT
    val before = body.substring((at - CARD_WORD_REACH).coerceAtLeast(0), at).lowercase()
    val card = before.lastIndexOf("card")
    return when {
        card < 0 || maxOf(before.lastIndexOf("a/c"), before.lastIndexOf("acc")) > card -> AccountKind.ACCOUNT
        "debit card" in before -> AccountKind.DEBIT_CARD
        else -> AccountKind.CARD
    }
}

private fun sameBank(a: String, b: String) = bankShortName(a).equals(bankShortName(b), ignoreCase = true)

/** Whether a message from [bank] naming [account] is about this found account. */
fun FoundAccount.isOf(bank: String?, account: String?): Boolean =
    bank != null && account != null && account.count(Char::isDigit) >= MIN_DIGITS && sameBank(this.bank, bank) && sameAccount(account, digits)

/**
 * The accounts to offer, oldest first: named by [mentions], not one of [accounts] (or of the archived ones' [archived]
 * digits), and not dismissed. An account of the same bank with no digits typed in is taken to be the first one found
 * there: "HDFC Savings" added in Welcome isn't asked about again as "New account ••1234".
 */
fun foundAccounts(mentions: List<AccountMention>, accounts: List<AccountRef>, archived: List<String>, dismissed: Set<String>): List<FoundAccount> {
    val groups = mutableListOf<FoundAccount>()
    mentions.filter { it.kind != AccountKind.DEBIT_CARD && it.account.count(Char::isDigit) >= MIN_DIGITS }
        // Longest digits first, so "XX125" joins "XX1125" and not the other way round.
        .sortedByDescending { m -> m.account.count(Char::isDigit) }
        .forEach { m ->
            val i = groups.indexOfFirst { it.isOf(m.bank, m.account) }
            if (i < 0) groups += FoundAccount(m.bank, m.kind == AccountKind.CARD, m.account.filter(Char::isDigit).takeLast(4), m.count, m.since, m.named)
            else groups[i] = groups[i].let { it.copy(card = it.card || m.kind == AccountKind.CARD, count = it.count + m.count, since = minOf(it.since, m.since)) }
        }
    val numbers = accounts.mapNotNull { it.number } + archived
    val unknown = groups.filter { g -> numbers.none { sameAccount(it, g.digits) } }.sortedBy { it.since }.toMutableList()
    accounts.filter { it.number.isNullOrEmpty() && (it.type == "BANK" || it.type == "CARD") }.forEach { a ->
        unknown.firstOrNull { ofBank(a.name, it.bank) && it.card == (a.type == "CARD") }?.let(unknown::remove)
    }
    return unknown.filter { g -> dismissed.none { d -> g.isOf(d.substringBefore('|'), d.substringAfter('|')) } }
}

private val BALANCE = Regex("(?i)\\b(?:bal|balance)\\b\\.?(?:\\s+(?:in|of|for|on)\\s+[^.;\\n₹]{0,40}?)?\\s*(?:is|:|-)?\\s*(?:rs\\.?|inr|₹|aed|gbp|£)\\s?([\\d,]+(?:\\.\\d{1,2})?)")

/** The balance a message ends with ("Avl Bal Rs.12,345.60"), if it shows one. */
fun balanceIn(body: String): java.math.BigDecimal? = BALANCE.find(body)?.groupValues?.get(1)?.replace(",", "")?.toBigDecimalOrNull()

private val AMOUNT = Regex("(?i)(?:rs\\.?|inr|₹|aed|usd|eur|gbp|[$€£])\\s?(\\d[\\d,]*(?:\\.\\d{1,2})?)")

/** Every amount a message names: an email no rule reads may be about a payment its SMS already recorded. */
fun amountsIn(body: String): List<java.math.BigDecimal> =
    AMOUNT.findAll(body).mapNotNull { it.groupValues[1].replace(",", "").toBigDecimalOrNull() }.toList()
