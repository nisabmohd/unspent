package app.burrow.money.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.burrow.money.R
import app.burrow.money.ui.capture.rememberCapturePaused
import app.burrow.money.ui.components.AddFab
import app.burrow.money.ui.components.UnspentButton
import app.burrow.money.ui.components.ButtonKind
import app.burrow.money.ui.components.EmptyState
import app.burrow.money.ui.components.LinkButton
import app.burrow.money.ui.components.ListGroup
import app.burrow.money.ui.components.LocalSnackbar
import app.burrow.money.ui.components.Note
import app.burrow.money.ui.components.SectionHeader
import app.burrow.money.ui.components.TabScreen
import app.burrow.money.ui.components.TonalIconButton
import app.burrow.money.ui.rememberDateText
import app.burrow.money.ui.theme.Space
import app.burrow.money.ui.txn.TxnRow
import java.time.LocalDate

/**
 * Today (04, 06, 09): notes first, the budget hero, Recent with "See all".
 * With no transactions at all it shows only the empty state. Widgets come on Day 19.
 */
@Composable
fun TodayScreen(
    vm: TodayViewModel,
    onAdd: () -> Unit,
    onAccounts: () -> Unit,
    onOpen: (Long) -> Unit,
    onSeeAll: () -> Unit,
    onReview: () -> Unit,
    onMissed: () -> Unit = {},
    onCaptureIntro: () -> Unit,
    onFixCapture: () -> Unit,
    onBill: (Long) -> Unit,
    onCategory: (Long) -> Unit,
    onGoal: (Long) -> Unit,
    /** Plan › Coming up. */
    onComingUp: () -> Unit = {},
    /** Goes up by one each time the Today tab is tapped: scroll back to the top. */
    scrollToTop: Int = 0,
    onSetUp: (app.burrow.money.ui.setup.SetupItem) -> Unit = {},
    onAddFound: (app.burrow.money.capture.FoundAccount, Int) -> Unit = { _, _ -> },
    onHowEmails: () -> Unit = {},
) {
    val state by vm.state.collectAsStateWithLifecycle()
    TodayContent(
        state, onAdd, onAccounts, onOpen, onSeeAll, onReview, onMissed, onCaptureIntro, onFixCapture, onBill, onCategory, onGoal,
        onComingUp, scrollToTop, onMarkPaid = vm::markPaid,
        onSetUp = onSetUp, onSetupOff = vm::setSetupOff, onAddFound = onAddFound, onDismissFound = vm::dismissFound,
        onMail = vm::setMail, onMailNoteOff = vm::setMailNoteOff, onHowEmails = onHowEmails,
    )
}

/**
 * Today drawn from [state] alone (null: still loading, nothing drawn), so tests can hand it any
 * state. [onMarkPaid] gets the bill and a callback with its Undo.
 */
