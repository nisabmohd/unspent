package app.burrow.money.capture

/*
 * Bank emails, read only from the notification a mail app shows for them (docs/CAPTURE.md § Bank emails). The inbox is
 * never opened. Pure: unit-tested.
 */

/** A captured message's source: "SMS", "NOTIFICATION" (a payment app) or this. */
const val SOURCE_EMAIL = "EMAIL"

/** Mail apps whose notifications are looked at, and then only for who sent the mail. */
val MAIL_APPS = setOf(
    "com.google.android.gm",
    "com.google.android.gm.lite",
    "com.microsoft.office.outlook",
    "com.samsung.android.email.provider",
    "com.yahoo.mobile.client.android.mail",
    "ch.protonmail.android",
    "com.fsck.k9",
    "net.thunderbird.android",
)

/** Longest part of a mail kept: a notification shows its first lines only. */
private const val MAIL_MAX = 1_000

/** Words a bank's mail name has beside a short name ("SBI Alerts", "Axis Cards"); a person called Kotak has none. */
private val BANK_WORD = Regex("(?i)\\b(?:bank\\w*|cards?|insta\\w*|alerts?|credit)\\b")

/**
 * Whether a mail from [sender] (the name the notification shows) comes from one of [banks] (the rule packs' names).
 * This is the only thing read of any other mail.
 */
fun isBankMail(sender: String, banks: Collection<String>): Boolean = banks.any { bank ->
    val short = bankShortName(bank)
    when {
        MAIL_NAMES[bank].orEmpty().any { Regex("\\b$it\\b").containsMatchIn(sender) } -> true
        short.lowercase() in NOT_A_BANK_ALONE -> ' ' in bank && sender.contains(bank, ignoreCase = true)
        bank.equals("Bank", ignoreCase = true) -> false
        ' ' in bank && sender.contains(bank, ignoreCase = true) -> true
        sender.trim().equals(short, ignoreCase = true) -> true
        else -> Regex("(?i)\\b" + Regex.escape(short) + "\\b").containsMatchIn(sender) && BANK_WORD.containsMatchIn(sender)
    }
}

/** Capitals a bank also signs its mails with; matched in capitals only, as a person can be called Fab. */
private val MAIL_NAMES = mapOf("First Abu Dhabi Bank" to listOf("FAB"), "Emirates NBD" to listOf("ENBD", "EmiratesNBD"))

/** Short names that also name something else ("Emirates", "Google Alerts", a friend called Bob): only the bank's whole name counts. */
internal val NOT_A_BANK_ALONE = setOf("bob", "emirates", "first", "google", "yes", "bank", "any", "state", "union", "city")

/** Payment apps in the rule packs: their mails are not a bank's. */
private val NOT_BANKS = setOf("Google Pay", "PhonePe", "Paytm")

/** Whose mails are read: the packs' banks, and rules of your own only when they are named after a bank. */
fun mailBankNames(packs: Collection<String>, yours: Collection<String>): Set<String> =
    (packs.filter { it !in NOT_BANKS && !it.startsWith("Any ", ignoreCase = true) } + yours.filter { Regex("(?i)\\bbank\\b").containsMatchIn(it) }).toSet()

/** The mail as the notification shows it, on one line: its subject, then its first lines when they are shown. */
fun mailText(subject: String?, expanded: String?): String {
    val s = subject.orEmpty().trim()
    val e = expanded.orEmpty().trim()
    return (if (e.contains(s)) e else "$s $e").replace(Regex("\\s+"), " ").trim().take(MAIL_MAX)
}

/** The day SMS below ₹500 may stop in India (HDFC, 1 January 2027): Today's note waits for it. */
val INDIA_SMS_LIMIT_FROM: java.time.LocalDate = java.time.LocalDate.of(2027, 1, 1)

/** No bank email read for this long while the switch is on: something is off with mail notifications. */
const val MAIL_QUIET_MS = 7L * 24 * 3_600_000

/** On for a week and nothing came: [since] is when it was turned on, [last] when the last bank email was read. */
fun mailQuiet(since: Long?, last: Long?, now: Long): Boolean = since != null && now - maxOf(since, last ?: 0L) >= MAIL_QUIET_MS
