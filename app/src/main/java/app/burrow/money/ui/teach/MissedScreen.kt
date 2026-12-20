package app.burrow.money.ui.teach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.burrow.money.R
import app.burrow.money.data.CaptureEntity
import app.burrow.money.data.CaptureRepository
import app.burrow.money.data.CaptureStatus
import app.burrow.money.ui.capture.senderName
import app.burrow.money.ui.components.Chip
import app.burrow.money.ui.components.EmptyState
import app.burrow.money.ui.components.IconCircle
import app.burrow.money.ui.components.LocalSnackbar
import app.burrow.money.ui.components.MessageBox
import app.burrow.money.ui.components.ScreenTopBar
import app.burrow.money.ui.components.TonalIconButton
import app.burrow.money.ui.components.confirm
import app.burrow.money.ui.components.threshold
import app.burrow.money.ui.rememberDateText
import app.burrow.money.ui.theme.UnspentType
import app.burrow.money.ui.theme.Shapes
import app.burrow.money.ui.theme.Space
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A message not understood (116): the bank by name ("Kotak Bank", never "AX-KOTAKB") and Unspent's own reading of it. */
@Immutable
data class MissedRow(val capture: CaptureEntity, val bank: String?, val reading: TeachState)

/**
 * Not understood as CheckCards (116, 244; final 12 Nov): every message Unspent couldn't read, newest first, each with
 * what Unspent reads in it now. A type picked on the card ([pickType]) reads it again; Yes, save keeps the rule.
 */
class MissedViewModel(
    private val capture: CaptureRepository,
    private val engine: app.burrow.money.capture.RuleEngine,
    private val fallbackName: String,
) : ViewModel() {
    private val picked = kotlinx.coroutines.flow.MutableStateFlow<Map<Long, app.burrow.money.capture.MoneyType>>(emptyMap())

    private val answered = app.burrow.money.ui.review.Answered()

    /** The last pass: a message is read again only when its type is picked or the rules change. */
    private class Read(val rules: List<app.burrow.money.capture.Rule>, val rows: Map<Pair<CaptureEntity, app.burrow.money.capture.MoneyType?>, MissedRow>)

    @Volatile private var last = Read(emptyList(), emptyMap())

    /** Off the main thread, one whole pass at a time: a change during a pass starts one more after it, never cancels it. */
    private val waiting = kotlinx.coroutines.flow.combine(capture.notUnderstood, picked, capture.activeRules, ::Triple)
        .conflate()
        .map { (list, p, rules) ->
            val known = last.takeIf { it.rules == rules }?.rows.orEmpty()
            val names = HashMap<String, Pair<String?, String?>>() // sender → its bank, a new rule's name
            val rows = list.associate { c ->
                val key = c to p[c.id]
                key to (known[key] ?: run {
                    val (bank, ruleName) = names.getOrPut(c.sender) { capture.bankName(c.sender) to capture.ruleNameFor(c.sender) }
                    val name = ruleName ?: fallbackName
                    val start = TeachState(text = c.body, sender = c.sender, receivedAt = c.receivedAt, step = null, picks = emptyMap(), bank = bank ?: ruleName.orEmpty())
                    val read = readMessage(start, engine, name)
                    MissedRow(c, bank, p[c.id]?.let { t -> rebuildRule(read.copy(pickedType = t), engine, name) } ?: read)
                })
            }
            last = Read(rules, rows)
            rows.values.toList()
        }

    val state: StateFlow<List<MissedRow>?> = answered.hide(waiting) { it.capture.id }
        .flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Did money go out or in? (244): the chip picked on the card. */
    fun pickType(id: Long, type: app.burrow.money.capture.MoneyType) = picked.update { it + (id to type) }

    /**
     * Yes, save (116): the rule is kept and every waiting message it reads moves on (to To review). Undo removes the
     * rule and puts those messages back here.
     */
    fun save(id: Long, onDone: (suspend () -> Unit) -> Unit) {
        val row = state.value?.firstOrNull { it.capture.id == id } ?: return
        val read = row.reading.rule ?: return
        if (!row.reading.canSave || !answered.take(id)) return
        viewModelScope.launch {
            val done = answered.run {
                // The rule saved a moment ago may have read this one too: it has moved on already.
                if (capture.get(id)?.status != CaptureStatus.UNREAD) return@run null
                // Its own id: messages read in one pass can share a millisecond, and one rule would replace the other.
                val rule = read.copy(id = "user.${System.currentTimeMillis()}")
                val before = capture.notUnderstood.first().map { it.id }.toSet()
                capture.saveRule(rule)
                capture.retryNotUnderstood()
                rule.id to before - capture.notUnderstood.first().map { it.id }.toSet()
            } ?: return@launch
            val (ruleId, moved) = done
            if (id !in moved) answered.giveBack(listOf(id))
            onDone {
                capture.deleteRule(ruleId)
                moved.forEach { capture.setStatus(it, CaptureStatus.UNREAD) }
                answered.giveBack(moved)
            }
        }
    }

    /** Not a payment, or not worth a rule: out of the list, with Undo. */
    fun ignore(id: Long, onDone: (suspend () -> Unit) -> Unit) {
        if (!answered.take(id)) return
        viewModelScope.launch {
            answered.run { capture.setStatus(id, CaptureStatus.IGNORED) }
            onDone { capture.setStatus(id, CaptureStatus.UNREAD); answered.giveBack(listOf(id)) }
        }
    }
}