@Composable
fun TodayContent(
    state: TodayUiState?,
    onAdd: () -> Unit,
    onAccounts: () -> Unit,
    onOpen: (Long) -> Unit,
    onSeeAll: () -> Unit,
    onReview: () -> Unit,
    onMissed: () -> Unit,
    onCaptureIntro: () -> Unit,
    onFixCapture: () -> Unit,
    onBill: (Long) -> Unit,
    onCategory: (Long) -> Unit,
    onGoal: (Long) -> Unit,
    onComingUp: () -> Unit,
    scrollToTop: Int,
    onMarkPaid: (Long, (undo: suspend () -> Unit) -> Unit) -> Unit,
    onSetUp: (app.burrow.money.ui.setup.SetupItem) -> Unit = {},
    onSetupOff: (Boolean) -> Unit = {},
    onAddFound: (app.burrow.money.capture.FoundAccount, Int) -> Unit = { _, _ -> },
    onDismissFound: (List<app.burrow.money.capture.FoundAccount>, Boolean) -> Unit = { _, _ -> },
    onMail: (Boolean) -> Unit = {},
    onMailNoteOff: (Boolean) -> Unit = {},
    onHowEmails: () -> Unit = {},
) {
    var setupOpen by rememberSaveable { mutableStateOf(false) }
    var mailSheet by rememberSaveable { mutableStateOf(false) }
    val dates = rememberDateText()
    val money = app.burrow.money.ui.LocalMoney.current
    val today = remember { LocalDate.now() }
    val snackbar = LocalSnackbar.current
    val context = LocalContext.current
    TabScreen(
        title = stringResource(R.string.tab_today),
        actions = {
            TonalIconButton(painterResource(R.drawable.ic_account_balance_wallet_regular), stringResource(R.string.accounts), onClick = onAccounts)
            TonalIconButton(painterResource(R.drawable.ic_add_regular), stringResource(R.string.add_expense), onClick = onAdd)
        },
        fab = { AddFab(stringResource(R.string.add_expense), onAdd) },
    ) { padding ->
        val s = state ?: return@TabScreen // nothing drawn until the data is in: no "₹0" flash
        val paused = rememberCapturePaused(s.smsCapture, s.appCapture, s.mailCapture)
        val capture = app.burrow.money.ui.capture.rememberCaptureStatus(s.smsCapture, s.appCapture, s.mailCapture)
        val setup = app.burrow.money.ui.setup.setupStates(capture, s.backupOn)
        val needs = setup.filterValues { it != app.burrow.money.ui.setup.SetupState.ON }.keys
        // No transactions yet, but payments the app found wait: show Today with its note to them,
        // not "Nothing here yet" (2026-11-02).
        val waiting = s.showReview && (s.toReview > 0 || s.notUnderstood > 0)
        val empty = s.isEmpty && !waiting
        // One thing under the hero at a time, the first that applies (the calm rule, 25 Dec): payments to review, the
        // setup card (only before the first transaction), an account found, the ₹500 note, messages not understood.
        val ask = when {
            s.toReview > 0 && s.showReview -> Ask.REVIEW
            s.isEmpty && !s.setupOff && needs.isNotEmpty() -> Ask.SETUP
            s.found.isNotEmpty() -> Ask.FOUND
            s.mailNote && capture.mailApp -> Ask.MAIL
            s.notUnderstood > 0 && s.showReview -> Ask.MISSED
            else -> null
        }
        val list = androidx.compose.foundation.lazy.rememberLazyListState()
        app.burrow.money.ui.components.KeepTopVisible(list, paused)
        androidx.compose.runtime.LaunchedEffect(scrollToTop) { if (scrollToTop > 0) list.scrollToItem(0) }
        app.burrow.money.ui.components.BlockGap { LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = padding, verticalArrangement = Arrangement.spacedBy(Space.block)) {
            if (paused != null) {
                item(key = "paused", contentType = "note") {
                    Note(
                        icon = painterResource(R.drawable.ic_notifications_paused_duotone),
                        title = stringResource(R.string.capture_paused),
                        line = stringResource(paused),
                        action = stringResource(R.string.fix_it),
                        onAction = onFixCapture,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            if (!empty || s.hero.budget != null) item(key = "hero", contentType = "hero") { BudgetHero(s.hero, Modifier.animateItem(), s.topCard, s.balance) }
            if (ask == Ask.REVIEW) {
                item(key = "review", contentType = "note") {
                    Note(
                        icon = painterResource(R.drawable.ic_sms_duotone),
                        title = pluralStringResource(R.plurals.n_to_review, s.toReview, s.toReview),
                        line = stringResource(R.string.found_in_messages),
                        onClick = onReview,
                        modifier = Modifier.animateItem(),
                    )
                }
            } else if (ask == Ask.MISSED) {
                // Messages no rule could read: one note to Not understood, so they never stay out of sight.
                item(key = "missed", contentType = "note") {
                    Note(
                        icon = painterResource(R.drawable.ic_help_duotone),
                        title = pluralStringResource(R.plurals.n_not_understood, s.notUnderstood, s.notUnderstood),
                        line = stringResource(R.string.teach_once_line),
                        onClick = onMissed,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            if (ask == Ask.SETUP) item(key = "setup", contentType = "note") {
                Note(
                    icons = needs.map { painterResource(app.burrow.money.ui.setup.setupIcon(it)) }, title = app.burrow.money.ui.setup.setupTitle(needs), line = stringResource(R.string.setup_line),
                    onDismiss = { onSetupOff(true); snackbar.show(context.getString(R.string.setup_later)) { onSetupOff(false) } },
                    action = stringResource(R.string.set_up), onAction = { setupOpen = true }, modifier = Modifier.animateItem(),
                )
            }
            if (ask == Ask.FOUND) item(key = "found", contentType = "note") {
                app.burrow.money.ui.accounts.FoundAccountsNote(s.found, onAddFound, onDismissFound, Modifier.animateItem())
            }
            if (ask == Ask.MAIL) item(key = "mail", contentType = "note") {
                Note(
                    icon = painterResource(R.drawable.ic_envelope_duotone),
                    title = stringResource(R.string.mail_note_title),
                    line = stringResource(R.string.mail_note_line),
                    action = stringResource(R.string.turn_on),
                    onAction = { mailSheet = true },
                    onDismiss = { onMailNoteOff(true); snackbar.show(context.getString(R.string.wont_show_again)) { onMailNoteOff(false) } },
                    modifier = Modifier.animateItem(),
                )
            }
            if (empty) item(key = "empty", contentType = "empty") {
                EmptyState(
                    shape = if (ask == Ask.SETUP) null else ({ app.burrow.money.ui.components.Ghost(painterResource(R.drawable.ic_receipt_long_regular)) }),
                    title = stringResource(R.string.empty_title),
                    line = stringResource(if (capture.anyOn) R.string.empty_today_line_on else R.string.empty_today_line),
                    // With the card above, its Set up is the next step.
                    button = if (!capture.wanted && ask != Ask.SETUP) ({ UnspentButton(stringResource(R.string.record_for_me), onCaptureIntro, kind = ButtonKind.TONAL) }) else null,
                )
            }
            // "₹35,449 coming up this week · 3 payments · Netflix today" (04): opens Coming up.
            if (!empty && s.comingThisWeek.isNotEmpty()) item(key = "coming", contentType = "coming") {
                val first = s.comingThisWeek.first()
                val n = s.comingThisWeek.size
                ListGroup(Modifier.animateItem()) {
                    app.burrow.money.ui.components.ListRow(
                        stringResource(R.string.coming_up_this_week, money.plain(s.comingThisWeek.filter { !it.income }.sumOf { it.amount })), 0, 1,
                        supporting = stringResource(R.string.dot_join, pluralStringResource(R.plurals.n_payments, n, n), stringResource(R.string.name_due, first.name, dates.due(first.date, today).replaceFirstChar { it.lowercase() })),
                        lead = { app.burrow.money.ui.components.IconCircle(painterResource(R.drawable.ic_event_upcoming_duotone)) },
                        trailing = { app.burrow.money.ui.components.Chevron() },
                        onClick = onComingUp,
                    )
                }
            }
            if (!empty && s.shown.isNotEmpty()) item(key = "widgets", contentType = "widgets") {
                TodayWidgets(
                    s.widgets, s.shown, s.order, s.hero,
                    onWeek = onSeeAll, onBill = onBill,
                    onMarkPaid = { id -> onMarkPaid(id) { undo -> snackbar.show(context.getString(R.string.marked_paid), undo) } },
                    onNetWorth = onAccounts, onCategory = onCategory, onGoal = onGoal,
                )
            }
            // Header and rows as one block, so the rows keep the group's 2 dp gap.
            if (s.recent.isNotEmpty()) item(key = "recent", contentType = "recent") {
                Column(Modifier.animateItem()) {
                    SectionHeader(stringResource(R.string.recent), trailing = { LinkButton(stringResource(R.string.see_all), onSeeAll) })
                    ListGroup {
                        s.recent.forEachIndexed { i, t ->
                            key(t.txn.id) { TxnRow(t, i, s.recent.size, dates, today, onClick = { onOpen(t.txn.id) }) }
                        }
                    }
                }
            }
        } }
        if (setupOpen) app.burrow.money.ui.setup.SetupSheet(setup, { setupOpen = false; onSetUp(it) }, { setupOpen = false })
        if (mailSheet) app.burrow.money.ui.capture.BankEmailsSheet(
            on = s.mailCapture, allowed = capture.appsAllowed, appsOn = s.appCapture,
            onTurnOn = { mailSheet = false; app.burrow.money.ui.capture.turnOnMail(context, capture.appsAllowed, snackbar, onMail) },
            onHow = { mailSheet = false; onHowEmails() }, onDismiss = { mailSheet = false },
        )
    }
}

/** What Today asks under the hero: one at a time. */
private enum class Ask { REVIEW, SETUP, FOUND, MAIL, MISSED }
