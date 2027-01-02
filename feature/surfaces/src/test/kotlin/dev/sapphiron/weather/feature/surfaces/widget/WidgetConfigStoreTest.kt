package dev.sapphiron.weather.feature.surfaces.widget

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetConfigStoreTest {
    @Test
    fun savesAndDeletesPerWidgetConfig() =
        runBlocking {
            val context = RuntimeEnvironment.getApplication()
            val store = WidgetConfigStore
            store.save(context, 42, WidgetConfig(locationId = "geo-1", showFeels = false, showPrecip = true))

            assertEquals(WidgetConfig("geo-1", showFeels = false, showPrecip = true), store.load(context, 42))
            assertEquals(WidgetConfig(), store.load(context, 7))

            store.delete(context, intArrayOf(42))

            assertNull(store.load(context, 42).locationId)
            assertEquals(true, store.load(context, 42).showFeels)
        }
}
