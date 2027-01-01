package app.burrow.money.ui.more

import app.burrow.money.capture.CaptureStatus
import app.burrow.money.data.Settings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/*
 * What More's Auto-capture and Backup tiles say (330–334). Pure: unit-tested; MoreScreen turns the answers into words.
 */

enum class CaptureTile { OFF, BLOCKED, NEEDS_APPS, NEEDS_EMAILS, NEEDS_SMS, EMAILS_ONLY, NOTHING_YET, SHARE }

fun captureTile(c: CaptureStatus, recorded: Int): CaptureTile = when {
    !c.wanted -> CaptureTile.OFF
    !c.anyOn -> CaptureTile.BLOCKED
    c.lacksAccess == CaptureStatus.Source.APPS -> CaptureTile.NEEDS_APPS
    c.lacksAccess == CaptureStatus.Source.EMAILS -> CaptureTile.NEEDS_EMAILS
    c.lacksAccess == CaptureStatus.Source.SMS -> CaptureTile.NEEDS_SMS
    c.mailOn && !c.smsOn && !c.appsOn -> CaptureTile.EMAILS_ONLY
    recorded == 0 -> CaptureTile.NOTHING_YET
    else -> CaptureTile.SHARE
}

sealed interface BackupTile {
    /** Nothing backs up and nothing ever did. */
    data object Never : BackupTile
    data object FolderGone : BackupTile
    data object Failed : BackupTile
    /** On, and the first one hasn't run yet. */
    data object Waiting : BackupTile
    /** The newest backup is [days] days old: more than a week. */
    data class Old(val at: Long, val days: Int) : BackupTile
    data class Recent(val at: Long, val drive: Boolean) : BackupTile
}

/** A weekly backup may be a day late. */
private const val OLD_DAYS = 8

fun backupTile(s: Settings, folderMissing: Boolean, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): BackupTile {
    val drive = s.lastDriveBackupAt?.takeIf { s.driveAccount != null }
    val last = maxOf(s.lastBackupAt ?: 0, drive ?: 0).takeIf { it > 0 }
    return when {
        s.backupFolder != null && folderMissing -> BackupTile.FolderGone
        s.backupFailed || (s.driveAccount != null && s.driveBackupError != null) -> BackupTile.Failed
        last == null -> if (s.backupSchedule != "OFF" || s.driveAccount != null) BackupTile.Waiting else BackupTile.Never
        else -> {
            val days = ChronoUnit.DAYS.between(Instant.ofEpochMilli(last).atZone(zone).toLocalDate(), today).toInt()
            if (days > OLD_DAYS) BackupTile.Old(last, days) else BackupTile.Recent(last, drive == last)
        }
    }
}
