package dev.sapphiron.weather.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherConditionTest {
    @Test
    fun mapsAllSupportedWmoCodes() {
        val expected =
            mapOf(
                0 to WeatherCondition.CLEAR,
                1 to WeatherCondition.MAINLY_CLEAR,
                2 to WeatherCondition.PARTLY_CLOUDY,
                3 to WeatherCondition.OVERCAST,
                45 to WeatherCondition.FOG,
                48 to WeatherCondition.FOG,
                51 to WeatherCondition.DRIZZLE,
                53 to WeatherCondition.DRIZZLE,
                55 to WeatherCondition.DRIZZLE,
                56 to WeatherCondition.FREEZING_DRIZZLE,
                57 to WeatherCondition.FREEZING_DRIZZLE,
                61 to WeatherCondition.RAIN,
                63 to WeatherCondition.RAIN,
                65 to WeatherCondition.RAIN,
                66 to WeatherCondition.FREEZING_RAIN,
                67 to WeatherCondition.FREEZING_RAIN,
                71 to WeatherCondition.SNOW,
                73 to WeatherCondition.SNOW,
                75 to WeatherCondition.SNOW,
                77 to WeatherCondition.SNOW,
                80 to WeatherCondition.RAIN_SHOWERS,
                81 to WeatherCondition.RAIN_SHOWERS,
                82 to WeatherCondition.RAIN_SHOWERS,
                85 to WeatherCondition.SNOW_SHOWERS,
                86 to WeatherCondition.SNOW_SHOWERS,
                95 to WeatherCondition.THUNDERSTORM,
                96 to WeatherCondition.THUNDERSTORM,
                99 to WeatherCondition.THUNDERSTORM,
            )
        expected.forEach { (code, condition) ->
            assertEquals("WMO $code", condition, WeatherCondition.fromWmo(code))
        }
    }

    @Test
    fun mapsUnknownCodeToUnknown() {
        assertEquals(WeatherCondition.UNKNOWN, WeatherCondition.fromWmo(-1))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCondition.fromWmo(42))
    }
}
