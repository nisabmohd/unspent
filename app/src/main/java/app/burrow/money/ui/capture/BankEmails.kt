package app.burrow.money.ui.capture

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.burrow.money.R
import app.burrow.money.capture.CaptureAccess
import app.burrow.money.ui.components.ButtonKind
import app.burrow.money.ui.components.Chevron
import app.burrow.money.ui.components.FactLine
import app.burrow.money.ui.components.IconCircle
import app.burrow.money.ui.components.IntroCard
import app.burrow.money.ui.components.IntroPanel
import app.burrow.money.ui.components.ListGroup
import app.burrow.money.ui.components.ListRow
import app.burrow.money.ui.components.Mark
import app.burrow.money.ui.components.MarkStyle
import app.burrow.money.ui.components.MessageText
import app.burrow.money.ui.components.ScreenTopBar
import app.burrow.money.ui.components.SheetBody
import app.burrow.money.ui.components.SheetFooter
import app.burrow.money.ui.components.SheetHeader
import app.burrow.money.ui.components.UndoSnackbar
import app.burrow.money.ui.components.UnspentButton
import app.burrow.money.ui.components.UnspentSheet
import app.burrow.money.ui.theme.Size
import app.burrow.money.ui.theme.Space
import app.burrow.money.ui.theme.UnspentType

/** Turns Bank emails on: at once when notification access is there, else Android's page asks next. */
fun turnOnMail(context: Context, allowed: Boolean, snackbar: UndoSnackbar, onSet: (Boolean) -> Unit) {
    onSet(true)
    if (allowed) snackbar.show(context.getString(R.string.mail_on_snack))
    else runCatching { context.startActivity(CaptureAccess.listenerSettings()) }
}

/**
 * Read bank emails: the three things it needs, before turning it on. [on]: it is on already and nothing came, so the
 * same list says what to check. [allowed]: notification access is given; [appsOn]: because Payment apps is on.
 */
@Composable
fun BankEmailsSheet(on: Boolean, allowed: Boolean, appsOn: Boolean, onTurnOn: () -> Unit, onHow: () -> Unit, onDismiss: () -> Unit) {
    UnspentSheet(onDismiss) {
        SheetHeader(stringResource(R.string.mail_sheet_title), onDismiss, stringResource(R.string.mail_sheet_line))
        SheetBody {
            // Facts, not rows: there is nothing to tap in them.
            FactLine(painterResource(R.drawable.ic_envelope_duotone), stringResource(R.string.mail_need_email), stringResource(R.string.mail_need_email_line))
            FactLine(painterResource(R.drawable.ic_notifications_duotone), stringResource(R.string.mail_need_notify), stringResource(R.string.mail_need_notify_line))
            FactLine(
                painterResource(R.drawable.ic_shield_check_duotone), stringResource(R.string.mail_need_access),
                stringResource(if (!allowed) R.string.mail_access_next else if (appsOn) R.string.mail_access_on_apps else R.string.mail_access_on), done = allowed,
            )
            ListGroup {
                ListRow(
                    stringResource(R.string.mail_how), 0, 1, lead = { IconCircle(painterResource(R.drawable.ic_info_duotone)) },
                    trailing = { Chevron() }, onClick = onHow,
                )
            }
        }
        SheetFooter {
            if (on && allowed) UnspentButton(stringResource(R.string.done), onDismiss, Modifier.weight(1f), height = Size.buttonBottom)
            else {
                UnspentButton(stringResource(R.string.not_now), onDismiss, Modifier.weight(1f), ButtonKind.TONAL, height = Size.buttonBottom)
                UnspentButton(stringResource(R.string.turn_on), onTurnOn, Modifier.weight(1f), height = Size.buttonBottom)
            }
        }
    }
}

private const val SAMPLE_MAIL = "Rs.320.00 debited from A/c **1234 to VPA swiggy@icici"

/** How emails are read: only from the notification the mail app shows, and what that can't see. */
@Composable
fun HowEmailsScreen(onBack: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScreenTopBar(painterResource(R.drawable.ic_arrow_back_regular), stringResource(R.string.back), onBack, title = stringResource(R.string.mail_how))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Space.screen).padding(bottom = Space.screen),
            verticalArrangement = Arrangement.spacedBy(Space.block),
        ) {
            IntroPanel {
                IntroCard(Modifier.fillMaxWidth(), tilt = -2f) {
                    IconCircle(painterResource(R.drawable.ic_envelope_duotone))
                    Column {
                        Text(stringResource(R.string.mail_how_from), style = UnspentType.label, color = c.onSurfaceVariant)
                        val payee = SAMPLE_MAIL.indexOf("swiggy")
                        MessageText(SAMPLE_MAIL, listOf(Mark(0 until "Rs.320.00".length, MarkStyle.STRONG), Mark(payee until SAMPLE_MAIL.length, MarkStyle.STRONG)))
                    }
                }
            }
            Spacer(Modifier.height(Space.small))
            Text(stringResource(R.string.mail_how_title), style = UnspentType.title, color = c.onSurface, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.mail_how_line), style = UnspentType.body, color = c.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(Space.small))
            FactLine(painterResource(R.drawable.ic_notifications_off_duotone), stringResource(R.string.mail_how_none), stringResource(R.string.mail_how_none_line))
            FactLine(painterResource(R.drawable.ic_shield_check_duotone), stringResource(R.string.mail_how_other), stringResource(R.string.mail_how_other_line))
        }
    }
}
