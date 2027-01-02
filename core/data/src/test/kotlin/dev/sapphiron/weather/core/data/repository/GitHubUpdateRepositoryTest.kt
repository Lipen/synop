package dev.sapphiron.weather.core.data.repository

import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.security.MessageDigest
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class GitHubUpdateRepositoryTest {
    private val apkBytes = "fake-apk-content".toByteArray()
    private var releaseRequests = 0
    private var releaseTag = "v0.2.0"
    private var checksumOverride: String? = null
    private lateinit var server: HttpServer
    private lateinit var client: HttpClient
    private lateinit var repository: GitHubUpdateRepository
    private val clock = Clock.fixed(Instant.parse("2027-01-02T00:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val base = "http://127.0.0.1:${server.address.port}"
        server.createContext("/releases/latest") { exchange ->
            releaseRequests++
            val body =
                """
                {
                  "tag_name": "$releaseTag",
                  "html_url": "https://github.com/Lipen/synop/releases/tag/$releaseTag",
                  "assets": [
                    {
                      "name": "synop-0.2.0.apk",
                      "browser_download_url": "$base/synop-0.2.0.apk"
                    },
                    {
                      "name": "synop-0.2.0.apk.sha256",
                      "browser_download_url": "$base/synop-0.2.0.apk.sha256"
                    }
                  ]
                }
                """.trimIndent().toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.createContext("/synop-0.2.0.apk") { exchange ->
            exchange.sendResponseHeaders(200, apkBytes.size.toLong())
            exchange.responseBody.use { it.write(apkBytes) }
        }
        server.createContext("/synop-0.2.0.apk.sha256") { exchange ->
            val hash = checksumOverride ?: sha256(apkBytes)
            val body = "$hash  synop-0.2.0.apk\n".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        val context = RuntimeEnvironment.getApplication()
        client =
            HttpClient(OkHttp) {
                install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
            }
        repository =
            GitHubUpdateRepository(
                client = client,
                context = context,
                dataStore = context.updatesDataStore,
                clock = clock,
                releasesUrl = "$base/releases/latest",
            )
    }

    @After
    fun tearDown() {
        client.close()
        server.stop(0)
    }

    @Test
    fun findsNewerReleaseDownloadsAndVerifiesChecksum() =
        runBlocking {
            val update = repository.checkForUpdate("0.1.0", force = true).getOrThrow()!!
            assertEquals("0.2.0", update.version)
            assertEquals("https://github.com/Lipen/synop/releases/tag/v0.2.0", update.releaseUrl)

            var lastProgress = 0f
            val apk = repository.downloadApk(update) { lastProgress = it }.getOrThrow()
            assertArrayEquals(apkBytes, apk.readBytes())
            assertEquals(1f, lastProgress)
        }

    @Test
    fun reusesCachedCheckWithinADayAndIgnoresItForSameVersion() =
        runBlocking {
            val first = repository.checkForUpdate("0.1.0", force = true).getOrThrow()
            assertEquals("0.2.0", first?.version)
            val cached = repository.checkForUpdate("0.1.0", force = false).getOrThrow()
            assertEquals("0.2.0", cached?.version)
            assertEquals(1, releaseRequests)

            assertNull(repository.checkForUpdate("0.2.0", force = false).getOrThrow())
            assertEquals(1, releaseRequests)
        }

    @Test
    fun reportsUpToDateReleaseAsNoUpdate() =
        runBlocking {
            releaseTag = "v0.1.0"
            assertNull(repository.checkForUpdate("0.1.0", force = true).getOrThrow())
        }

    @Test
    fun rejectsDownloadWhenChecksumDoesNotMatch() =
        runBlocking {
            checksumOverride = "0".repeat(64)
            val update = repository.checkForUpdate("0.1.0", force = true).getOrThrow()!!
            val result = repository.downloadApk(update) {}
            assertTrue(result.isFailure)
        }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
