package dev.sapphiron.weather.feature.surfaces.widget

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.sapphiron.weather.core.ui.AppLocale
import dev.sapphiron.weather.core.ui.WeatherFormat
import dev.sapphiron.weather.domain.model.Location
import dev.sapphiron.weather.domain.model.WeatherCondition
import dev.sapphiron.weather.domain.model.WeatherSnapshot
import dev.sapphiron.weather.domain.repository.LocationsRepository
import dev.sapphiron.weather.domain.repository.WeatherRepository
import dev.sapphiron.weather.domain.settings.Settings
import dev.sapphiron.weather.domain.settings.SettingsRepository
import dev.sapphiron.weather.feature.surfaces.R
import dev.sapphiron.weather.feature.surfaces.notification.NotificationUpdater
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class WeatherWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode =
        SizeMode.Responsive(
            setOf(
                DpSize(110.dp, 110.dp),
                DpSize(250.dp, 110.dp),
            ),
        )

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val koin = GlobalContext.get()
        val snapshot = koin.get<WeatherRepository>().observePrimaryWeather().first()
        val settings = koin.get<SettingsRepository>().settings.first()
        val location = koin.get<LocationsRepository>().observePrimaryLocation().first()
        val localizedContext = AppLocale.localizedContext(context)
        provideContent {
            WidgetContent(
                context = localizedContext,
                snapshot = snapshot,
                settings = settings,
                location = location,
            )
        }
    }
}

@Composable
private fun WidgetContent(
    context: Context,
    snapshot: WeatherSnapshot?,
    settings: Settings,
    location: Location?,
) {
    val compact = LocalSize.current.width.value < 200f
    val background =
        GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFFEEF1F9)))
            .padding(12.dp)
            .clickable(actionStartActivity(ComponentName(context.packageName, "dev.sapphiron.weather.MainActivity")))
    if (snapshot == null) {
        Column(
            modifier = background,
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = context.getString(R.string.widget_no_data),
                style = TextStyle(color = ColorProvider(Color(0xFF1C2233)), fontSize = 13.sp),
            )
        }
        return
    }
    val current = snapshot.current
    val zone = runCatching { ZoneId.of(location?.timezone ?: "Europe/Moscow") }.getOrDefault(ZoneId.of("Europe/Moscow"))
    val temperature = WeatherFormat.temperatureShort(context, current.temperatureC, settings.temperatureUnit)
    val condition = WeatherFormat.condition(context, current.condition)
    val feels = WeatherFormat.temperatureShort(context, current.feelsLikeC, settings.temperatureUnit)
    val updated = WeatherFormat.time(snapshot.fetchedAt, zone)
    if (compact) {
        Column(
            modifier = background,
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "${emoji(current.condition)} $temperature",
                style =
                    TextStyle(
                        color = ColorProvider(Color(0xFF1C2233)),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                    ),
            )
            Text(
                text = condition,
                style = TextStyle(color = ColorProvider(Color(0xFF1C2233)), fontSize = 13.sp),
            )
            Text(
                text = "$feels · $updated",
                style = TextStyle(color = ColorProvider(Color(0xFF56607A)), fontSize = 11.sp),
            )
        }
    } else {
        Row(
            modifier = background,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier.padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${emoji(current.condition)} $temperature",
                    style =
                        TextStyle(
                            color = ColorProvider(Color(0xFF1C2233)),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                )
                Text(
                    text = condition,
                    style = TextStyle(color = ColorProvider(Color(0xFF1C2233)), fontSize = 13.sp),
                )
                Text(
                    text = "$feels · $updated",
                    style = TextStyle(color = ColorProvider(Color(0xFF56607A)), fontSize = 11.sp),
                )
                snapshot.daily.firstOrNull()?.let { day ->
                    val range =
                        WeatherFormat.temperatureRange(
                            context,
                            day.tempMinC,
                            day.tempMaxC,
                            settings.temperatureUnit,
                        )
                    val probability = day.precipProbabilityMax?.let { " · $it%" }.orEmpty()
                    Text(
                        text = "$range$probability",
                        style = TextStyle(color = ColorProvider(Color(0xFF56607A)), fontSize = 11.sp),
                    )
                }
            }
            Column(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.End,
            ) {
                snapshot.hourly
                    .filter { !it.time.isBefore(snapshot.current.time.truncatedTo(ChronoUnit.HOURS)) }
                    .take(3)
                    .forEach { hour ->
                        val temperature =
                            WeatherFormat.temperatureShort(
                                context,
                                hour.temperatureC,
                                settings.temperatureUnit,
                            )
                        Text(
                            text = "${WeatherFormat.time(hour.time, zone)}  $temperature",
                            style = TextStyle(color = ColorProvider(Color(0xFF1C2233)), fontSize = 12.sp),
                        )
                    }
                Text(
                    text = context.getString(R.string.widget_refresh),
                    modifier =
                        GlanceModifier
                            .padding(top = 4.dp)
                            .clickable(actionRunCallback<RefreshAction>()),
                    style =
                        TextStyle(
                            color = ColorProvider(Color(0xFF3A4E8C)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                )
            }
        }
    }
}

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()
}

private fun emoji(condition: WeatherCondition): String =
    when (condition) {
        WeatherCondition.CLEAR, WeatherCondition.MAINLY_CLEAR -> "☀️"
        WeatherCondition.PARTLY_CLOUDY -> "⛅"
        WeatherCondition.OVERCAST, WeatherCondition.UNKNOWN -> "☁️"
        WeatherCondition.FOG -> "🌫️"
        WeatherCondition.DRIZZLE, WeatherCondition.RAIN, WeatherCondition.RAIN_SHOWERS -> "🌧️"
        WeatherCondition.FREEZING_DRIZZLE, WeatherCondition.FREEZING_RAIN -> "🌧️"
        WeatherCondition.SNOW, WeatherCondition.SNOW_SHOWERS -> "❄️"
        WeatherCondition.THUNDERSTORM -> "⛈️"
    }
