package dev.sapphiron.weather

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableStateOf

class MainActivity : AppCompatActivity() {
    private val deepLink = mutableStateOf<WidgetDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            deepLink.value = parseWidgetDeepLink(intent)
        }
        setContent {
            WeatherApp(
                deepLink = deepLink.value,
                onDeepLinkHandled = { deepLink.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseWidgetDeepLink(intent)?.let { deepLink.value = it }
    }
}
