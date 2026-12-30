# Changelog

## 0.5.0
- A new name and logo: Burrow is now **Unspent**, and its mark is a coin filled to a level, with a wave as its surface: how much is left. It replaces the three arches everywhere: app icon, themed icon, notifications, About, widgets and the store. Your data, backups and updates carry on as before.
- Bank emails (optional): Unspent can record payments your bank only emails, read from your mail app's notification. It never opens your inbox or asks for your email password. Turn it on in More › Auto-capture; How emails are read explains it. An email it can't read waits in Not understood; check it once and the next ones are read.
- New accounts found in messages: when a bank message names an account or card you haven't added, Today and Review offer to add it, filled in, and can move its payments there. Dismiss it and Unspent never asks about that account again.
- Optional extras in one place: an empty Today offers Bank SMS, payment apps, bank emails and backup in one note. Not now puts it away; Auto-capture and Backup are always in More.
- One look for every notice: payments to review, a new account, capture paused, over budget, goal reached. The words first, then Not now and one button under them, or a chevron when a tap opens something.
- A goal saved in full tells its story: how long it took, how far ahead of its date, what you saved a month. I bought it records the purchase from the accounts that saved for it, with Undo; Keep saving raises the target; Start a new goal opens one.
- Over budget pages start with a note that takes you to where the money went.
- More says exactly how things stand: which source has no access, that only emails are read, that nothing came yet this month, when the last backup was, that one didn't save or that its folder is gone.
- An update you downloaded but didn't install waits in More (GitHub build).
- High contrast: with the phone's contrast set to high, words are darker and every card has an outline.
- The selected tab's icon in the bottom bar is now two-tone.
- Tapping the Sunday review or a bill reminder opens it also when other Unspent notifications are waiting; Android used to bundle them, and the tap opened Today.
- Colours from wallpaper: text on the highlighted tile, notes and the main card is readable on every phone. The logo in About and Welcome takes your colour.
- Google Drive backup (Google Play and GitHub builds): connect your own Google account and Unspent keeps an encrypted copy in a hidden app folder in your Drive, made with your backup password before it leaves the phone. Restore picks a backup to bring back. The F-Droid build has no Google code and no Drive.
- New expense: typing a Paid to name no longer closes the keyboard and jumps to the amount on phones with a tall keyboard (Samsung). Closing the keyboard leaves only the amount's cursor blinking, not one in Paid to as well.
- Unspent opens empty: no more sample transactions to clear away. Skip adding an account and you start with Cash, so your first payment can be saved at once; the same after Delete all data.
- Review keeps up with quick taps: a card leaves the moment you tap Save or Ignore, instead of the list standing still until you stop. Tapping Save twice quickly no longer records the payment twice.
- Quick scrolling on the time wheel, or in any sheet's list, no longer drags the sheet down and closes it.
- Edit account has Fix balance: the same row and sheet as the account page, with Undo. It replaces the Opening balance line that only pointed there.
- Backup: once a password is set, the row shows its last characters ("••••d123 · tap to change"), and Change password says older backups still open with the old one.
- About shows "Your data stays yours" (and, on F-Droid, where updates come from) as a line under the version; the list keeps only things you can tap. On Google Play it starts with Rate Unspent, as Play updates the app itself.
- Clearer lines under settings and actions: each says what you get, such as "Your week in 30 seconds · Sundays, 6:00 PM" for the Sunday review and "A day before each bill is due, at 9:00 AM" for bill reminders.
- List rows no longer cut their second line short with "…": a title or its line wraps to two lines, and a wrapped title's lines sit closer together.
- New store screenshots and feature graphic with the new logo: a plain headline that says what each screen does, over the screen itself.

