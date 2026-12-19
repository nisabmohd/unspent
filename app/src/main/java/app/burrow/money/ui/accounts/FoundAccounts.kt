package app.burrow.money.ui.accounts

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.burrow.money.R
import app.burrow.money.capture.FoundAccount
import app.burrow.money.ui.components.ButtonKind
import app.burrow.money.ui.components.IconCircle
import app.burrow.money.ui.components.ListGroup
import app.burrow.money.ui.components.ListRow
import app.burrow.money.ui.components.LocalSnackbar
import app.burrow.money.ui.components.Note
import app.burrow.money.ui.components.SheetBody
import app.burrow.money.ui.components.SheetFooter
import app.burrow.money.ui.components.SheetHeader
import app.burrow.money.ui.components.UnspentButton
import app.burrow.money.ui.components.UnspentSheet
import app.burrow.money.ui.joinedNames
import app.burrow.money.ui.theme.Size

/** "HDFC Bank ••1125": an account you don't have yet, in the sheet's rows and on a review card. */
val FoundAccount.label get() = "$bank ••$digits"

/** [label] in the sheet's rows; "Account ••7781" when the message doesn't say which bank it is (351). */
@Composable
private fun FoundAccount.rowTitle() = if (named) label else stringResource(if (card) R.string.card_dots else R.string.account_dots, digits)

private fun FoundAccount.icon() = if (card) R.drawable.ic_credit_card_duotone else R.drawable.ic_account_balance_duotone

/**
 * "New account ••1125 · Found in a message from HDFC Bank · Not now · Add", the same on Today and in To review. Two or
 * more are one note whose See lists them; the list comes back after each Add until all are in ([onAdd] gets how many it
 * listed at first). Not now dismisses all of them for good, with Undo.
 */
@Composable
fun FoundAccountsNote(found: List<FoundAccount>, onAdd: (FoundAccount, Int) -> Unit, onDismiss: (List<FoundAccount>, Boolean) -> Unit, modifier: Modifier = Modifier) {
    if (found.isEmpty()) return
    val snackbar = LocalSnackbar.current
    var open by rememberSaveable { mutableStateOf(false) }
    // How many the sheet listed when its first Add was tapped: it opens again on return, until none is left.
    var listed by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { if (listed > 0) open = true }
    val one = found.singleOrNull()
    val digits = found.map { "••${it.digits}" }
    // Three or more: the first two by name, the rest as a number.
    val named = if (digits.size <= 2) joinedNames(digits) else stringResource(R.string.and_n_more, digits.take(2).joinToString(", "), digits.size - 2)
    val gone = stringResource(R.string.wont_ask_about, named)
    Note(
        icon = painterResource(one?.icon() ?: R.drawable.ic_account_balance_duotone),
        title = if (one != null) stringResource(if (one.card) R.string.new_card_digits else R.string.new_account_digits, one.digits)
            else pluralStringResource(R.plurals.n_new_accounts, found.size, found.size),
        line = if (one != null) { if (one.named) stringResource(R.string.found_from_bank, one.bank) else stringResource(R.string.found_bank_message) } else stringResource(R.string.found_several_line, named),
        action = stringResource(if (one != null) R.string.add else R.string.see),
        onAction = { if (one != null) onAdd(one, 1) else open = true },
        onDismiss = { onDismiss(found, true); snackbar.show(gone) { onDismiss(found, false) } },
        modifier = modifier,
    )
    val close = { open = false; listed = 0 }
    if (open) UnspentSheet(close) {
        SheetHeader(pluralStringResource(R.plurals.n_new_accounts, found.size, found.size), close, stringResource(R.string.found_sheet_line))
        SheetBody {
            ListGroup {
                found.forEachIndexed { i, f ->
                    ListRow(
                        f.rowTitle(), i, found.size,
                        supporting = stringResource(R.string.dot_join, stringResource(if (f.card) R.string.card else R.string.account_kind), pluralStringResource(R.plurals.n_payments, f.count, f.count)),
                        lead = { IconCircle(painterResource(f.icon())) },
                        trailing = { UnspentButton(stringResource(R.string.add), { if (listed == 0) listed = found.size; open = false; onAdd(f, listed) }, kind = ButtonKind.TONAL, height = Size.buttonSmall) },
                    )
                }
            }
        }
        SheetFooter { UnspentButton(stringResource(R.string.done), close, Modifier.fillMaxWidth(), height = Size.buttonBottom) }
    }
}
