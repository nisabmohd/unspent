package app.burrow.money.capture

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.burrow.money.UnspentApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Reads notifications from payment and bank apps only (the allow-list below) and hands their text
 * to the rules (docs/CAPTURE.md). With Bank emails on, a mail app's notification is looked at too: only
 * for who sent the mail, and its text only when that is a bank. Other apps' notifications are never
 * read past the package name.
 */
class PaymentNotificationListener : NotificationListenerService() {
    /** Notifications already handled (apps re-post the same one when it updates). */
    private val seen = ArrayDeque<String>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName in MAIL_APPS) return onMail(sbn)
        if (sbn.packageName !in PAYMENT_APPS) return
        val extras = sbn.notification.extras
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString() ?: return
        if (!isNew("${sbn.packageName}|$text")) return
        val container = (applicationContext as UnspentApp).container
        container.appScope.launch {
            if (container.settings.settings.first().notificationCapture) container.onMessage("NOTIFICATION", sbn.packageName, text, sbn.postTime)
        }
    }

    /** A bank email's notification. The switch is checked first, then the sender; only then is any text read. */
    private fun onMail(sbn: StatusBarNotification) {
        if (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return // "3 new messages"
        val container = (applicationContext as UnspentApp).container
        container.appScope.launch {
            val extras = sbn.notification.extras
            val from = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()?.take(MAIL_SENDER_MAX) ?: return@launch
            container.onMail(from, sbn.postTime) {
                mailText(extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(), extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString())
                    .takeIf { isNew("$from|$it") }.orEmpty()
            }
        }
    }

    /** False when this notification was handled before. */
    private fun isNew(key: String): Boolean = synchronized(seen) {
        if (key in seen) return false
        seen.addLast(key)
        if (seen.size > 50) seen.removeFirst()
        true
    }

    companion object {
        private const val MAIL_SENDER_MAX = 80

        /** Payment and bank apps whose notifications may hold a payment. Keep in step with the packs' senders. */
        val PAYMENT_APPS = setOf(
            "com.google.android.apps.nbu.paisa.user", // Google Pay
            "com.phonepe.app",
            "net.one97.paytm",
            "in.org.npci.upiapp", // BHIM
            "com.dreamplug.androidapp", // CRED
            "com.snapwork.hdfc",
            "com.csam.icici.bank.imobile",
            "com.sbi.lotusintouch",
            "com.msf.kbank.mobile",
            "com.axis.mobile",
            // UAE (ae pack)
            "com.emiratesnbd.android",
            "com.adcb.bank",
            "com.fab.personalbanking",
            "com.mashreq.neo",
            // UK (gb pack)
            "co.uk.getmondo", // Monzo
            "com.starlingbank.android",
            "com.revolut.revolut",
            "com.barclays.android.barclaysmobilebanking",
            "uk.co.hsbc.hsbcukmobilebanking",
            "com.grppl.android.shell.CMBlloydsTSB73", // Lloyds
            "co.uk.Nationwide.Mobile",
            "com.rbs.mobile.android.natwest",
            "uk.co.santander.santanderUK",
            "com.chase.uk",
        )
    }
}
