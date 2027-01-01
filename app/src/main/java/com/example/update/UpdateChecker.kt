package com.example.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URI
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class ReleaseInfo(
  val tagName: String,
  val versionName: String,
  val releaseNotes: String,
  val htmlUrl: String,
  val isPrerelease: Boolean,
  val publishedAt: String,
)

sealed interface UpdateCheckState {
  data object Idle : UpdateCheckState
  data object Checking : UpdateCheckState
  data object Unconfigured : UpdateCheckState
  data class UpToDate(val latest: ReleaseInfo) : UpdateCheckState
  data class UpdateAvailable(val latest: ReleaseInfo) : UpdateCheckState
  data class NoReleasesYet(val releasesUrl: String) : UpdateCheckState
  data class Error(val message: String, val fallbackUrl: String?) : UpdateCheckState
}

/**
 * Minimal, zero-dependency GitHub Releases update checker using HttpsURLConnection.
 * Strictly read-only: never downloads or installs APKs inside the app.
 */
object UpdateChecker {

  private const val CONNECT_TIMEOUT_MS = 8_000
  private const val READ_TIMEOUT_MS = 8_000
  private const val MAX_RESPONSE_BYTES = 128 * 1024
  private const val PLACEHOLDER_OWNER = "OWNER/"
  private val REPO_PATTERN = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
  private val SEMVER_PATTERN = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+).*$")

  fun isValidGithubRepo(repo: String): Boolean {
    val trimmed = repo.trim()
    return trimmed.isNotEmpty() &&
      !trimmed.startsWith(PLACEHOLDER_OWNER, ignoreCase = true) &&
      REPO_PATTERN.matches(trimmed)
  }

  fun latestReleasesPageUrl(repo: String): String =
    if (isValidGithubRepo(repo)) {
      "https://github.com/${repo.trim()}/releases/latest"
    } else {
      "https://github.com"
    }

  fun allReleasesPageUrl(repo: String): String =
    if (isValidGithubRepo(repo)) {
      "https://github.com/${repo.trim()}/releases"
    } else {
      "https://github.com"
    }

  /**
   * Ensures opened external URLs are strictly HTTPS on github.com.
   */
  fun validateGithubUrl(rawUrl: String?, fallbackUrl: String): String {
    if (rawUrl.isNullOrBlank()) return fallbackUrl
    return try {
      val uri = URI(rawUrl.trim())
      val scheme = uri.scheme?.lowercase()
      val host = uri.host?.lowercase()
      if (scheme == "https" && (host == "github.com" || host == "www.github.com")) {
        uri.toString()
      } else {
        fallbackUrl
      }
    } catch (_: Exception) {
      fallbackUrl
    }
  }

  /**
   * Compares two semantic version strings (e.g. "1.0.0" vs "v1.0.2").
   * Returns negative if current < latest, 0 if equal, positive if current > latest.
   */
  fun compareSemanticVersions(current: String, latest: String): Int {
    val cur = parseSemVer(current) ?: return if (current.trim().removePrefix("v") == latest.trim().removePrefix("v")) 0 else -1
    val lat = parseSemVer(latest) ?: return 0
    for (i in 0..2) {
      if (cur[i] != lat[i]) return cur[i].compareTo(lat[i])
    }
    return 0
  }

  private fun parseSemVer(version: String): IntArray? {
    val match = SEMVER_PATTERN.matchEntire(version.trim()) ?: return null
    val major = match.groupValues[1].toIntOrNull() ?: return null
    val minor = match.groupValues[2].toIntOrNull() ?: return null
    val patch = match.groupValues[3].toIntOrNull() ?: return null
    return intArrayOf(major, minor, patch)
  }

  suspend fun checkLatestRelease(
    repo: String,
    currentVersionName: String,
  ): UpdateCheckState = withContext(Dispatchers.IO) {
    val trimmedRepo = repo.trim()
    if (!isValidGithubRepo(trimmedRepo)) {
      return@withContext UpdateCheckState.Unconfigured
    }

    val fallbackReleasesUrl = allReleasesPageUrl(trimmedRepo)
    val apiUrl = "https://api.github.com/repos/$trimmedRepo/releases/latest"
    var connection: HttpsURLConnection? = null

    try {
      val url = URL(apiUrl)
      if (!url.protocol.equals("https", ignoreCase = true) ||
        !url.host.equals("api.github.com", ignoreCase = true)
      ) {
        return@withContext UpdateCheckState.Error(
          message = "Invalid update endpoint.",
          fallbackUrl = fallbackReleasesUrl,
        )
      }

      connection = (url.openConnection() as HttpsURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = READ_TIMEOUT_MS
        instanceFollowRedirects = false
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "LiteKeys/${currentVersionName.ifBlank { "1.0.0" }}")
      }

      val statusCode = connection.responseCode
      if (statusCode == 404) {
        return@withContext UpdateCheckState.NoReleasesYet(fallbackReleasesUrl)
      }
      if (statusCode !in 200..299) {
        return@withContext UpdateCheckState.Error(
          message = if (statusCode == 403) {
            "GitHub API rate limit reached. Try again later."
          } else {
            "Could not reach GitHub Releases (HTTP $statusCode)."
          },
          fallbackUrl = fallbackReleasesUrl,
        )
      }

      val body = readBounded(connection)
      val json = JSONObject(body)
      val tagName = json.optString("tag_name").trim()
      if (tagName.isEmpty()) {
        return@withContext UpdateCheckState.NoReleasesYet(fallbackReleasesUrl)
      }

      val versionName = tagName.removePrefix("v").removePrefix("V")
      val notes = json.optString("body").trim().ifEmpty { "No release notes provided." }
      val safeHtmlUrl = validateGithubUrl(
        rawUrl = json.optString("html_url"),
        fallbackUrl = latestReleasesPageUrl(trimmedRepo),
      )
      val isPrerelease = json.optBoolean("prerelease", false)
      val publishedAt = json.optString("published_at").take(10)

      val releaseInfo = ReleaseInfo(
        tagName = tagName,
        versionName = versionName,
        releaseNotes = notes,
        htmlUrl = safeHtmlUrl,
        isPrerelease = isPrerelease,
        publishedAt = publishedAt,
      )

      if (compareSemanticVersions(currentVersionName, versionName) < 0) {
        UpdateCheckState.UpdateAvailable(releaseInfo)
      } else {
        UpdateCheckState.UpToDate(releaseInfo)
      }
    } catch (_: Exception) {
      UpdateCheckState.Error(
        message = "No internet connection or unable to check GitHub right now.",
        fallbackUrl = fallbackReleasesUrl,
      )
    } finally {
      connection?.disconnect()
    }
  }

  private fun readBounded(connection: HttpsURLConnection): String {
    val sb = StringBuilder()
    BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
      val buffer = CharArray(2048)
      var total = 0
      while (true) {
        val read = reader.read(buffer)
        if (read == -1) break
        total += read
        if (total > MAX_RESPONSE_BYTES) {
          throw IllegalStateException("Response exceeded size limit")
        }
        sb.append(buffer, 0, read)
      }
    }
    return sb.toString()
  }
}
