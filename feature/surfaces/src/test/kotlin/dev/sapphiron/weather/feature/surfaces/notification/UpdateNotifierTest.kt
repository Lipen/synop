package dev.sapphiron.weather.feature.surfaces.notification

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import dev.sapphiron.weather.core.ui.AppLocale
import dev.sapphiron.weather.domain.update.AppUpdate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class UpdateNotifierTest {
    @Test
    fun postsAndCancelsUpdateNotification() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        AppLocale.init(app)
        val manager = app.getSystemService(NotificationManager::class.java)
        val update = AppUpdate("0.4.0", "https://example.com/synop.apk", null, "https://example.com/release")

        UpdateNotifier.notifyUpdate(app, update)

        val notification = shadowOf(manager).getNotification(UpdateNotifier.NOTIFICATION_ID)
        assertNotNull(notification)
        val channel = manager.getNotificationChannel(UpdateNotifier.CHANNEL_ID)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)

        UpdateNotifier.cancel(app)
        assertNull(shadowOf(manager).getNotification(UpdateNotifier.NOTIFICATION_ID))
    }
}
