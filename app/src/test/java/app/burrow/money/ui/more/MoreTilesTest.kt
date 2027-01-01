package app.burrow.money.ui.more

import app.burrow.money.capture.CaptureStatus
import app.burrow.money.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** More's Auto-capture and Backup tiles, every case of the kit (330–334). */
class MoreTilesTest {
    private val today = LocalDate.of(2026, 10, 20)
    private fun at(d: LocalDate) = d.atTime(14, 10).toInstant(ZoneOffset.UTC).toEpochMilli()
    private fun tile(s: Settings, gone: Boolean = false) = backupTile(s, gone, today, ZoneOffset.UTC)
    private fun cap(sms: Boolean, apps: Boolean, smsOk: Boolean = true, appsOk: Boolean = true, mail: Boolean = false, n: Int = 5) = captureTile(CaptureStatus(sms, apps, smsOk, appsOk, true, mail), n)

    @Test fun capture() {
        assertEquals(CaptureTile.OFF, cap(false, false))
        assertEquals(CaptureTile.BLOCKED, cap(true, false, smsOk = false))
        assertEquals(CaptureTile.NEEDS_APPS, cap(true, true, appsOk = false))
        assertEquals(CaptureTile.NEEDS_EMAILS, cap(true, false, appsOk = false, mail = true))
        assertEquals(CaptureTile.NEEDS_SMS, cap(true, true, smsOk = false))
        assertEquals(CaptureTile.EMAILS_ONLY, cap(false, false, mail = true))
        assertEquals(CaptureTile.NOTHING_YET, cap(true, true, n = 0))
        assertEquals(CaptureTile.SHARE, cap(true, true))
    }

    @Test fun backup() {
        assertEquals(BackupTile.Never, tile(Settings()))
        assertEquals(BackupTile.Waiting, tile(Settings(backupSchedule = "WEEKLY")))
        assertEquals(BackupTile.Recent(at(today), false), tile(Settings(lastBackupAt = at(today))))
        assertEquals(BackupTile.Old(at(today.minusDays(38)), 38), tile(Settings(lastBackupAt = at(today.minusDays(38)))))
        assertTrue(tile(Settings(lastBackupAt = at(today.minusDays(8)))) is BackupTile.Recent)
        assertEquals(BackupTile.Failed, tile(Settings(backupFolder = "f", lastBackupAt = at(today), backupFailed = true)))
        assertEquals(BackupTile.FolderGone, tile(Settings(backupFolder = "f", lastBackupAt = at(today)), gone = true))
        assertEquals(BackupTile.Recent(at(today), true), tile(Settings(driveAccount = "a", lastDriveBackupAt = at(today), lastBackupAt = at(today.minusDays(3)))))
        // Disconnected from Drive: its old backup and error no longer count.
        assertEquals(BackupTile.Never, tile(Settings(lastDriveBackupAt = at(today), driveBackupError = "FAILED")))
    }
}
