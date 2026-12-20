package app.burrow.money.ui.capture

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.burrow.money.ui.components.Note
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.burrow.money.R
import app.burrow.money.capture.CaptureAccess
import app.burrow.money.capture.CaptureStatus
import app.burrow.money.ui.components.UnspentSwitch
import app.burrow.money.ui.components.CenterTitleHeader
import app.burrow.money.ui.components.Chevron
import app.burrow.money.ui.components.IconCircle
import app.burrow.money.ui.components.ListGroup
import app.burrow.money.ui.components.ListRow
import app.burrow.money.ui.components.LocalSnackbar
import app.burrow.money.ui.components.ScreenTopBar
import app.burrow.money.ui.theme.Space

/**
 * Auto-capture (48): how many payments it recorded, the Bank SMS, Payment apps and Bank emails switches,
 * messages not understood (→ Teach), Message rules, Try it, How it works. A settings screen: plain
 * lists, no explanations beyond one line.
 */
@Composable
fun AutoCaptureScreen(
    vm: AutoCaptureViewModel,
    onBack: () -> Unit,
    onTeach: (Long) -> Unit,
    onRules: () -> Unit,
    onHowItWorks: () -> Unit,
    onHowEmails: () -> Unit,
    /** Customise › Transactions, and what it is set to now. */
    paymentFound: String = app.burrow.money.data.PaymentFound.ASK,
    onPaymentFound: () -> Unit = {},
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val s = state ?: return
    val context = LocalContext.current
    // The same answer as the More tile and Today's note: saved switches against what Android allows.
    val status = rememberCaptureStatus(s.sms, s.apps, s.mail)
    // Set when a switch was turned on but Android still says no: on a downloaded APK that is
    // Restricted settings, and the note shows the way out.
    var smsRefused by rememberSaveable { mutableStateOf(false) }
    val askSms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val granted = CaptureAccess.smsGranted(context)
        smsRefused = !granted
        vm.setSms(granted)
    }
    val restricted = remember { CaptureAccess.restrictedSettingsLikely(context) }
    AutoCaptureContent(
        s, status, restricted, smsRefused,
        onSms = { on -> if (on && !status.smsAllowed) askSms.launch(CaptureAccess.permissionsToAsk()) else vm.setSms(on) },
        onApps = { on ->
            // Saved as wanted; it shows on once access is given in system settings.
            if (on && !status.appsAllowed) runCatching { context.startActivity(CaptureAccess.listenerSettings()) }
            vm.setApps(on)
        },
        onAppInfo = { runCatching { context.startActivity(CaptureAccess.appInfo(context)) } },
        onTryIt = vm::tryIt,
        onBack = onBack, onTeach = onTeach, onRules = onRules, onHowItWorks = onHowItWorks,
        paymentFound = paymentFound, onPaymentFound = onPaymentFound,
        onMail = { on -> vm.setMail(on) }, onMailQuietOff = { vm.setMailQuietOff(it) }, onHowEmails = onHowEmails,
    )
}

/**
 * Auto-capture drawn from [s] and [status] (what Android allows) alone, so tests can hand it any
 * state. [restricted]: installed from a file; [smsRefused]: Android just said no to SMS.
 */
