package app.burrow.money.data

import android.content.Context
import androidx.room.withTransaction
import app.burrow.money.capture.AccountMention
import app.burrow.money.capture.AccountRef
import app.burrow.money.capture.DEDUPE_WINDOW_MS
import app.burrow.money.capture.FoundAccount
import app.burrow.money.capture.SOURCE_EMAIL
import app.burrow.money.capture.accountKind
import app.burrow.money.capture.amountsIn
import app.burrow.money.capture.balanceIn
import app.burrow.money.capture.foundAccounts
import app.burrow.money.capture.isOf
import app.burrow.money.capture.sameAccount
import app.burrow.money.capture.CardRef
import app.burrow.money.capture.matchCard
import app.burrow.money.capture.withCards
import app.burrow.money.capture.BUILT_IN_PACKS
import app.burrow.money.capture.Direction
import app.burrow.money.capture.Rule
import app.burrow.money.capture.RuleBuilder
import app.burrow.money.capture.RuleEngine
import app.burrow.money.capture.RuleFile
import app.burrow.money.capture.RuleFiles
import app.burrow.money.capture.Seen
import app.burrow.money.capture.categoryWords
import app.burrow.money.capture.findDuplicate
import app.burrow.money.capture.looksLikePayment
import app.burrow.money.capture.matchAccount
import app.burrow.money.capture.referenceIn
import app.burrow.money.domain.BudgetPeriod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Payments that recorded themselves: bank SMS, payment apps and bank emails. */
val CAPTURED_SOURCES = setOf("SMS", "NOTIFICATION", app.burrow.money.capture.SOURCE_EMAIL)

/** Payments already saved from one found account's messages, for "Move 3 payments here". */
data class FoundPayments(val txns: List<TxnEntity>, val savedTo: String?, val since: Long?)

/** What happened to an incoming message. */
sealed interface CaptureResult {
    /** Read and waiting for a category: post the capture notification. */
    data class Found(val capture: CaptureEntity) : CaptureResult
    data object Duplicate : CaptureResult
    data object NotUnderstood : CaptureResult
    data object Ignored : CaptureResult
}

/**
 * Auto-capture storage (docs/CAPTURE.md): message rules (yours + built-in packs), captured
 * messages, and turning a capture into a transaction.
 */
