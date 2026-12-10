# TODO

Only what is left. Finished work lives in git history and `CHANGELOG.md`; tick a box, then delete it.
Screen numbers point to `design/screens/`.


## Needs you
- [ ] Play Protect / sideload blocking: register in Android developer verification; send the github/foss APKs to the
      Play Protect appeals form; README install steps point to Play, F-Droid or Obtainium
- [ ] Google Cloud: OAuth clients of type Android for `app.burrow.money` with the SHA-1 of the Play app-signing key,
      the release key and the debug key; turn on the Google Drive API
- [ ] Before 0.5.0 ships (Drive is on in play and github): the Google Cloud setup above, then Play Console Data safety
      (`release/data-safety.md`), then the Drive check on your phone below


- [ ] India pack: an SBI Card rule ("Txn of Rs 899.00 on SBI Card ending 3321 at …", sender JD-SBICRD); until then Check a
      message names it "SBICRD", not "SBI Card" (design 240). Use the capture-rules skill with real messages

## Rename to Unspent: what only you can do (0.5.0)
The package id stays `app.burrow.money` (Play, F-Droid and installs carry on), and so do `burrow.db`, the Keystore
alias and the backup marker; old `burrow-….burrow` backups still list and restore. Everything people see says Unspent.
- [ ] GitHub: rename the repo `nisabmohd/burrow` → `unspent` (Settings › General), then here
      `git remote set-url origin https://github.com/nisabmohd/unspent.git`. Never make a new repo called `burrow`:
      GitHub's redirect is how 0.4.2 GitHub builds find the 0.5.0 update.
- [ ] GitHub › Settings › Secrets › Actions: add `UNSPENT_KEYSTORE_BASE64`, `UNSPENT_KEYSTORE_PASSWORD`,
      `UNSPENT_KEY_ALIAS`, `UNSPENT_KEY_PASSWORD` with the same values as the `BURROW_*` ones, then delete those.
- [ ] Your laptop: rename the env vars `BURROW_KEYSTORE_PATH`, `BURROW_KEYSTORE_PASSWORD`, `BURROW_KEY_ALIAS`,
      `BURROW_KEY_PASSWORD` to `UNSPENT_*` (shell profile); the keystore file and its alias stay as they are.
- [ ] Play Console › Main store listing: app name "Unspent: Expense Tracker", short and full description
      (`fastlane/metadata/android/en-US/`), icon `release/icon-512.png`, feature graphic and the 8 screenshots
      from `release/`. A name change goes through review.
- [ ] Google Cloud › OAuth consent screen: app name Unspent and the new logo (people see it when connecting Drive).
- [ ] F-Droid (fdroiddata, `metadata/app.burrow.money.yml`): Name/AutoName Unspent, SourceCode, IssueTracker and
      Changelog URLs on github.com/nisabmohd/unspent.
- [ ] Anywhere else the app is listed or linked: the mid apps page, socials, Obtainium links you've shared.
- [ ] Optional: rename this folder `~/Downloads/burrow` → `unspent`. Claude's saved memory for this project is
      keyed to the folder path, so tell Claude when you do and it'll move it.
- [ ] Claude Design: the PNGs in `design/screens/` still say "Burrow" (About, Welcome, notification previews, lock
      screen…): ask for them with "Unspent" and the Mound and door logo.

## On your phone (USB debugging; user will connect it)
- [ ] Pending Google Cloud / Play Console setup — Drive with a Google account: connect, back up, clear data, restore, compare counts; 11 backups keep 10; switch
      account; disconnect; delete backups; `adb shell cmd jobscheduler run -f app.burrow.money 3101` while charging
- [ ] 0.4.1 long history on a real phone with a year or more of payments: Activity scrolls back past 3 months with no
      gap or jump; a card used rarely shows its payments and the right "since statement"; Filter sheet count = rows shown


- [ ] 0.4.2 widgets (89) on your launcher: Add expense with 2 favourites (tap saves, pill says "Saved · tap to undo",
      a second tap within 4 s undoes); Next bill ✓ marks it paid with the toast; "Nothing due" opens Coming up; light + dark
- [ ] New expense on your Samsung: type a Paid to name; the keyboard stays up mid-word (it closed and jumped to the
      amount); back closes it and only the amount's caret blinks (Paid to's went on blinking too)


## Design review (for Claude Design)
UI built without a PNG, or changed from its PNG. Each needs a new or updated screen in `design/screens/`.
Nothing waiting: the 10 Dec review (Fix balance, About, row subtexts, row wrapping, backup password) is in
`design/screens/` and built.

## Notes
- Smoke takes ~1.5 h on the API 35 emulator with animations off; run a part with `python3 tools/smoke.py <names>`.
  Instrumented tests need API 35 (36.1 can't run Espresso). Use `ANDROID_SERIAL=emulator-5558`.
- Every change: playDebug and fossDebug build, unit tests pass, screen matches its PNG, shared components only, no
  INTERNET in play/foss manifests beyond Drive, committed with a clear message.