@Composable
fun AutoCaptureContent(
    s: AutoCaptureState,
    status: CaptureStatus,
    restricted: Boolean,
    smsRefused: Boolean,
    onSms: (Boolean) -> Unit,
    onApps: (Boolean) -> Unit,
    onAppInfo: () -> Unit,
    onTryIt: () -> Unit,
    onBack: () -> Unit,
    onTeach: (Long) -> Unit,
    onRules: () -> Unit,
    onHowItWorks: () -> Unit,
    paymentFound: String = app.burrow.money.data.PaymentFound.ASK,
    onPaymentFound: () -> Unit = {},
    onMail: (Boolean) -> Unit = {},
    onMailQuietOff: (Boolean) -> Unit = {},
    onHowEmails: () -> Unit = {},
) {
    var mailSheet by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbar = LocalSnackbar.current
    val smsAccess = status.smsAllowed
    val appsAccess = status.appsAllowed
    // A switch shows on only when it is on AND Android lets it read: never "on" with nothing recorded.
    val smsOn = status.smsOn
    val appsOn = status.appsOn
    val anyOn = status.anyOn
    // Warn only when nothing records: SMS working is enough, Payment apps is optional.
    val blocked = restricted && !anyOn && ((smsRefused && !smsAccess) || ((s.apps || s.mail) && !appsAccess))

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScreenTopBar(painterResource(R.drawable.ic_arrow_back_regular), stringResource(R.string.back), onBack, title = stringResource(R.string.auto_capture))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Space.screen).padding(bottom = Space.screen),
            verticalArrangement = Arrangement.spacedBy(Space.block),
        ) {
            val percent = s.trust.percent
            if (blocked) {
                Note(
                    painterResource(R.drawable.ic_error_regular), stringResource(R.string.restricted_title),
                    line = stringResource(R.string.restricted_line),
                    action = stringResource(R.string.app_info), onAction = onAppInfo,
                )
            } else if (!anyOn) {
                Note(
                    painterResource(R.drawable.ic_sms_regular), stringResource(R.string.capture_off_title),
                    line = stringResource(if (status.smsInBuild) R.string.capture_off_line else R.string.capture_off_line_apps),
                )
            }
            // On for a week and no bank email came (290): asked once, then never again.
            if (anyOn && status.mailOn && s.mailQuiet) Note(
                painterResource(R.drawable.ic_envelope_regular), stringResource(R.string.mail_quiet_title), line = stringResource(R.string.mail_quiet_line),
                action = stringResource(R.string.check), onAction = { mailSheet = true },
                onDismiss = { onMailQuietOff(true); snackbar.show(context.getString(R.string.wont_show_again)) { onMailQuietOff(false) } },
            )
            // Off or blocked (145, 146): the note, the two switches and How it works only; no header.
            if (!anyOn) Unit else if (percent != null && s.trust.found > 0) {
                // Trust in capture (15): how much of this month it recorded by itself.
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxWidth().padding(vertical = Space.small),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                ) {
                    app.burrow.money.ui.components.RingPercent(percent / 100f, androidx.compose.material3.MaterialTheme.colorScheme.primary, androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer, app.burrow.money.ui.theme.Size.ringTrust)
                    androidx.compose.foundation.layout.Spacer(Modifier.height(Space.block))
                    androidx.compose.material3.Text(stringResource(R.string.recorded_by_itself), style = app.burrow.money.ui.theme.UnspentType.title, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    androidx.compose.material3.Text(
                        pluralStringResource(R.plurals.trust_line, s.trust.total, s.trust.found, s.trust.total, s.trust.typed),
                        style = app.burrow.money.ui.theme.UnspentType.body, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            } else {
                CenterTitleHeader(
                    painterResource(R.drawable.ic_sms_regular),
                    pluralStringResource(R.plurals.payments_recorded, s.recordedThisMonth, s.recordedThisMonth),
                    line = stringResource(R.string.recorded_line),
                )
            }
            val switches = buildList<@Composable (Int, Int) -> Unit> {
                if (status.smsInBuild) add { i, n ->
                    ListRow(
                        stringResource(R.string.bank_sms), i, n,
                        supporting = stringResource(R.string.bank_sms_line), // one fixed line: the list of banks seen changed and got cut off
                        lead = { IconCircle(painterResource(R.drawable.ic_sms_duotone)) },
                        trailing = {
                            UnspentSwitch(smsOn, onSms)
                        },
                    )
                }
                add { i, n ->
                    ListRow(
                        stringResource(R.string.payment_apps), i, n, supporting = stringResource(R.string.payment_apps_line),
                        lead = { IconCircle(painterResource(R.drawable.ic_notifications_duotone)) },
                        trailing = {
                            UnspentSwitch(appsOn, onApps)
                        },
                    )
                }
                add { i, n ->
                    // On, but Android blocks it: the line says so in red and opens the sheet. No mail app (360): it can't be turned on.
                    val noApp = !status.mailApp && !status.mailOn
                    val wrong = s.mail && !appsAccess && !noApp
                    ListRow(
                        stringResource(R.string.bank_emails), i, n,
                        supporting = stringResource(
                            when {
                                noApp -> R.string.needs_mail_app
                                !s.mail -> R.string.bank_emails_off
                                !appsAccess -> R.string.bank_emails_no_access
                                else -> R.string.bank_emails_on
                            },
                        ),
                        supportingColor = androidx.compose.material3.MaterialTheme.colorScheme.run { if (wrong) error else onSurfaceVariant },
                        lead = { IconCircle(painterResource(R.drawable.ic_envelope_duotone)) },
                        trailing = {
                            UnspentSwitch(status.mailOn, { on -> if (on && noApp) snackbar.show(context.getString(R.string.install_mail_app)) else if (on) mailSheet = true else { onMail(false); snackbar.show(context.getString(R.string.mail_off_snack)) } })
                        },
                        onClick = if (wrong) ({ mailSheet = true }) else null,
                    )
                }
            }
            ListGroup { switches.forEachIndexed { i, r -> r(i, switches.size) } }
            // Shown even with capture off: messages read earlier still wait to be taught.
            if (s.notUnderstood > 0) {
                ListGroup {
                    ListRow(
                        pluralStringResource(R.plurals.n_not_understood, s.notUnderstood, s.notUnderstood), 0, 1,
                        supporting = stringResource(R.string.teach_the_ones_missed),
                        lead = { IconCircle(painterResource(R.drawable.ic_help_duotone)) },
                        trailing = { Chevron() },
                        onClick = { onTeach(0L) }, // the list of messages not understood
                    )
                }
            }
            if (anyOn) {
                ListGroup {
                    ListRow(
                        stringResource(R.string.when_payment_found), 0, 1, supporting = stringResource(app.burrow.money.ui.more.paymentFoundLabel(paymentFound)),
                        lead = { IconCircle(painterResource(R.drawable.ic_edit_note_duotone)) }, onClick = onPaymentFound,
                    )
                }
                ListGroup {
                    ListRow(
                        stringResource(R.string.message_rules), 0, 1, supporting = if (s.indiaPack) stringResource(R.string.rules_line, s.yourRules) else pluralStringResource(R.plurals.rules_line_yours, s.yourRules, s.yourRules),
                        lead = { IconCircle(painterResource(R.drawable.ic_rule_duotone)) }, trailing = { Chevron() }, onClick = onRules,
                    )
                }
            }
            ListGroup {
                val n = if (anyOn) 3 else 2
                if (anyOn) ListRow(
                    stringResource(R.string.try_it), 0, n, supporting = stringResource(R.string.try_it_line),
                    lead = { IconCircle(painterResource(R.drawable.ic_play_arrow_duotone)) },
                    onClick = { onTryIt(); snackbar.show(context.getString(R.string.sample_sent)) },
                )
                ListRow(
                    stringResource(R.string.how_it_works), n - 2, n,
                    lead = { IconCircle(painterResource(R.drawable.ic_info_duotone)) }, onClick = onHowItWorks,
                )
                ListRow(
                    stringResource(R.string.mail_how), n - 1, n,
                    lead = { IconCircle(painterResource(R.drawable.ic_envelope_duotone)) }, onClick = onHowEmails,
                )
            }
        }
    }
    if (mailSheet) BankEmailsSheet(
        on = s.mail, allowed = appsAccess, appsOn = s.apps,
        onTurnOn = { mailSheet = false; turnOnMail(context, appsAccess, snackbar, onMail) },
        onHow = { mailSheet = false; onHowEmails() }, onDismiss = { mailSheet = false },
    )
}