class CaptureRepository(
    private val context: Context,
    private val db: UnspentDatabase,
    private val settings: SettingsRepository,
    private val money: MoneyRepository,
    private val engine: RuleEngine,
) {
    private val packs: Map<String, RuleFile> by lazy {
        BUILT_IN_PACKS.associate { p -> p.id to context.assets.open("rules/${p.id}.json").bufferedReader().use { RuleFiles.decode(it.readText()) } }
    }

    fun pack(id: String): RuleFile? = packs[id]

    /** Banks a new card can be from (191): the enabled packs' bank names. */
    fun cardBanks(enabled: Set<String>): List<String> =
        app.burrow.money.capture.cardBanks(enabled.mapNotNull { packs[it] }.flatMap { f -> f.rules.map { it.name } })

    /** Your rules, newest first. */
    val userRules: Flow<List<Rule>> = db.rules().all().map { list ->
        list.mapNotNull { e -> runCatching { RuleFiles.decodeRule(e.json).copy(enabled = e.enabled, userMade = true) }.getOrNull() }
    }.flowOn(Dispatchers.Default)

    fun rule(id: String): Flow<Rule?> = combine(userRules, settings.settings) { mine, _ ->
        mine.firstOrNull { it.id == id } ?: packs.values.firstNotNullOfOrNull { f -> f.rules.firstOrNull { it.id == id } }
    }

    /** How many payments each built-in rule has read, from the messages it read. */
    val packRuleUses: Flow<Map<String, Int>> = db.captures().ruleIds().map { ids -> ids.groupingBy { it }.eachCount() }

    /** Uses of each of your rules. */
    val ruleUses: Flow<Map<String, Int>> = db.rules().all().map { l -> l.associate { it.id to it.uses } }

    /** The order the engine tries: your rules first (newest first), then the packs that are on. */
    val activeRules: Flow<List<Rule>> = combine(userRules, settings.settings) { mine, s ->
        mine.filter { it.enabled } + BUILT_IN_PACKS.filter { it.id in s.enabledPacks }.flatMap { packs[it.id]?.rules.orEmpty() }
    }

    val toReview: Flow<List<CaptureEntity>> = db.captures().withStatus(CaptureStatus.REVIEW)
    val reviewCount: Flow<Int> = db.captures().count(CaptureStatus.REVIEW)
    val notUnderstood: Flow<List<CaptureEntity>> = db.captures().withStatus(CaptureStatus.UNREAD)
    val notUnderstoodCount: Flow<Int> = db.captures().count(CaptureStatus.UNREAD)

    fun savedThisMonth(monthStartDay: Int): Flow<Int> =
        db.captures().savedSince(BudgetPeriod.containing(LocalDate.now(), monthStartDay).startMillis())

    /** Bank names that recorded payments from [source] ("HDFC, ICICI, Kotak"). */
    fun banksSeen(source: String): Flow<List<String>> = combine(db.captures().savedRuleIds(source), activeRules) { ids, rules ->
        ids.mapNotNull { id -> rules.firstOrNull { it.id == id }?.name?.substringBefore(' ') }.distinct()
    }

    /**
     * One message from the SMS receiver or the notification listener. Noise is dropped and never
     * stored; a payment is stored for review (or merged into the same payment seen a moment ago);
     * a money message no rule reads waits for Teach.
     */
    suspend fun handle(source: String, sender: String, body: String, at: Long, extra: List<Rule> = emptyList()): CaptureResult = withContext(Dispatchers.IO) {
        if (engine.isNoise(body)) return@withContext CaptureResult.Ignored
        val rules = activeRules.first() + extra
        val main = settings.settings.first().mainCurrency
        val parsed = engine.parse(sender, body, rules) { c -> minorDigits(c ?: main) }
        if (parsed == null) {
            // An email no rule reads, about a payment its SMS or app already recorded: nothing to teach.
            if (source == SOURCE_EMAIL && recordedElsewhere(body, at, main)) return@withContext CaptureResult.Ignored
            if (!looksLikePayment(sender, body)) return@withContext CaptureResult.Ignored
            db.captures().insert(CaptureEntity(source = source, sender = sender, body = body, receivedAt = at, status = CaptureStatus.UNREAD))
            return@withContext CaptureResult.NotUnderstood
        }
        // "Not a payment" (236): messages like this are skipped, never stored.
        if (parsed.type == app.burrow.money.capture.MoneyType.NOT_PAYMENT) return@withContext CaptureResult.Ignored
        val reference = referenceIn(body)
        val seen = db.captures().since(at - app.burrow.money.capture.DEDUPE_WINDOW_MS)
            .map { Seen(it.id, it.source, it.amount ?: 0, it.account, it.reference, it.receivedAt) }
        val dup = findDuplicate(source, parsed.amountMinor, parsed.account, reference, at, seen)
        val rule = rules.firstOrNull { it.id == parsed.ruleId }
        if (rule?.userMade == true) db.rules().used(rule.id)
        val type = categoryTypeOf(parsed.type)
        val capture = CaptureEntity(
            source = source, sender = sender, body = body, receivedAt = at,
            status = if (dup != null) CaptureStatus.MERGED else CaptureStatus.REVIEW,
            amount = parsed.amountMinor, currency = parsed.currency ?: main, payee = parsed.payee, account = parsed.account,
            direction = parsed.type.stored, ruleId = parsed.ruleId, reference = reference,
            categoryId = if (type == null) null else suggestions(parsed.payee, type, body).firstOrNull(),
            name = nameFor(parsed.payee, body),
        )
        val id = db.captures().insert(capture)
        // The email of this payment came first and wasn't understood: it is this payment.
        if (source != SOURCE_EMAIL) db.captures().unreadMailSince(at - DEDUPE_WINDOW_MS).filter { m -> names(m.body, parsed.amountMinor, capture.currency ?: main) }
            .forEach { db.captures().update(it.copy(status = CaptureStatus.MERGED)) }
        fillBalance(capture, main)
        if (dup != null) CaptureResult.Duplicate else CaptureResult.Found(capture.copy(id = id))
    }

    private fun names(body: String, amount: Long, currency: String): Boolean =
        amountsIn(body).any { runCatching { it.movePointRight(minorDigits(currency)).longValueExact() }.getOrNull() == amount }

    /** Whether the SMS or payment app already recorded the payment an email from [at] is about. */
    private suspend fun recordedElsewhere(body: String, at: Long, main: String): Boolean =
        db.captures().since(at - DEDUPE_WINDOW_MS).any { it.source != SOURCE_EMAIL && it.receivedAt <= at + DEDUPE_WINDOW_MS && names(body, it.amount ?: 0, it.currency ?: main) }

    /**
     * An account added without its balance gets it from the first message that shows one ("Avl Bal Rs.12,345"): the
     * opening balance is set so that the balance is right once the payments still waiting for this account are saved.
     */
    private suspend fun fillBalance(c: CaptureEntity, main: String) {
        val shown = c.account?.let { balanceIn(c.body) } ?: return
        val all = money.accounts.first()
        val from = (bankRules().firstOrNull { engine.isFrom(it, c.sender) }?.name ?: bankOf(c.source, c.sender))?.let { app.burrow.money.capture.bankShortName(it) }
        fun named(account: String, bank: String) = Regex("(?i)\\b" + Regex.escape(bank) + "\\b").containsMatchIn(account)
        val others = bankRules().map { app.burrow.money.capture.bankShortName(it.name) }.filter { !it.equals(from, ignoreCase = true) && it.lowercase() !in app.burrow.money.capture.NOT_A_BANK_ALONE }.toSet()
        val account = all.firstOrNull { a ->
            a.account.type == AccountType.BANK && a.account.number?.let { sameAccount(c.account, it) && app.burrow.money.capture.sharedDigits(c.account, it) >= 3 } == true &&
                // An account named after another bank with the same last digits keeps waiting for its own.
                ((from != null && named(a.account.name, from)) || others.none { named(a.account.name, it) })
        } ?: return
        if (!settings.balanceWaits(account.account.id)) return
        val balance = runCatching { shown.movePointRight(minorDigits(c.currency ?: main)).longValueExact() }.getOrNull() ?: return
        val waiting = db.captures().listWithStatus(CaptureStatus.REVIEW)
            .filter { it.account?.let { n -> sameAccount(n, account.account.number!!) } == true }
            .sumOf { effect(txnTypeOf(app.burrow.money.capture.MoneyType.ofStored(it.direction)), it.amount ?: 0) }
        money.updateAccount(account.account.copy(openingBalance = account.account.openingBalance + balance - waiting - account.balance))
        settings.setBalanceWaits(account.account.id, false)
    }

    private fun effect(type: String, amount: Long) = if (type == TxnType.INCOME || type == TxnType.REFUND) amount else -amount

    // --- accounts found in messages ---

    /**
     * Accounts and cards that messages name but you don't have, oldest first; the dismissed ones never come back.
     * A payment app's own notification names no bank, so only banks count.
     */
    val foundAccounts: Flow<List<FoundAccount>> = combine(
        db.captures().accountsNamed(), money.accounts, money.cards, db.accounts().archivedNumbers(),
        settings.settings.map { it.dismissedAccounts }.distinctUntilChanged(),
    ) { named, accounts, cards, archived, dismissed ->
        val banks = HashMap<String, String?>()
        val mentions = named.mapNotNull { n ->
            val bank = banks.getOrPut(n.sender) { bankOf(n.source, n.sender) } ?: return@mapNotNull null
            AccountMention(n.account, bank, accountKind(n.ruleId, n.body.orEmpty(), n.account), n.count, n.since, named = bankRules().any { engine.isFrom(it, n.sender) })
        }
        val refs = accounts.map { AccountRef(it.account.id, it.account.name, it.account.number, it.account.type) }
        foundAccounts(mentions, withCards(refs, cards.map { CardRef(it.id, it.accountId, it.number) }), archived, dismissed)
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    /** The bank a message is from, for a found account; null for payment apps and Try it's own sample. */
    fun bankOf(source: String, sender: String): String? {
        if (sender == SAMPLE_SENDER || sender == SAMPLE_SENDER_INDIA) return null
        val known = bankRules().firstOrNull { engine.isFrom(it, sender) }?.name
        return if (source == "NOTIFICATION") known?.takeIf { it.contains("Bank", ignoreCase = true) } else known ?: RuleBuilder.senderCore(sender)
    }

    suspend fun dismissAccounts(list: List<FoundAccount>) = settings.dismissAccounts(list.map { it.key }.toSet())
    suspend fun undismissAccounts(list: List<FoundAccount>) = settings.undismissAccounts(list.map { it.key }.toSet())

    /** The payments already saved from [bank]'s messages about [digits], and the account most of them went to. */
    suspend fun paymentsFrom(bank: String, digits: String): FoundPayments = withContext(Dispatchers.Default) {
        val found = FoundAccount(bank, false, digits, 0, 0)
        val banks = HashMap<String, String?>()
        val mine = db.captures().savedWithAccount().filter { c -> found.isOf(banks.getOrPut(c.sender) { bankOf(c.source, c.sender) }, c.account) }
        val txns = mine.mapNotNull { it.txnId }.distinct().chunked(SQL_IDS).flatMap { db.txns().byIds(it) }
        val to = txns.groupingBy { it.accountId }.eachCount().maxByOrNull { it.value }?.key
        FoundPayments(txns, to?.let { db.accounts().byId(it)?.name }, mine.firstOrNull { c -> txns.any { it.id == c.txnId } }?.receivedAt)
    }

    /**
     * A found account was added as [accountId]: [move] its payments to it. A bank account then holds [balance], or 0
     * until a message shows it when none was typed; a new card owes [balance] when one was typed, else what moved.
     * [keepBalance]: a card that joined an existing bill, whose opening balance is not this screen's to set.
     */
    suspend fun adopt(accountId: Long, digits: String, move: List<TxnEntity>, balance: Long?, keepBalance: Boolean) = db.withTransaction {
        val cardId = matchCard(digits, accountId, cardRefs())
        move.map { it.id }.chunked(SQL_IDS).forEach { db.txns().moveTo(it, accountId, cardId) }
        val a = db.accounts().byId(accountId) ?: return@withTransaction
        if (keepBalance || (a.type == AccountType.CARD && balance == null)) return@withTransaction
        val moved = move.sumOf { effect(it.type, it.amount) }
        money.updateAccount(a.copy(openingBalance = (balance ?: 0) - moved))
    }

    /** When the last bank email was read, for "None in 7 days · check mail notifications". */
    val lastMailAt: Flow<Long?> = db.captures().lastFrom(SOURCE_EMAIL)

    /** The banks whose emails are read: those in the packs that are on, and your own rules named after a bank. */
    suspend fun mailBanks(): Set<String> {
        val yours = userRules.first().map { it.id }.toSet()
        val (mine, packs) = activeRules.first().partition { it.id in yours }
        return app.burrow.money.capture.mailBankNames(packs.map { it.name }, mine.map { it.name })
    }

    /**
     * Two or three categories to offer: the ones usually picked for this merchant first (most often,
     * then latest: what you chose wins), then the one the words in the message point at ("petrol",
     * "medicines", "Swiggy"), then the most used overall, then the defaults.
     */
    suspend fun suggestions(payee: String?, type: String, body: String = "", count: Int = OFFERED): List<Long> {
        val ofKind = ofKind(money.categories.first(), type)
        return offer(usual(payee, type, count), wordCategory(payee, body, ofKind), db.txns().topCategories(type, count + 1), ofKind, count)
    }

    private suspend fun usual(payee: String?, type: String, count: Int): List<Long> =
        payee?.let { db.txns().usualCategoriesFor(tidyPayee(it), it.trim(), type, count) }.orEmpty()

    private fun ofKind(categories: List<CategoryEntity>, type: String) =
        categories.filter { !it.archived && it.kind == if (type == TxnType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE }

    private fun wordCategory(payee: String?, body: String, ofKind: List<CategoryEntity>): Long? =
        categoryWords(payee, body)?.let { w -> ofKind.filter { it.icon == w.icon }.minByOrNull { it.sortOrder }?.id }

    private fun offer(usual: List<Long>, words: Long?, top: List<Long>, ofKind: List<CategoryEntity>, count: Int): List<Long> =
        (usual + listOfNotNull(words) + top + ofKind.map { it.id }).distinct().take(count)

    /** What To review shows of a payment besides its own fields. [known]: see [CaptureRepository.knownCategory]. */
    data class ReviewFacts(val accountId: Long?, val suggestions: List<Long>, val known: Long?, /** It came by SMS and by email, and is kept once. */ val twice: Boolean = false)

    /**
     * [ReviewFacts] of every payment in [list], by id: the same answers as [accountFor], [suggestions] and
     * [knownCategory], but accounts, cards, rules and the most used categories are read once for the whole list,
     * and each merchant once (docs/PERFORMANCE.md).
     */
    suspend fun reviewFacts(
        list: List<CaptureEntity>, categories: List<CategoryEntity>, accounts: List<AccountWithBalance>, rules: List<Rule>,
    ): Map<Long, ReviewFacts> {
        if (list.isEmpty()) return emptyMap()
        val refs = accountRefs(accounts)
        val kinds = listOf(TxnType.INCOME, TxnType.EXPENSE).associateWith { ofKind(categories, it) }
        val top = kinds.mapValues { (type, _) -> db.txns().topCategories(type, OFFERED + 1) }
        val usual = HashMap<Pair<String?, String>, List<Long>>()
        val merged = db.captures().mergedSince(list.minOf { it.receivedAt } - DEDUPE_WINDOW_MS)
        return list.associate { c ->
            val account = matchAccount(c.account, rules.firstOrNull { it.id == c.ruleId }?.name, refs)
            val type = categoryTypeOf(app.burrow.money.capture.MoneyType.ofStored(c.direction))
            val pair = setOf("SMS", SOURCE_EMAIL)
            val twice = c.source in pair && merged.any { m ->
                m.source in pair && m.source != c.source && kotlin.math.abs(m.receivedAt - c.receivedAt) <= DEDUPE_WINDOW_MS &&
                    (m.amount?.let { it == c.amount } ?: names(m.body, c.amount ?: 0, c.currency ?: "INR"))
            }
            c.id to if (type == null) ReviewFacts(account, emptyList(), null, twice) else {
                val picked = usual.getOrPut(c.payee to type) { usual(c.payee, type, OFFERED) }
                val words = wordCategory(c.payee, c.body, kinds.getValue(type))
                ReviewFacts(account, offer(picked, words, top.getValue(type), kinds.getValue(type), OFFERED), picked.firstOrNull() ?: words, twice)
            }
        }
    }

    /**
     * The expense's own name: what you called this merchant last time (its alias), else the message's
     * plain word ("Petrol"), else a readable UPI id ("third.wave@okicici" → "Third Wave"). Null keeps the merchant.
     */
    suspend fun nameFor(merchant: String?, body: String): String? {
        val alias = merchant?.let { db.txns().aliasFor(tidyPayee(it), it.trim()) }
        // A readable payee names it ("swiggy.food@icici" is Swiggy Food, never "Food"); the message's plain word
        // ("Petrol", "Medicines") only names a payment whose payee is missing or a code.
        val readable = merchant?.let(::upiName) ?: merchant?.takeIf(::readablePayee)
        return (alias ?: merchant?.let(::upiName) ?: (if (readable == null) categoryWords(merchant, body)?.name else null))
            ?.takeIf { merchant == null || !it.equals(tidyPayee(merchant), ignoreCase = true) }
    }

    /** The account a capture is about, from its digits or its bank's name. */
    suspend fun accountFor(capture: CaptureEntity): Long? {
        val bank = activeRules.first().firstOrNull { it.id == capture.ruleId }?.name
        return matchAccount(capture.account, bank, accountRefs(money.accounts.first()))
    }

    private suspend fun accountRefs(all: List<AccountWithBalance>): List<AccountRef> =
        withCards(all.map { AccountRef(it.account.id, it.account.name, it.account.number, it.account.type) }, cardRefs())

    private suspend fun cardRefs() = db.cards().allNow().map { CardRef(it.id, it.accountId, it.number) }

    /**
     * Runs when a payment leaves To review (saved, ignored, opened in New expense), so its
     * notification goes too: a payment already dealt with never waits in the shade.
     */
    var onResolved: (Long) -> Unit = {}

    /** Saves a capture as a transaction with [categoryId]; returns the new transaction's id. */
    suspend fun save(captureId: Long, categoryId: Long?): Long? {
        val c = db.captures().get(captureId) ?: return null
        if (c.status != CaptureStatus.REVIEW || c.amount == null) return c.txnId
        val accountId = accountFor(c) ?: return null
        val now = System.currentTimeMillis()
        val kind = app.burrow.money.capture.MoneyType.ofStored(c.direction)
        // A refund links to the expense it pays back (same payee, the 60 days before) and takes its
        // category, so it lowers that spending; never income. A transfer has no category.
        val original = if (kind == app.burrow.money.capture.MoneyType.REFUND) c.payee?.let { p ->
            db.txns().refundMatch(tidyPayee(p), p.trim(), c.receivedAt - REFUND_WINDOW_MS, c.receivedAt, c.amount)
        } else null
        val type = txnTypeOf(kind)
        val category = when {
            kind == app.burrow.money.capture.MoneyType.TRANSFER -> null
            original != null -> original.categoryId
            else -> categoryId ?: c.categoryId
        }
        val txnId = money.save(
            TxnEntity(
                type = type, amount = c.amount, currency = c.currency ?: "INR", baseAmount = c.amount,
                accountId = accountId, categoryId = category, refundOf = original?.id,
                // The expense is named by the message's words when it had some; the merchant stays hidden.
                payee = c.name ?: c.payee?.let(::tidyPayee), merchant = c.payee?.let(::tidyPayee),
                at = c.receivedAt, source = c.source, createdAt = now, updatedAt = now,
                cardId = matchCard(c.account, accountId, cardRefs()),
            ),
        )
        db.captures().update(c.copy(status = CaptureStatus.SAVED, txnId = txnId, categoryId = category))
        onResolved(captureId)
        return txnId
    }

    /** Undo of a save: the transaction goes, the capture waits in To review again. */
    suspend fun unsave(captureId: Long) = db.withTransaction {
        val c = db.captures().get(captureId) ?: return@withTransaction
        c.txnId?.let { money.delete(it) }
        db.captures().update(c.copy(status = CaptureStatus.REVIEW, txnId = null))
    }

    suspend fun setStatus(captureId: Long, status: String) {
        db.captures().get(captureId)?.let { db.captures().update(it.copy(status = status)) }
        if (status != CaptureStatus.REVIEW) onResolved(captureId)
    }

    /** The user picked the category (Review sheet, What was it for?): the payment is ready to save. */
    suspend fun setCategory(captureId: Long, categoryId: Long) {
        db.captures().get(captureId)?.let { db.captures().update(it.copy(categoryId = categoryId, categoryPicked = true)) }
    }

    /**
     * The category Unspent *knows* for a payment (To review's Ready to save, 44): the one usually picked for this
     * merchant, else the one the message's words point at ("petrol", "Swiggy"). Null = a new shop: the guess is only
     * "your most used", so To review asks (Pick a category).
     */
    suspend fun knownCategory(payee: String?, type: String, body: String = ""): Long? {
        usual(payee, type, 1).firstOrNull()?.let { return it }
        return wordCategory(payee, body, ofKind(money.categories.first(), type))
    }

    /**
     * The bank a message came from, by name ("AX-KOTAKB" → "Kotak Bank"): the first rule whose sender matches, the
     * catch-all "any bank" rules left out. Null when no rule knows the sender (show the sender itself).
     */
    suspend fun bankName(sender: String): String? = activeRules.first().firstOrNull { r ->
        ".any." !in r.id && engine.isFrom(r, sender)
    }?.name

    suspend fun get(id: Long): CaptureEntity? = db.captures().get(id)

    /** "Open it to edit first": the capture was saved from New expense as [txnId]. */
    suspend fun markSaved(captureId: Long, txnId: Long, categoryId: Long?) {
        db.captures().get(captureId)?.let { db.captures().update(it.copy(status = CaptureStatus.SAVED, txnId = txnId, categoryId = categoryId)) }
        onResolved(captureId)
    }

    /** Drops message text older than 30 days (docs/CAPTURE.md § Keep). Run on app start. */
    suspend fun forgetOldText(now: Long = System.currentTimeMillis()) = db.captures().forgetTextBefore(now - 30L * 24 * 60 * 60 * 1000)

    // --- your rules ---

    suspend fun saveRule(rule: Rule) = db.rules().upsert(
        CaptureRuleEntity(id = rule.id, json = RuleFiles.encodeRule(rule.copy(userMade = true)), enabled = rule.enabled, userMade = true, createdAt = System.currentTimeMillis()),
    )

    /**
     * A new rule's name from its sender: the bank a built-in pack knows it as ("JM-HDFCBK-S" →
     * "HDFC Bank"), else the app's name for a notification, else the sender's own name ("JIOPAY").
     * A second rule from the same bank gets "HDFC Bank 2". Null without a sender.
     */
    suspend fun ruleNameFor(sender: String): String? = withContext(Dispatchers.IO) {
        val s = sender.trim().ifBlank { return@withContext null }
        val base = bankRules().firstOrNull { r -> engine.isFrom(r, s) }?.name
            ?: if (RuleBuilder.isPackage(s)) runCatching {
                context.packageManager.run { getApplicationLabel(getApplicationInfo(s, 0)).toString() }
            }.getOrElse { s.substringAfterLast('.').replaceFirstChar { it.uppercase() } }
            else RuleBuilder.senderCore(s)
        uniqueName(base)
    }

    /** Built-in rules for one bank or app (not the "Any bank" ones), in pack order. */
    private fun bankRules(): Sequence<Rule> = packs.values.asSequence().flatMap { it.rules }
        .filter { !it.id.contains(".any.") && !it.name.startsWith("Any ", ignoreCase = true) && it.name != "Bank" }

    /** [base], or "HDFC Bank 2" when one of your rules already has that name. */
    private suspend fun uniqueName(base: String, except: String? = null): String {
        val taken = userRules.first().filter { it.id != except }.map { it.name.lowercase() }.toSet()
        return (sequenceOf(base) + generateSequence(2) { it + 1 }.map { "$base $it" })
            .first { it.lowercase() !in taken }.take(RULE_NAME_MAX)
    }

    /**
     * Rules taught from a sender like "JM-HDFCBK-S" before 0.4.0 matched any sender ending in "S" and
     * were named "S". Each gets its bank back: from the first message it read, else from its example
     * message (a built-in rule that reads it, or the bank's name in the text). Run on app start and after a restore.
     */
    suspend fun repairShortSenders() = withContext(Dispatchers.IO) {
        val short = Regex("""\(\?i\)[A-Za-z0-9]\$""")
        for (e in db.backup().rules()) {
            if (!e.userMade) continue
            val rule = runCatching { RuleFiles.decodeRule(e.json) }.getOrNull() ?: continue
            if (!short.matches(rule.sender)) continue
            val fixed: Pair<String, String>? = db.captures().firstSenderFor(rule.id)
                ?.takeIf { RuleBuilder.senderCore(it).length >= 2 }
                ?.let { sender -> RuleBuilder.senderPattern(sender) to (bankRules().firstOrNull { r -> runCatching { Regex(r.sender).containsMatchIn(sender) }.getOrDefault(false) }?.name ?: RuleBuilder.senderCore(sender)) }
                ?: rule.example?.let { text ->
                    val bank = bankRules().firstOrNull { r -> runCatching { Regex(r.pattern).containsMatchIn(text) }.getOrDefault(false) }
                        ?: bankRules().firstOrNull { r -> text.contains(r.name, ignoreCase = true) }
                    bank?.let { it.sender to it.name }
                }
            fixed ?: continue
            val name = if (rule.name.length <= 1) uniqueName(fixed.second, except = rule.id) else rule.name
            db.rules().setJson(rule.id, RuleFiles.encodeRule(rule.copy(sender = fixed.first, name = name, userMade = true)))
        }
    }

    suspend fun setRuleEnabled(id: String, on: Boolean) = db.rules().setEnabled(id, on)

    /** Gives one of your rules a new name; blank names are ignored. */
    suspend fun renameRule(rule: Rule, name: String) {
        val clean = name.trim().take(RULE_NAME_MAX)
        if (clean.isEmpty() || !rule.userMade) return
        db.rules().setJson(rule.id, RuleFiles.encodeRule(rule.copy(name = clean, userMade = true)))
    }

    suspend fun deleteRule(id: String) = db.rules().delete(id)

    /**
     * After a new rule: messages that were waiting are tried again; the ones it now reads move to
     * To review. Returns how many.
     */
    suspend fun retryNotUnderstood(): Int {
        val waiting = db.captures().listWithStatus(CaptureStatus.UNREAD)
        val rules = activeRules.first()
        val main = settings.settings.first().mainCurrency
        var moved = 0
        for (c in waiting) {
            val p = engine.parse(c.sender, c.body, rules) { cur -> minorDigits(cur ?: main) } ?: continue
            if (rules.firstOrNull { it.id == p.ruleId }?.userMade == true) db.rules().used(p.ruleId)
            // Taught "Not a payment": the waiting message goes, like one skipped on arrival.
            if (p.type == app.burrow.money.capture.MoneyType.NOT_PAYMENT) { db.captures().update(c.copy(status = CaptureStatus.IGNORED)); continue }
            val type = categoryTypeOf(p.type)
            db.captures().update(
                c.copy(
                    status = CaptureStatus.REVIEW, amount = p.amountMinor, currency = p.currency ?: main, payee = p.payee,
                    account = p.account, direction = p.type.stored, ruleId = p.ruleId, reference = referenceIn(c.body),
                    categoryId = if (type == null) null else suggestions(p.payee, type, c.body).firstOrNull(), name = nameFor(p.payee, c.body),
                ),
            )
            moved++
        }
        return moved
    }
}

/** "THIRD WAVE COFFE" → "Third Wave Coffe"; UPI ids ("thirdwave@okicici") stay as they are. */
fun tidyPayee(raw: String): String =
    if (raw.contains('@') || raw.any { it.isLowerCase() }) raw.trim()
    else raw.trim().lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

/**
 * A readable name from a UPI id: "third.wave@okicici" → "Third Wave", "thirdwave@okicici" → "Thirdwave".
 * Phone numbers and machine ids ("paytmqr281005050101@paytm", "9876543210@ybl") give null. Pure: unit-tested.
 */
fun upiName(raw: String): String? {
    val id = raw.trim()
    val at = id.indexOf('@')
    if (at <= 0 || id.any { it.isWhitespace() }) return null
    val local = id.substring(0, at)
    if (local.count { it.isDigit() } >= 4) return null
    val words = local.split('.', '_', '-').filter { it.isNotBlank() && it.any(Char::isLetter) }
    if (words.isEmpty()) return null
    return words.joinToString(" ") { w -> w.filter { it.isLetterOrDigit() }.lowercase().replaceFirstChar { it.uppercase() } }
}

/** Try it's made-up messages come from these: never a found account. The India one still reads as HDFC. */
const val SAMPLE_SENDER = "UNSPENT"
const val SAMPLE_SENDER_INDIA = "UN-HDFCBK"

/** Ids in one SQL statement (SQLite allows 999). */
private const val SQL_IDS = 900

/** Longest rule name kept (it shows as a row title and a header). */
const val RULE_NAME_MAX = 40

/** How many categories a payment is offered. */
private const val OFFERED = 3

/** How far back a refund looks for the expense it pays back. */
const val REFUND_WINDOW_MS = 60L * 24 * 3_600_000

/** The transaction a capture of [type] becomes. */
fun txnTypeOf(type: app.burrow.money.capture.MoneyType): String = when (type) {
    app.burrow.money.capture.MoneyType.INCOME -> TxnType.INCOME
    app.burrow.money.capture.MoneyType.REFUND -> TxnType.REFUND
    app.burrow.money.capture.MoneyType.TRANSFER -> TxnType.TRANSFER
    else -> TxnType.EXPENSE
}

/** Which categories a capture of [type] picks from: income ones for income, none for a transfer, else spending. */
fun categoryTypeOf(type: app.burrow.money.capture.MoneyType): String? = when (type) {
    app.burrow.money.capture.MoneyType.INCOME -> TxnType.INCOME
    app.burrow.money.capture.MoneyType.TRANSFER, app.burrow.money.capture.MoneyType.NOT_PAYMENT -> null
    else -> TxnType.EXPENSE
}

/** A payee that reads as a name: letters, not a UPI id and not a code of four or more digits. */
fun readablePayee(raw: String): Boolean {
    val p = raw.trim()
    return '@' !in p && p.any(Char::isLetter) && p.count(Char::isDigit) < 4
}