## 0.4.2
- Auto-capture with only Bank SMS on no longer warns "Android is blocking access", and Today no longer says capture is paused, when payment app notifications aren't allowed: SMS alone is enough, and Payment apps is optional.
- Add expense widget: your first two favourites sit under the + as pills ("₹20 Chai"). One tap saves it; the pill reads "Saved · tap to undo" for 4 seconds.
- Next bill widget: the bill's own category circle, a ✓ that marks it paid ("Marked paid · Netflix"), and "· 2 more this week" when more are due. With nothing due this week it says "Nothing due" and opens Coming up.
- Widget previews in the picker show the new Add expense and Next bill.
- Widgets look right at any size a launcher gives them: on tall or narrow cells they rearrange instead of leaving text cut off (the amount shrinks to fit, Add expense keeps its favourites at the bottom, Next bill wraps its name), and each has a smallest and largest size.
- Adding or removing a favourite updates the Add expense widget at once.
- Add money, Pay card bill, Pay EMI, Prepay, Settle up and a goal's Add money always have an account to pay from: Add no longer does nothing when the sheet opens before your accounts have loaded, and the account and date you picked stay when you look at New deposit and come back.

## 0.4.1
- Teach: the type can be checked and changed at any time, and Save works as soon as the amount is picked. Paid to and Account are optional and can be picked in any order; they no longer have to be filled one by one first.
- Teach › Type: the words that mean a type are small chips sized to their word, as in the design, instead of stretching across the sheet.
- Card and account pages show their own history in full: a card used now and then no longer looks empty, and "since statement" counts every payment since the statement day, however many payments other accounts have.
- Long histories stay fast: Activity loads three months at a time as you scroll, Today and the Sunday review read only the weeks they show, and account, budget and category pages draw rows only as they scroll into view. Searching and filtering still look through everything.
- Review is a list of cards you approve right there: each payment shows the whole SMS with its bank's name, category chips (as in New expense) with Unspent's guess picked, ✕ to ignore, and Edit · Save; a payee Unspent hasn't seen asks "what was it for?" and More opens the category list. The bottom button saves every card that has a category ("Save 2 ready", then "Save 3 payments").
- Every bank message looks the same everywhere (a transaction, Review, Fix it), with soft highlights and the marked words in a darker colour.
- Not understood is cards too: Unspent marks what it read in each message and asks "Right?" (or whether money went out or in); Yes, save reads messages like it from then on, with Undo, and Edit opens Fix it.
- Fix it (from a card's Edit): Unspent's reading part by part; fixing a part rings what it could be in the message.
- Icons follow the final design exactly (Solar Linear paths from the design kit): bank accounts are a bank building, amounts a banknote, and + ✕ ✓ − are the bare glyphs.
- Empty states stand out in light mode: the illustration's cards are white, with a fine outline and a soft shadow, instead of melting into the page; the back card is no longer cut off at one edge.
- Not understood, when empty, says "Nothing to check"; a new payee in To review asks "what was it for?".
- Review and New expense open the same category list, with this month's spending beside each category.
- With large text, a Review card puts the amount under the name, so the name is never cut short.
- A captured payment is named by who was paid: swiggy.food@icici is "Swiggy Food", no longer "Food". A word like "Petrol" names it only when the message has no readable payee.
- Not understood cards show the time today, like To review, instead of a long date.
- Date ranges follow your language: "Nov 1 – 13" in US English (it read "1 – Nov 13"), "1 – 13 Nov" elsewhere; a numeric date format keeps both dates whole.
- New store screenshots: Today with your balance, Review and Not understood as cards.

## 0.4.0
- A new logo: three arches, a burrow, the same and centred everywhere (app icon, notifications, About, widget, store).
- Rate in About opens Google Play's rating card (Google Play build).
- Search in the category sheet.
- Two cards, one bill: a credit card account can hold several cards (ICICI RuPay + Visa). Messages from any of them land on the one account, with one statement, one due and one Pay bill; each payment says which card paid it. Cards with their own bills on one credit line stay separate cards that share the limit.
- New credit card asks for the bank first: with a card from that bank already, choose Same bill or Its own bill. The Bank sheet has search, Your banks and All banks.
- Add account opens a sheet of kinds (Bank account, Credit card, Cash or wallet, Loan, Savings).
- Cards from before can be named (Edit account › Tap to name it).
- Backup and restore shows the folder's name instead of a number.
- Category rows say "Nothing this month".
- Scrolling a list in a sheet back to its top no longer drags the sheet closed.
- A payment you saved or ignored in To review no longer leaves its notification behind; Save all counts only what saved.
- Play Console fixes (as Weft): edge-to-edge without the deprecated status and navigation bar colour calls, R8 shrinks resources with the code, Android Gradle plugin 9.1. The APK is a little smaller (3.2 MB).
- New store screenshots.
- Savings, one kind with one choice, How money goes in: Once (a deposit; adding more starts a new deposit with its own rate and maturity), Every month (instalments in Coming up, Pay instalment, a ring of instalments paid) or Any time (add whatever, whenever; what it earns a year at its rate). All money in is a transfer, never spending.
- How it grows: Fixed rate, or Market value for funds, shares, gold or crypto. You type the value now and then (Update value); Unspent never looks it up. Net worth counts what it is worth, and Sunday review reminds you when a value is a month old, and updates several at once.
- A new deposit picks its own rate and how long it runs (1, 2, 3 or 5 years, or a day). Edit savings has Colour, Icon and Archive. New savings asks for the rate instead of guessing one.
- Accounts shows each loan's rate, when it ends and a ring of EMIs paid.
- Savings pages look like a bank account's: what you can do in one list with Count in net worth, then the deposits, instalments or money added, each like a transaction row. Edit savings looks like Edit account.
- Empty lists and searches with no results show a new picture of two loose cards, with the next step as a button.
- Review is one screen with two tabs, To review and Not understood. Payments are plain rows: tap to check the message in a sheet, swipe right to save, left to ignore.
- Teach asks for three taps only (amount, who was paid, account). Unspent fills in the type from the bank's words ("Expense · it says “debited”") and you can change it: Expense, Income, Refund, Transfer or Not a payment. Add or remove the words a bank uses; words for German, Spanish, French, Portuguese, Hindi and Japanese messages too.
- A captured refund lowers the spending of the payment it pays back; a transfer counts as neither spending nor income; "Not a payment" messages are skipped.
- A repeating salary in Coming up says Mark received, is saved as income and no longer lowers safe to spend or shows as the next bill.
- Insights has a legend for this period and the one before. Dynamic colour sits above the colour circles. Recent amounts in New expense look like favourites.
- Totals are right in more places: Insights leaves out money borrowed and payments dated in the future; a weekly bill lowers safe to spend for every week left; the widget and Sunday review show Today's safe-to-spend number with carry-over.
- Deleting a payment takes its refunds with it and puts its bill back in Coming up; Undo brings all of it back.
- Paying a card bill, an EMI or a savings instalment from a bank message, or with Pay EMI / Pay bill, marks that due date paid and records a transfer (an EMI's interest as an expense), never extra spending. A salary credit marks the repeating salary received.
- Two payments with different references are never merged, however alike.
- Lent shows on expenses and Borrowed on income only. Editing a split payment shows its parts instead of category chips.
- Archiving an account that holds money asks first, and its bills stop. Bills from an archived account can still be marked paid.
- Changing the main currency to one with other decimals (₹ to ¥) keeps every amount the same instead of multiplying it.
- Sample accounts are never picked by default and never take your new card. Account names in rows stay full when two would look the same.
- Undo after changing a budget brings the old one back. Notifications no longer replace each other.
- Payments in another currency count at your typed-in rate in spending, budgets, Insights and Today (net worth already did); ones saved before are converted once.
- Importing Unspent's own CSV brings refunds back as refunds, transfers as transfers between the two accounts, balance fixes as fixes, and lent or borrowed money still out of spending (the export has a new "excluded" column).
- Deleting a goal gives its money back to the accounts it came from; tap a row in a goal's Added list to take that money out.
- Back on a new day, every screen starts fresh with today's numbers. Captured payments match your own accounts, never a sample's.
- Plan › Budgets and an empty account list show what to add next. A card's amount due leaves out what you spent after the statement. A weekly subscription counts every week in "₹X a month".

## 0.3.2
- Payee names: a UPI id you renamed ("thirdwave@okicici" → "Third Wave Coffee") keeps that name on its next payments.
- Words in a message pick the category ("petrol", "medicines", "Swiggy"), and the expense is named by them; the merchant shows on the transaction.
- Message rules for the UAE and the UK, on only in their country, and community packs anyone can import.
- Today points to payments waiting in To review even before your first transaction.
- ✕ in Paid to clears it while you type.
- Large text: tabs and settings buttons wrap or stack instead of cutting words; choice tiles in a row stay the same height.
- Insights loads only the dates it shows: fast with 20,000 transactions.

## 0.3.1
- New icons: Unspent now uses Solar outline icons (by 480 Design) everywhere, one clean line style. Credited in About › Licences.
- Swipe the Undo bar sideways to dismiss it. The change stays.
- Swiping a row shows what it does from the first touch: green with a check for Mark paid and Add now, grey for Skip, red for Delete, with the icon and the word side by side.
- Typing an amount shows exactly what you typed: "12." keeps its dot and "12.50" its zero, in New expense and every amount sheet.
- A bill's amount, an account's balance, a credit limit, an EMI and a goal's target open the number keypad instead of the phone keyboard.
- Picking a category for a bill or a budget no longer says "No spending this month" for every category.
- Home-screen widgets update as soon as anything changes: bills, budgets, accounts and Hide amounts, not only new payments.
- Clearer words on cards: "Electricity overdue", "spent in the last 7 days", "38% of this month's spending", "Average a day", "You saved 84% of the ₹1.2L you earned", "₹ main currency", and plainer lines under Customise.

## 0.3.0
- New expense: after your favourites, up to four recent payments sit under the amount ("₹240 Third Wave Coffee"). One tap fills the form so you can check and save. Turn them off in Customise › Expense › Recent.
- The date sheet keeps Yesterday, Today and Tomorrow over the calendar, and now has a Time row. Pick a day ahead and it says when the payment will be added.
- Bills can repeat every week, month or year. Weekly bills pick their day from a row of day circles; yearly bills use the same calendar, with the next date shown.
- To review: each payment has Edit and Save. Edit opens it in New expense to change the name, amount or account.
- Messages it couldn't read are easier to find: a note on Today when nothing is waiting in To review, a row at the top of To review, and a link when you're all caught up. Auto-capture lists them even when it's off.
- Teach: the name part is "From / to", and the category is picked in To review, not while teaching.
- Category sheets that list both kinds show Expense, then Income, and every category sheet ends with New category.
- Cards on one credit line can share a limit: Available counts what every card on the line owes.
- Pay card bill: choose the statement amount or everything since the statement.
- Fixed deposits remind you a week before they mature, with the amount, the account it goes to and the date.
- Swipes on Coming up stay quiet until you've dragged far enough, then show what letting go will do.
- Buttons grow with large text instead of cutting their label.
- "Rate on Play Store" in About, now that Unspent is on Play.
- New icons: Unspent now uses Hugeicons, a lighter rounded line set, everywhere in the app.
- Small phones: pick-one pills ("Opens as") go two to a row when a word and its check don't fit, and centre their label. Settings rows wrap a long name to a second line, and titles shrink a step instead of being cut off.

## 0.2.1
- Auto-capture shows what it really does: More says "Paused · Needs access" when Android blocks it, the same as Today and Auto-capture.
- Text never runs into the next line at large font sizes, and wrapped note titles sit closer together.
- Tapping a chip, an amount or a link shows the press inside its shape, not a square around it.
- Filter chips under the search are easier to tap.
- Licences open inside the app with their full text, and list Unspent's own licence (GPL-3.0).
- Built-in message rules are listed like your own; tap one to see what it reads. Your rules can be renamed.
- To review: each payment has its own Save button instead of swiping.
- Teach: tap the word that says money in or out ("credited", "debited"), like the payee; picked parts show a check.
- Auto-capture: Bank SMS always says "Reads messages from banks".
- One way to change any number: a sheet with the value, quick choices and a keypad (budgets, refunds, split parts, fixing a balance, paying a card bill, month start, time). No more − / + buttons.
- Every list where you pick one shows a round check; tabs look the same on Plan and Customise.
- Not understood: each message has a Teach button. Teach can set the payment's category and whether to keep reading messages like it.
- Large text: the nav shows only the open tab's name, widgets and tiles stack, the add button turns into a round +.
- A wrong backup password shows right in the password sheet.
- Times are picked on a scroll wheel (hour, minute, AM/PM) everywhere, and you can choose when bill reminders and the Sunday review arrive (More › Notifications).
- New expense: favourites sit right under the amount as quick-add pills ("₹20 Chai", one tap saves), and the time has its own chip next to Note.
- Big font sizes no longer squash charts and cards: rings stay round, widgets put their chart under the words, Insights' legend and section titles are never cut, Customise tiles go two to a row, and Welcome's buttons stack.
- About shows who makes Unspent: mid apps, with a contact address (tap to write an email).

## 0.2.0
- Check for updates: the GitHub download now finds, downloads and installs new versions itself (Play and F-Droid update it for you).
- Auto-capture tells you when it's really off, and shows how to allow access when Android blocks it after installing from a file.
- Haptics on every phone: taps, toggles and swipes now vibrate on phones that missed them before.
- Same tab pills everywhere (Plan, Customise), with the label always centred.
- Fixes: decimal tiles no longer cut off, goal icons fit every screen, "All days" on the chart is fully visible, small days show as dots.
- A slightly bigger app icon.
- Clearer privacy wording: Unspent never sends your data anywhere.

## 0.1.1
- A calmer New expense: the keypad stays put, category chips, one "Account · Today" line, and Note, Receipt and Repeat or lend chips. Everything fits on one screen.
- Plan › Coming up: bills and future-dated payments in one list. Swipe right to mark paid or add now, left to skip.
- Payments dated ahead are added on their day with a quiet notification, and Safe to spend now counts what is still due this month.
- Today and Activity show what is coming up this week; Activity opens on the list with the chart folded.
- Simpler date picker: Yesterday, Today, Tomorrow and a calendar that fits every phone.
- Insights: Top payee shows the next two payees; the transaction screen has Edit up top and Delete at the bottom.
- German, Spanish, French, Portuguese (Brazil) and Japanese.
- Detects India from your time zone, so the rupee is picked first; the UPI pack only turns on in India.
- Even spacing and alignment across every screen.
- Money in from every big Indian bank: credit messages from ICICI, SBI, Axis, Kotak, IDFC, YES, Bank of Baroda, PNB and Canara, plus a catch-all for other banks.
- Messages not understood: a list like To review, where each one can be taught or ignored; Teach has Ignore too.

## 0.1.0
- First beta. Add expenses, income and transfers with a keypad; Paid to suggestions that set the usual category.
- Auto-capture from bank SMS and payment apps: one tap saves a payment; message rules for any bank and language.
- Bills, subscriptions and EMIs with reminders; budgets with alerts; goals; accounts, cards, loans and deposits.
- Insights: spending by category, patterns and a month heatmap.
- Customise Today, the New expense form, what happens when a payment is found, region and currency.
- Notes, tags, repeating payments, receipts, lend or borrow, and future-dated (upcoming) payments.
- Encrypted backups, CSV export and import, app lock with PIN or fingerprint, hide amounts.
- English and Hindi. No internet permission: nothing leaves your phone.
- Payment notification: pick one of two categories in one tap, or Edit to open it filled in.
- Reads account numbers with any number of digits; learns each payee's usual category.
- 60 category icons for where money really goes: rent, recharge, fuel, EMI, insurance, gold and more.
