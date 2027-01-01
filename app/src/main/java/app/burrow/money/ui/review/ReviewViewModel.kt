package app.burrow.money.ui.review

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.burrow.money.capture.Direction
import app.burrow.money.capture.Part
import app.burrow.money.capture.RuleEngine
import app.burrow.money.data.CaptureEntity
import app.burrow.money.data.CaptureRepository
import app.burrow.money.data.CaptureStatus
import app.burrow.money.data.CategoryEntity
import app.burrow.money.data.CategoryKind
import app.burrow.money.data.MoneyRepository
import app.burrow.money.data.TxnType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import app.burrow.money.capture.isOf
import app.burrow.money.ui.accounts.label

/** One payment waiting in To review. */
@Immutable
data class ReviewItem(
    val capture: CaptureEntity,
    val category: CategoryEntity?,
    /** Chips: the suggestions, with the chosen category first. */
    val chips: List<CategoryEntity>,
    /** Every category of the payment's kind, for "More". */
    val allCategories: List<CategoryEntity>,
    val accountName: String?,
    /** The bank or app the message came from ("HDFC Bank"). */
    val from: String,
    val spans: Map<Part, IntRange>,
    /**
     * Ready to save (44): Unspent knows this shop (its usual category, or the message's words), the user picked a
     * category, or it needs none (a transfer). Otherwise it waits under Pick a category ("Unspent isn't sure").
     */
    val sure: Boolean = true,
    /** It came by SMS and by email, and is kept once. */
    val twice: Boolean = false,
) {
    val mail get() = capture.source == app.burrow.money.capture.SOURCE_EMAIL

    /** Money in (income, refund): shown with +. */
    val isIncome get() = app.burrow.money.capture.MoneyType.ofStored(capture.direction).direction == Direction.IN
    val type get() = app.burrow.money.capture.MoneyType.ofStored(capture.direction)
}

/** To review (44): payments the app found, each saved with one tap, or all at once. */
class ReviewViewModel(
    private val capture: CaptureRepository,
    private val money: MoneyRepository,
    private val engine: RuleEngine,
    /** Play's rating card at a calm moment (play build; AppContainer.maybeAskForReview). */
    private val reviewPrompt: suspend (android.app.Activity) -> Unit = {},
) : ViewModel() {

    fun askForReview(activity: android.app.Activity) {
        viewModelScope.launch { reviewPrompt(activity) }
    }


    /** Messages no rule could read: a row to Not understood, so they are one tap away from here. */
    val notUnderstood: StateFlow<Int> = capture.notUnderstoodCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val answered = Answered()

    /** Accounts these messages name that you don't have: the note above the cards. */
    private val found = capture.foundAccounts
    val foundAccounts: StateFlow<List<app.burrow.money.capture.FoundAccount>> = found.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun dismissFound(list: List<app.burrow.money.capture.FoundAccount>, dismiss: Boolean) {
        viewModelScope.launch { if (dismiss) capture.dismissAccounts(list) else capture.undismissAccounts(list) }
    }

    /** Built off the main thread, one whole pass at a time: a change during a pass starts one more after it, never cancels it. */
    private val waiting = combine(combine(capture.toReview, found, ::Pair), money.categories, money.accounts, capture.activeRules) { list, cats, accounts, rules ->
        Quad(list, cats, accounts, rules)
    }.conflate().map { (waiting, cats, accounts, rules) ->
        val (list, found) = waiting
        val facts = capture.reviewFacts(list, cats, accounts, rules)
        list.map { c ->
            // Income picks income categories; a refund the spending one it lowers; a transfer none.
            val type = app.burrow.money.data.categoryTypeOf(app.burrow.money.capture.MoneyType.ofStored(c.direction))
            val kind = if (type == TxnType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
            val ofKind = if (type == null) emptyList() else cats.filter { it.kind == kind }
            val chosen = cats.firstOrNull { it.id == c.categoryId }
            val fact = facts.getValue(c.id)
            val suggested = fact.suggestions.mapNotNull { id -> ofKind.firstOrNull { it.id == id } }
            val rule = rules.firstOrNull { it.id == c.ruleId }
            ReviewItem(
                capture = c,
                category = chosen,
                chips = (listOfNotNull(chosen) + suggested).distinctBy { it.id }.take(3),
                allCategories = ofKind,
                // "HDFC Bank ••1125" while that account isn't added yet, else where it will be saved.
                accountName = found.firstOrNull { f -> f.isOf(capture.bankOf(c.source, c.sender), c.account) }?.label ?: accounts.firstOrNull { it.account.id == fact.accountId }?.account?.name,
                from = rule?.name ?: c.sender,
                spans = rule?.let { engine.parseWith(it, null, c.body)?.spans }.orEmpty(),
                sure = isSure(c, fact.known),
                twice = fact.twice,
            )
        }
    }

    val state: StateFlow<List<ReviewItem>?> = answered.hide(waiting) { it.capture.id }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun choose(captureId: Long, categoryId: Long) {
        viewModelScope.launch { capture.setCategory(captureId, categoryId) }
    }

    fun save(captureId: Long, onDone: (suspend () -> Unit) -> Unit) {
        if (!answered.take(captureId)) return
        viewModelScope.launch {
            if (answered.run { capture.save(captureId, null) } == null) answered.giveBack(listOf(captureId))
            else onDone { capture.unsave(captureId); answered.giveBack(listOf(captureId)) }
        }
    }

    fun ignore(captureId: Long, onDone: (suspend () -> Unit) -> Unit) {
        if (!answered.take(captureId)) return
        viewModelScope.launch {
            answered.run { capture.setStatus(captureId, CaptureStatus.IGNORED) }
            onDone { capture.setStatus(captureId, CaptureStatus.REVIEW); answered.giveBack(listOf(captureId)) }
        }
    }

    /** Ready to save: no category needed, picked by the user, or the one Unspent knows for this shop ([known]). */
    private fun isSure(c: CaptureEntity, known: Long?): Boolean {
        val type = app.burrow.money.capture.MoneyType.ofStored(c.direction)
        return when {
            app.burrow.money.data.categoryTypeOf(type) == null || c.categoryPicked -> true
            c.categoryId == null -> false
            type == app.burrow.money.capture.MoneyType.REFUND -> true
            else -> known == c.categoryId
        }
    }

    /** "Save 2 ready" / "Save all 3" (44, 242): every payment that is ready, never one Unspent isn't sure of. */
    fun saveReady(onDone: (Int, suspend () -> Unit) -> Unit) {
        viewModelScope.launch {
            val saved = answered.run {
                // Read the list fresh (the screen's copy may lag a save a moment ago); count only what saved.
                val list = capture.toReview.first()
                val facts = capture.reviewFacts(list, money.categories.first(), money.accounts.first(), capture.activeRules.first())
                val ready = list.filter { isSure(it, facts.getValue(it.id).known) }.map { it.id }
                answered.takeAll(ready)
                ready.filter { capture.save(it, null) != null }.also { answered.giveBack(ready - it.toSet()) }
            }
            onDone(saved.size) { saved.forEach { capture.unsave(it) }; answered.giveBack(saved) }
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
