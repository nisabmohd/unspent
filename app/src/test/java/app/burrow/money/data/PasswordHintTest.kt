package app.burrow.money.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PasswordHintTest {
    @Test fun longPasswordShowsItsLastFour() = assertEquals("••••d123", passwordHint("secretd123"))

    @Test fun eightCharactersShowTheLastFour() = assertEquals("••••5678", passwordHint("12345678"))

    @Test fun shortPasswordShowsOnlyTheLastTwo() = assertEquals("••••ab", passwordHint("1234ab"))

    @Test fun lengthNeverShows() = assertEquals(passwordHint("aaaaaaaaaaaaaaaa1234").length, passwordHint("xx1234").length + 2)
}
