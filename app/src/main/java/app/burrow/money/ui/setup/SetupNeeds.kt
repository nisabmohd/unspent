package app.burrow.money.ui.setup

import app.burrow.money.capture.CaptureStatus

/** The optional extras, in the order the setup card names them. */
enum class SetupItem { SMS, APPS, EMAILS, BACKUP }

/** One extra on this phone: on, off, or turned on while Android doesn't allow it. */
enum class SetupState { ON, OFF, REFUSED }

/** Every extra this build has, with its state (a build without SMS never offers it, nor emails on a phone with no mail app). Pure: unit-tested. */
fun setupStates(c: CaptureStatus, backupOn: Boolean): Map<SetupItem, SetupState> = buildMap {
    fun of(on: Boolean, wanted: Boolean) = if (on) SetupState.ON else if (wanted) SetupState.REFUSED else SetupState.OFF
    if (c.smsInBuild) put(SetupItem.SMS, of(c.smsOn, c.smsWanted))
    put(SetupItem.APPS, of(c.appsOn, c.appsWanted))
    if (c.mailApp) put(SetupItem.EMAILS, of(c.mailOn, c.mailWanted))
    put(SetupItem.BACKUP, if (backupOn) SetupState.ON else SetupState.OFF)
}

/** A schedule or a Drive account: backups are being made. */
val app.burrow.money.data.Settings.backupOn: Boolean get() = backupSchedule != "OFF" || driveAccount != null

/**
 * Today's "Small payments may skip SMS": in India, once the banks' limit is in force, while SMS is read and emails
 * aren't, and it wasn't closed.
 */
fun showsMailNote(s: app.burrow.money.data.Settings, today: java.time.LocalDate): Boolean =
    "in" in s.enabledPacks && s.smsCapture && !s.mailCapture && !s.mailNoteOff && !today.isBefore(app.burrow.money.capture.INDIA_SMS_LIMIT_FROM)
