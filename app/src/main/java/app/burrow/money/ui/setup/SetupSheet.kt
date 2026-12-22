package app.burrow.money.ui.setup

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.burrow.money.BuildConfig
import app.burrow.money.R
import app.burrow.money.ui.components.Chevron
import app.burrow.money.ui.components.IconCircle
import app.burrow.money.ui.components.ListGroup
import app.burrow.money.ui.components.ListRow
import app.burrow.money.ui.components.SheetBody
import app.burrow.money.ui.components.SheetFooter
import app.burrow.money.ui.components.SheetHeader
import app.burrow.money.ui.components.UnspentButton
import app.burrow.money.ui.components.UnspentSheet
import app.burrow.money.ui.joinedNames
import app.burrow.money.ui.theme.Size
import app.burrow.money.ui.theme.Space
import app.burrow.money.ui.theme.UnspentType

@DrawableRes
fun setupIcon(item: SetupItem): Int = when (item) {
    SetupItem.SMS -> R.drawable.ic_sms_duotone
    SetupItem.APPS -> R.drawable.ic_notifications_duotone
    SetupItem.EMAILS -> R.drawable.ic_envelope_duotone
    SetupItem.BACKUP -> R.drawable.ic_backup_duotone
}

/** "Bank SMS, payment apps, bank emails and backup": the title of Today's note and its sheet. */
@Composable
fun setupTitle(items: Collection<SetupItem>): String = joinedNames(
    items.map {
        stringResource(
            when (it) {
                SetupItem.SMS -> R.string.setup_name_sms
                SetupItem.APPS -> R.string.setup_name_apps
                SetupItem.EMAILS -> R.string.setup_name_emails
                SetupItem.BACKUP -> R.string.setup_name_backup
            },
        )
    },
).replaceFirstChar { it.titlecase() }

/** The optional extras (25 Dec), from Today's card: each with On when it is on; a tap opens its own screen. */
@Composable
fun SetupSheet(states: Map<SetupItem, SetupState>, onItem: (SetupItem) -> Unit, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    UnspentSheet(onDismiss) {
        SheetHeader(setupTitle(states.keys), onDismiss, stringResource(R.string.setup_sheet_line))
        SheetBody {
            ListGroup {
                states.entries.forEachIndexed { i, (item, state) ->
                    val refused = state == SetupState.REFUSED
                    ListRow(
                        stringResource(
                            when (item) {
                                SetupItem.SMS -> R.string.bank_sms
                                SetupItem.APPS -> R.string.payment_apps
                                SetupItem.EMAILS -> R.string.bank_emails
                                SetupItem.BACKUP -> R.string.backup
                            },
                        ), i, states.size,
                        supporting = stringResource(
                            when {
                                refused -> R.string.setup_refused
                                item == SetupItem.SMS -> R.string.setup_sms_line
                                item == SetupItem.APPS -> R.string.setup_apps_line
                                item == SetupItem.EMAILS -> R.string.bank_emails_off
                                BuildConfig.DRIVE_BACKUP -> R.string.setup_backup_line
                                else -> R.string.setup_backup_line_folder
                            },
                        ),
                        supportingColor = if (refused) c.error else c.onSurfaceVariant,
                        lead = { IconCircle(painterResource(setupIcon(item))) },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.grid)) {
                                if (state == SetupState.ON) Text(stringResource(R.string.on), style = UnspentType.body, color = c.onSurfaceVariant)
                                Chevron()
                            }
                        },
                        onClick = { onItem(item) },
                    )
                }
            }
            Text(stringResource(R.string.setup_sheet_end), style = UnspentType.body, color = c.onSurfaceVariant, modifier = Modifier.padding(horizontal = Space.headingInset))
        }
        SheetFooter { UnspentButton(stringResource(R.string.done), onDismiss, Modifier.fillMaxWidth(), height = Size.buttonBottom) }
    }
}
