# TODO

Only what is left. Finished work lives in git history and `CHANGELOG.md`; tick a box, then delete it.
Screen numbers point to `design/screens/`.

## Around 0.5.0 (in this order)
Drive backup is on in play and github, and the app is now Unspent. The package id stays `app.burrow.money`
(Play, F-Droid and installs carry on), and so do `burrow.db`, the Keystore alias and the backup marker; old
`burrow-….burrow` backups still list and restore.
- [ ] GitHub: rename the repo `nisabmohd/burrow` → `unspent` (Settings › General): the README's download links open only
      after that (the app itself uses the old address, which GitHub redirects). Then `REPO_URL` in `app/build.gradle.kts`, and here
      `git remote set-url origin https://github.com/nisabmohd/unspent.git`. Never make a new repo called `burrow`:
      GitHub's redirect is how 0.4.2 GitHub builds find the 0.5.0 update.
- [ ] GitHub › Settings › Secrets › Actions: add `UNSPENT_KEYSTORE_BASE64`, `UNSPENT_KEYSTORE_PASSWORD`,
      `UNSPENT_KEY_ALIAS`, `UNSPENT_KEY_PASSWORD` with the values of the `BURROW_*` ones, then delete those.
      On your laptop rename the `BURROW_KEYSTORE_PATH`/`_PASSWORD`, `BURROW_KEY_ALIAS`/`_PASSWORD` env vars to
      `UNSPENT_*`; the keystore file and its alias stay as they are. (Until then the release build takes the `BURROW_*` ones.)
- [ ] Google Cloud: Android OAuth clients for `app.burrow.money` with the SHA-1 of the Play app-signing key, the
      release key and the debug key; turn on the Google Drive API; OAuth consent screen named Unspent with the
      two-notes logo (people see it when connecting Drive)
- [ ] On your phone, Drive with a Google account: connect, back up, clear data, restore, compare counts; 11 backups
      keep 10; switch account; disconnect; delete backups;
      `adb shell cmd jobscheduler run -f app.burrow.money 3101` while charging
- [ ] Play Console: Data safety (`release/data-safety.md`); Main store listing with the name
      "Unspent: Expense Tracker", short and full description (`fastlane/metadata/android/en-US/`), icon
      `release/icon-512.png`, feature graphic and the 8 screenshots from `release/` (a name change goes through review)
- [ ] F-Droid (fdroiddata, `metadata/app.burrow.money.yml`): Name/AutoName Unspent; SourceCode, IssueTracker and
      Changelog URLs on github.com/nisabmohd/unspent
- [ ] Everywhere else the app is listed or linked: the mid apps page, socials, Obtainium links you've shared

## Needs you, any time
- [ ] Play Protect / sideload blocking: register in Android developer verification; send the github/foss APKs to the
      Play Protect appeals form; README install steps point to Play, F-Droid or Obtainium
- [ ] India pack: an SBI Card rule ("Txn of Rs 899.00 on SBI Card ending 3321 at …", sender JD-SBICRD); until then
      Check a message names it "SBICRD", not "SBI Card" (design 240). Use the capture-rules skill with real messages

## On your phone (USB debugging)
- [ ] New expense on your Samsung: type a Paid to name; the keyboard stays up mid-word (it used to close and jump to
      the amount); back closes it and only the amount's caret blinks
- [ ] Widgets (89) on your launcher: Add expense with 2 favourites (tap saves, pill says "Saved · tap to undo", a
      second tap within 4 s undoes); Next bill ✓ marks it paid with the toast; "Nothing due" opens Coming up; light + dark
- [ ] **Bank emails with real mails**: on a phone, check what Gmail's notification holds for HDFC, ICICI, SBI and Axis; the
      mail rules are written from public formats only. Android 15 may also hide notifications it takes for one-time codes
- [ ] Long history with a year or more of payments: Activity scrolls back past 3 months with no gap or jump; a card
      used rarely shows its payments and the right "since statement"; Filter sheet count = rows shown

## Design review
UI built without a PNG, or changed from its PNG. Each needs a new or updated screen in `design/screens/`.
- [ ] Backup and restore (play, github): with Drive on, the note under the list now reads "Backups are encrypted with
      your password, then saved in a folder you pick or, if you connect it, your own Google Drive. Nothing else
      leaves the phone." (it said "never uploads anything", under Connect Google Drive)

- [ ] Goals: "I bought it" (292) moves the goal to Done, but no screen shows where Done is. Built: the goal leaves the list,
      with Undo; its purchase stays in Activity. Draw a Done list on Plan › Goals, or drop the word
- [ ] Goal reached (292): not drawn: a goal finished late ("Late by"), one with no date (three facts, no Ahead by), one with
      money from two accounts. Delete goal stays at the bottom, as on a goal in progress
- [ ] Phone high contrast (314): built with the outline on Today's widgets too (the PNG outlines only the hero, notes and rows)
- [ ] Welcome and Auto-capture intro on a short phone (under ~780 dp): not drawn. Built: tighter gaps, no fact pills, then a
      smaller picture
- [ ] About and Welcome in dark: the logo tile is the pale dark-mode tone with a dark mark; only light is drawn
- [ ] Logo is now Level (30 Dec): the screen PNGs with a logo (design/INDEX.md) still show the two notes

## Notes
- Smoke takes ~1.5 h on the API 35 emulator with animations off; run a part with `python3 tools/smoke.py <names>`.
  Instrumented tests need API 35 (36.1 can't run Espresso). Split it over emulators as the verify-app skill says.
- Every change: playDebug and fossDebug build, unit tests pass, screen matches its PNG, shared components only, no
  INTERNET in play/foss manifests beyond Drive, committed with a clear message.
