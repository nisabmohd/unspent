package app.burrow.money.ui.setup

import app.burrow.money.capture.CaptureStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SetupNeedsTest {
    @Test fun saysWhatIsOnOffOrRefused() = assertEquals(
        mapOf(SetupItem.SMS to SetupState.REFUSED, SetupItem.APPS to SetupState.ON, SetupItem.EMAILS to SetupState.OFF, SetupItem.BACKUP to SetupState.ON),
        setupStates(CaptureStatus(smsWanted = true, appsWanted = true, smsAllowed = false, appsAllowed = true), backupOn = true),
    )

    @Test fun aBuildWithoutSmsNeverOffersIt() =
        assertFalse(SetupItem.SMS in setupStates(CaptureStatus(false, false, false, false, smsInBuild = false), false))
}
