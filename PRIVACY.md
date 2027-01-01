# Privacy policy — Unspent: Expense Tracker

_Last updated: 25 December 2026_

Unspent is built so your money stays yours.

**What Unspent collects: nothing.** Unspent never sends your data anywhere: not to us, not to anyone.
There is no account, no analytics, no ads, no crash reporting. The F-Droid build has no internet
permission at all and no Google code. The Google Play build includes Google's own code for Drive backup and Play's rating
card, and uses the internet for Drive backup only if you turn it on. The GitHub build does the same for Drive backup, and
checks GitHub for updates (below).

**Update check (GitHub build only).** The APK from GitHub Releases asks GitHub once a day, and when you
tap Check for updates, whether a newer version exists, and downloads it if you tap Update. The request
carries nothing about you or your money; GitHub sees it like any visit to a web page.

**What stays on your phone**
- The transactions, accounts, bills, budgets, goals, people, tags and rates you enter or the app records.
- Bank and payment messages, and bank emails if you turn them on, that it reads to record payments (with your permission). The message text is
  deleted after 30 days; only the amount, payee and account it read are kept with the transaction.
  One-time passwords and offers are skipped and never stored.
- The last digits of an account you chose not to add, so it never asks about it again.
- Receipts and bills you attach, kept in the app's private storage.

**SMS and notifications.** If you turn on auto-capture, Unspent reads incoming SMS from banks (where the
build allows it) and notifications from payment apps, only to find payments. Everything is processed on
the phone. You can turn this off at any time in More › Auto-capture or in Android settings.

**Bank emails (optional, off until you turn it on).** Emails are captured only from notifications. Unspent
reads the notification your mail app shows for a bank email. It never opens your inbox, and never asks for
your email password or Google account. No notification means no capture. For any other email it checks only
who sent it, and keeps nothing.

**Backups.** Backups are encrypted with a password you choose (AES-256-GCM) and saved to a folder you pick.
If that folder is synced by another app (for example a cloud drive), that app's policy applies to the
encrypted file. Unspent cannot read a backup without your password, and neither can we.

**Google Drive backup (Google Play and GitHub builds, optional).** If you connect Google Drive, Unspent
saves the same encrypted backup file to a hidden folder in your own Google Drive that only Unspent can
see, by hand or on your backup schedule, and keeps the last 10. The file is encrypted with your backup
password before it leaves the phone, so Google cannot read it, and neither can we. Unspent asks Google
only for access to that hidden folder and your email address (to show which account is connected).
Disconnect stops it; Delete backups from Drive removes them.

**Rating (Google Play build).** About › Rate, and once in a while after you clear To review, show
Google Play's own rating card. Unspent sends nothing; Google Play handles it.

**Deleting your data.** More › Delete all data removes everything from the phone. Uninstalling the app
removes it too. Backups in your folder stay until you delete them.

**Children.** Unspent is not directed at children and collects no data from anyone.

**Contact.** Questions: open an issue at https://github.com/nisabmohd/unspent/issues
