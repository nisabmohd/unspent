# Unspent — project rules

Unspent is an open-source Android expense tracker. It records payments by itself from bank messages,
reminds you of bills and shows what is left. **It never sends your data anywhere.**
Package `app.burrow.money` · by **mid apps** (developer mark in `design/logo/mid-apps/`) · GNU GPL v3 · Play title "Unspent: Expense Tracker".
**Logo** ("Two notes, window through", `unspent-logo.zip`, 2026-12-25; it replaced the acorn, which replaced the three arches):
two solid banknotes, the back one tilted 10°, a round window through both; white front, rose `#F2A9BA` back, on burgundy
`#A3294A`; in one colour the back note is at 45%. The mark is 299 of 512 wide on a tile (as Asusual's), 452 of 512 alone. **One geometry,
`tools/unspent_mark.py`, writes every copy, each centred exactly on its canvas (as Weft's):** launcher foreground and
monochrome (the tile rule on the 72 dp that show of the 108 dp canvas, as Unpeep and Asusual), `ic_notification` (the small rule, 21.2 of 24 wide; also tinted in `UnspentLogo`, the widget and the
quick-settings tile), the store icon (`release/`, fastlane, `design/logo/`), the wordmark and SVGs. Store shots and the feature
graphic (`tools/store_shots.py`, `tools/feature_graphic.py`, run by `tools/capture.py`) are laid out as Asusual's: a plain
headline that says what the feature does, key phrase in pale rose, the screen running off the bottom on burgundy (user, 10 Dec).
Never hand-edit those files; change the script and run it.

Read before working: `docs/DESIGN.md` (rules), `docs/TOKENS.md`, `docs/COMPONENTS.md`,
`docs/SCREENS.md` (with `design/screens/*.png`, light; `design/screens/dark/` keeps a few key screens in dark, not a copy of every one (user, 12 Nov); 280–373 are the 25 Dec kit; no copies of a screen in another colour, language or text size, those are in the design artifact (user, 25 Dec)), `docs/NEXT.md`, `docs/MOTION.md`, `docs/PERFORMANCE.md`,
`docs/CAPTURE.md`, `docs/DATA.md`, `docs/COPY.md`, `docs/ICONS.md`. Today's work: `TODO.md`.
The PNGs are the source of truth for layout, sizes and colours. `design/prototype/unspent-prototype.html`
(not in git) is the clickable version.

## What the app is (USP, in order)
1. **It records itself.** A payment message asks for a category; one tap saves it; a payment matching a
   due bill marks it Paid. Message rules make it work for any bank, region and language.
2. **Private by design.** Your data never leaves the phone for us or anyone else. No account, no sync,
   no AI, no analytics. Optional Drive backup goes encrypted to the user's own Drive. Say "never sends your data anywhere", not "no internet" (user, 2026-10-24).
3. **One right way to do each thing.** Few settings, calm design, small and fast.

Not in the app: inbox access or email sign-in (bank emails are read only from the mail app's notification, user, 2026-12-25), OCR, voice, AI, cloud sync, shared household, live exchange rates,
investments with live prices, tax module, document vault, multiple ledgers.

## Hard rules
- **No INTERNET permission** in `foss`. `github` has it for the GitHub Releases update check (user, 2026-10-24)
  and Google Drive backup; `play` only for Google Drive backup (user, 2026-11-08, as Weft). Nothing else goes
  online. Drive code lives in `src/drive` (stand-in `src/noDrive` for foss), Play review in `src/play`
  (stand-in `src/noPlay`); foss never contains Google code. Libraries approved 2026-11-08: `play-review`
  (play), `play-services-auth` (play, github).
  No other library that needs the network. Check the merged manifests after any dependency.
- **Ask before adding any dependency.** No DI framework (one `AppContainer`), no chart library (Canvas),
  no image library, no networking, no analytics, no WorkManager, no `material-icons-extended`.
- **Money is `Long` minor units.** Never Float/Double. Interest maths in BigDecimal, round once, HALF_EVEN.
- All user-facing text in `strings.xml` (plurals for counts). No raw colour outside `Color.kt`, no raw
  text size/weight outside `Type.kt`, no raw spacing/size/shape outside `Dimens.kt`, no `tween` outside `Motion.kt`.
- **One look per element (user, 12 Nov):** when two screens show the same thing (a bank message, a category sheet, a
  card, a chip), they call one shared component with **no per-screen look options**; data it always shows (e.g. this
  month's spending in the category sheet) comes from the app (a CompositionLocal), not from each caller. Found two
  that look alike but differ? Merge them into one component first. `ProjectRulesTest` guards the known ones.
- Screens use only the components in `docs/COMPONENTS.md`. Missing one? Add it there first. Never invent a new
  element or one-off style; copy the nearest existing screen. UI without a PNG goes on TODO.md as
  "Design review: …" for the user to check (user, 2026-11-08).
- Pickers, filters and choices are bottom sheets (`UnspentSheet`). Dialogs only confirm delete, replace data and archiving an account that still holds money (user, 2026-11-12); a wrong password shows in its sheet (144).
- Icons: Solar Linear (outline) vector drawables only, one style everywhere; the one exception is the selected bottom-nav tab, Bold Duotone as in Asusual (user, 2026-12-25) (480 Design, CC BY 4.0, credited in About › Licences; `ic_<name>_<regular|fill|duotone>`, user, 2026-10-31), see `docs/ICONS.md`.
- Release: R8 full, minify + shrink resources, baseline profile committed. APK < 5 MB.
- Build and run after every change; one commit per working step. Never `./gradlew clean` bare: use `:app:clean`.
- Release files go in `build/dist/v<version>/`.

## Design rules (short form of docs/DESIGN.md)
- Rose 345 seed, Lexend, two weights (400/500), six text styles, 4 dp grid, 16 dp screen margin.
- **One shape rule:** 24 dp surfaces; circles/pills for everything small or tappable (round checkboxes too).
- **One hero** (Today). Everything else opens with the **centred header**.
- **One signal per number.** **No buttons inside cards.** **Notes go first**, one `Note` component on primaryContainer (red only for over budget; kit 25 Dec, 280–294).
- **Empty states:** an empty list or no results = `EmptyState` with the `Ghost` picture (the account's own icon when there is one) + one tonal next-step button; deleted / import-failed status screens keep the `Cookie`. Every list has one, detail pages too (no "₹0" over nothing).
- **Choices in a sheet are chips** (`ChoiceChips`, Filter › Type too); `ButtonGroup` wraps to chips, never stacks full-width pills. `ProjectRulesTest` checks both (user, 2026-11-09).
- **Savings pages = the bank page (56):** header, one list (actions, one info row, Count in net worth), one history list (`docs/SAVINGS-SIMPLE.md`).
- **Filters** = funnel + calendar header buttons → one chip Filter sheet (fits a screen) + Dates sheet.
- Every number is the **value sheet** (day, amount, time, rate; no − / + steppers). Settings screens are plain lists.
- Charts: pill bars + dashed average, rings with a gap, circle heatmap. Insights keeps everything on one page.
- Half widgets 184 dp fixed; a lone widget goes wide (text left, 104 dp ring right).
- **Pick one** = the round check (24 dp ring → primary ✓) on the right, in every list, sheet and screen; rows never tint.
- **Tabs** = `PillTabs` (Plan equal widths, Customise scrolling); settings choices stay a button group with a check.
- **Swipe** only on Coming up rows and Activity rows if set in Customise. Review is one screen with tabs To review · Not understood,
  each a list of **CheckCards** (user, 12 Nov: "follow the design PNG"): the SMS, chips, Ignore · Edit · Save in the card; the one
  exception to "no buttons inside cards" beside `Note` (kit 25 Dec) (DESIGN rule 4, ProjectRulesTest).
- **Wide (≥ 840 dp):** nav rail, widgets three across. **Large text:** nav shows only the selected label, widgets and tiles one per row, rows wrap, the FAB goes icon-only.
- Amounts never coloured except "₹X over" in red. Red only for overdue / over budget / errors.
- Motion: shared axis X for push/pop, fade through for tabs, predictive back, count-up once. See MOTION.md.

## Stack
minSdk 26, targetSdk 36, Kotlin 2.x, KSP, version catalog. Compose + Material 3. Room (Flow DAOs),
DataStore Preferences, Navigation Compose (type-safe routes), ViewModel + StateFlow, kotlinx-serialization
(rules files, backup JSON). Capture: `RECEIVE_SMS`/`READ_SMS` (every flavour; Play needs the SMS permissions declaration)
+ `NotificationListenerService`. Reminders: AlarmManager + boot receiver. Backup: encrypted file via SAF.
Flavors: `play`, `foss` (F-Droid, no Google code), `github` (APK). Fonts: Lexend, Outfit, Atkinson, Space Grotesk:
variable TTFs drawn a step heavier to match the PNGs (Lexend 440/540; see `docs/TOKENS.md`).
Home-screen widgets are plain RemoteViews (no Glance), colours in `res/values*/widget.xml`, picker previews from
`tools/widget_previews.py`. Add expense shows the first 2 favourites (one tap saves, 4 s undo on the pill); Next bill
shows bills due this week with a ✓ Mark paid ring (89, 15 Nov). Every widget lays itself out for the size the launcher
gives (`home/WidgetLayout.kt`, as Weft; nothing cut), within min/max resize limits; check all sizes with the debug
`WidgetGallery` (`adb shell am start -n app.burrow.money/.WidgetGallery`).

## Behaviour rules
- New expense (17, 111, 112): title "New expense ▾" opens the type sheet; amount with a blinking caret; **keypad always
  docked** (hidden only while Paid to has the keyboard); Paid to (payee matches set the category); favourites chips on an
  empty form (one tap saves); category chips (4 most used + More); one line "HDFC Savings · Today"; extras Note · Receipt ·
  Repeat or lend (one sheet: expense Once, Repeat, Subscription, Lent; income Once, Repeat, Borrowed; user 2026-11-12).
  Editing a split payment shows one "Split in N parts" row instead of category chips. Everything fits without scrolling.
  What shows follows More › Customise › New expense form. Future date = upcoming. Repeat or Subscription creates a bill.
  Attachments stay on the phone.
- **Customise** is one screen with tabs Today · Expense · Transactions · Region · Currency, built only from choice tiles,
  toggle tiles, ordered rows (show/hide + drag ⠿, never arrows) and switch rows. Every new customisation goes there.
- Long-press any transaction row: one actions sheet (06). Favourites save with one tap on an empty New expense.
- Every account has "Count in net worth"; credit cards and loans are off by default.
- Transfers never count as spending/income (card bill, ATM, EMI principal, savings, Add money).
- Bills: one row per occurrence; swipe right Paid, left Skip; a past one stays "Not paid yet" until marked.
- Budgets monthly from the user's month-start day; 80% and 100% notifications once each per month;
  "₹X a day" = left ÷ days left including today.
- Auto-capture: user rules first, then packs; drop OTP/offers/failed; dedupe 10 min; bill match ±10% / 3 days;
  message text deleted after 30 days.
- **Bank emails** (off by default): only from known mail apps' notifications, only known bank senders; any other mail: sender checked, nothing kept.
- **Account not in the app** named by a message: one `Note` (Today, To review) offers Add; dismissed = never asked again.
- **Optional setup** (Bank SMS, Payment apps, Bank emails, Backup): one `Note` on Today until Set up is done or Not now. No row in More (user, 25 Dec): Auto-capture and Backup are already there.
- Today asks one thing at a time: review, setup, new account, email note, missed messages.
- Undo snackbar after every change (~4 s); FAB moves up with it.
- First run: Welcome → currency → monthly budget (skippable) → accounts (skippable: then one Cash account) → Today, empty. No sample data, ever (user, 2026-12-25); debug builds
  can add a made-up month for shots and smoke (`docs/DATA.md`).
- Nothing is drawn under a header until its data has loaded (no "₹0" flash).
- Filters stay while the app is open, reset on restart.
- Safe to spend today = (left this month − unpaid expenses still due this month + spent today) ÷ days left including
  today − spent today, never below 0. "Coming up lowers safe to spend" (Customise › Transactions, on by default);
  transfers like card bills and EMIs don't count. Today's hero, the home-screen widget and the Sunday review show this same number.
- Plan's first tab is **Coming up**: unpaid bills and future-dated payments in one list (Overdue · This week · This month ·
  Later). Swipe right Paid / Add now, left Skip / Delete. A future-dated payment is added on its day with a quiet notification.
- **I bought it** on a goal saved in full: its money goes back to the accounts it came from and is spent there as one expense per account, up to the target; the goal leaves the list; Undo puts all back (`BuyGoalTest`).
- Refunds lower their category's spending, never count as income. Split payments stay one row in
  Activity; each part counts in its own category and budget.
- Notifications: app name + time, title, one line, no buttons (except the capture notification).
  Small icon is always the Unspent mark, `R.drawable.ic_notification` (user, 2026-10-20), never an icon-set glyph.

## Working with Claude
- Start each session with `TODO.md`: pick the next unticked day, build it screen by screen against its PNGs.
- Skills in `.claude/skills/`: `build-screen`, `add-feature`, `capture-rules`, `verify-app`, `release`.
- After each screen: run, compare with the PNG (light), check dark mode in the app (a dark PNG only where one exists), fix, commit, tick the box.
