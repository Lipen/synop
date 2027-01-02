package dev.sapphiron.weather.core.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.sapphiron.weather.core.data.network.GitHubReleaseDto
import dev.sapphiron.weather.core.data.network.safeNetworkCall
import dev.sapphiron.weather.core.data.network.toDataError
import dev.sapphiron.weather.domain.provider.WeatherProviderException
import dev.sapphiron.weather.domain.repository.DataError
import dev.sapphiron.weather.domain.update.AppUpdate
import dev.sapphiron.weather.domain.update.UpdateRepository
import dev.sapphiron.weather.domain.update.isNewerVersion
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.time.Clock

internal val Context.updatesDataStore: DataStore<Preferences> by preferencesDataStore(name = "updates")

class GitHubUpdateRepository(
    private val client: HttpClient,
    private val context: Context,
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
    private val releasesUrl: String = "https://api.github.com/repos/Lipen/synop/releases/latest",
) : UpdateRepository {
    override suspend fun checkForUpdate(
        currentVersion: String,
        force: Boolean,
    ): Result<AppUpdate?> {
        val now = clock.millis()
        val stored = dataStore.data.first()
        val lastCheck = stored[Keys.LAST_CHECK_MILLIS]
        if (!force && lastCheck != null && now - lastCheck in 0 until CHECK_INTERVAL_MILLIS) {
            return Result.success(stored.toAppUpdate()?.takeIf { isNewerVersion(it.version, currentVersion) })
        }
        return safeNetworkCall {
            val response =
                client.get(releasesUrl) {
                    header(HttpHeaders.Accept, "application/vnd.github+json")
                    header(HttpHeaders.UserAgent, "Synop/$currentVersion")
                }
            if (!response.status.isSuccess()) {
                throw WeatherProviderException(response.status.toDataError())
            }
            val release = response.body<GitHubReleaseDto>()
            val version = release.tagName.removePrefix("v")
            val update =
                if (isNewerVersion(version, currentVersion)) {
                    val apk =
                        release.assets.firstOrNull { it.name.endsWith(".apk") }
                            ?: throw WeatherProviderException(DataError.Malformed)
                    val checksum = release.assets.firstOrNull { it.name.endsWith(".apk.sha256") }
                    AppUpdate(
                        version = version,
                        apkUrl = apk.downloadUrl,
                        checksumUrl = checksum?.downloadUrl,
                        releaseUrl = release.htmlUrl,
                    )
                } else {
                    null
                }
            dataStore.edit { prefs ->
                prefs[Keys.LAST_CHECK_MILLIS] = now
                if (update == null) {
                    prefs.remove(Keys.UPDATE_VERSION)
                    prefs.remove(Keys.APK_URL)
                    prefs.remove(Keys.CHECKSUM_URL)
                    prefs.remove(Keys.RELEASE_URL)
                } else {
                    prefs[Keys.UPDATE_VERSION] = update.version
                    prefs[Keys.APK_URL] = update.apkUrl
                    prefs[Keys.CHECKSUM_URL] = update.checksumUrl.orEmpty()
                    prefs[Keys.RELEASE_URL] = update.releaseUrl
                }
            }
            update
        }
    }

    override suspend fun downloadApk(
        update: AppUpdate,
        onProgress: (Float) -> Unit,
    ): Result<File> =
        withContext(Dispatchers.IO) {
            safeNetworkCall {
                val expectedHash =
                    update.checksumUrl?.let { url ->
                        val response =
                            client.get(url) {
                                header(HttpHeaders.UserAgent, "Synop")
                            }
                        if (!response.status.isSuccess()) {
                            throw WeatherProviderException(response.status.toDataError())
                        }
                        response
                            .bodyAsText()
                            .trim()
                            .substringBefore(' ')
                            .lowercase()
                    }
                val target = File(context.cacheDir, "synop-${update.version}.apk")
                val partial = File(context.cacheDir, "synop-${update.version}.apk.part")
                val digest = MessageDigest.getInstance("SHA-256")
                client
                    .prepareGet(update.apkUrl) {
                        header(HttpHeaders.UserAgent, "Synop")
                        timeout {
                            requestTimeoutMillis = APK_DOWNLOAD_TIMEOUT_MILLIS
                        }
                    }.execute { response ->
                        if (!response.status.isSuccess()) {
                            throw WeatherProviderException(response.status.toDataError())
                        }
                        val total = response.contentLength() ?: -1L
                        val channel = response.bodyAsChannel()
                        partial.outputStream().use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var received = 0L
                            while (true) {
                                val read = channel.readAvailable(buffer, 0, buffer.size)
                                if (read < 0) break
                                if (read == 0) continue
                                output.write(buffer, 0, read)
                                digest.update(buffer, 0, read)
                                received += read
                                if (total > 0) {
                                    onProgress((received.toFloat() / total).coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                if (expectedHash != null && !expectedHash.equals(actualHash, ignoreCase = true)) {
                    partial.delete()
                    throw WeatherProviderException(DataError.Malformed)
                }
                if (target.exists()) {
                    target.delete()
                }
                if (!partial.renameTo(target)) {
                    partial.delete()
                    throw WeatherProviderException(DataError.Malformed)
                }
                onProgress(1f)
                target
            }
        }

    private fun Preferences.toAppUpdate(): AppUpdate? {
        val version = this[Keys.UPDATE_VERSION] ?: return null
        val apkUrl = this[Keys.APK_URL] ?: return null
        return AppUpdate(
            version = version,
            apkUrl = apkUrl,
            checksumUrl = this[Keys.CHECKSUM_URL]?.takeIf { it.isNotBlank() },
            releaseUrl = this[Keys.RELEASE_URL].orEmpty(),
        )
    }

    private object Keys {
        val LAST_CHECK_MILLIS = longPreferencesKey("last_check_millis")
        val UPDATE_VERSION = stringPreferencesKey("update_version")
        val APK_URL = stringPreferencesKey("apk_url")
        val CHECKSUM_URL = stringPreferencesKey("checksum_url")
        val RELEASE_URL = stringPreferencesKey("release_url")
    }

    private companion object {
        const val CHECK_INTERVAL_MILLIS = 24L * 60L * 60L * 1000L
        const val APK_DOWNLOAD_TIMEOUT_MILLIS = 10L * 60L * 1000L
    }
}
