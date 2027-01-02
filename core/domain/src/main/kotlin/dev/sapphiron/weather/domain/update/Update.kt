package dev.sapphiron.weather.domain.update

import java.io.File

data class AppUpdate(
    val version: String,
    val apkUrl: String,
    val checksumUrl: String?,
    val releaseUrl: String,
)

interface UpdateRepository {
    /**
     * Returns the latest published release newer than [currentVersion], or `null` when the app is up to date.
     * Unless [force] is set, the last check result is reused for a day to keep GitHub API traffic low.
     */
    suspend fun checkForUpdate(
        currentVersion: String,
        force: Boolean = false,
    ): Result<AppUpdate?>

    /**
     * Downloads the release APK into the app cache, verifies its SHA-256 checksum when available
     * and reports progress in `0..1`.
     */
    suspend fun downloadApk(
        update: AppUpdate,
        onProgress: (Float) -> Unit,
    ): Result<File>
}

fun isNewerVersion(
    latest: String,
    current: String,
): Boolean {
    val left = parseVersion(latest) ?: return false
    val right = parseVersion(current) ?: return false
    return when {
        left[0] != right[0] -> left[0] > right[0]
        left[1] != right[1] -> left[1] > right[1]
        else -> left[2] > right[2]
    }
}

private fun parseVersion(raw: String): IntArray? {
    val core =
        raw
            .trim()
            .removePrefix("v")
            .substringBefore("-")
            .substringBefore("+")
    val parts = core.split('.')
    if (parts.size != 3) return null
    return IntArray(3) { parts[it].toIntOrNull() ?: return null }
}
