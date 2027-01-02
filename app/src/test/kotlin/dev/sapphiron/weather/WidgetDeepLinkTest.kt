package dev.sapphiron.weather

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class WidgetDeepLinkTest {
    @Test
    fun parsesHomeHourAndDayLinks() {
        assertEquals(WidgetDeepLink.Home, parseWidgetDeepLink(intent("weather://home")))
        assertEquals(
            WidgetDeepLink.Hour(1_800_000_000_000L),
            parseWidgetDeepLink(intent("weather://home?hour=1800000000000")),
        )
        assertEquals(WidgetDeepLink.Day("2027-01-04"), parseWidgetDeepLink(intent("weather://day?date=2027-01-04")))
        assertEquals(WidgetDeepLink.Update, parseWidgetDeepLink(intent("weather://update")))
    }

    @Test
    fun ignoresInvalidLinks() {
        assertNull(parseWidgetDeepLink(null))
        assertNull(parseWidgetDeepLink(intent("https://home")))
        assertNull(parseWidgetDeepLink(intent("weather://day?date=not-a-date")))
        assertNull(parseWidgetDeepLink(intent("weather://home?hour=abc")))
        assertNull(parseWidgetDeepLink(intent("weather://unknown")))
    }

    private fun intent(uri: String): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
}
