package com.grafik.update

import android.content.Context
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data class Available(
        val version: String,
        val downloadUrl: String,
        val releaseUrl: String,
        val notes: String
    ) : UpdateCheckResult

    data object UpToDate : UpdateCheckResult
    data object NoRelease : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

object UpdateChecker {
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/servitantgit/PlanZmian-Android/releases/latest"
    private const val APK_ASSET_NAME = "app-release.apk"

    suspend fun check(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val installedVersion = packageInfo.versionName ?: return@withContext UpdateCheckResult.Failed

            connection = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PlanZmian-Android")
            }

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext UpdateCheckResult.NoRelease
            }
            if (responseCode !in 200..299) {
                return@withContext UpdateCheckResult.Failed
            }

            val release = connection.inputStream.bufferedReader().use {
                JsonParser.parseString(it.readText()).asJsonObject
            }
            val tag = release.get("tag_name")?.asString ?: return@withContext UpdateCheckResult.Failed
            val latestVersion = tag.removePrefix("v")
            val versionComparison = compareVersions(latestVersion, installedVersion)
            if (versionComparison == Int.MIN_VALUE) {
                return@withContext UpdateCheckResult.Failed
            }
            if (versionComparison <= 0) {
                return@withContext UpdateCheckResult.UpToDate
            }

            val assets = release.getAsJsonArray("assets") ?: return@withContext UpdateCheckResult.Failed
            val apk = assets.firstOrNull { it.asJsonObject.get("name")?.asString == APK_ASSET_NAME }
                ?.asJsonObject ?: return@withContext UpdateCheckResult.Failed
            val downloadUrl = apk.get("browser_download_url")?.asString
                ?: return@withContext UpdateCheckResult.Failed
            if (!downloadUrl.startsWith("https://github.com/")) {
                return@withContext UpdateCheckResult.Failed
            }

            UpdateCheckResult.Available(
                version = latestVersion,
                downloadUrl = downloadUrl,
                releaseUrl = release.get("html_url")?.asString.orEmpty(),
                notes = release.get("body")?.takeUnless { it.isJsonNull }?.asString.orEmpty()
            )
        } catch (_: Exception) {
            UpdateCheckResult.Failed
        } finally {
            connection?.disconnect()
        }
    }

    internal fun compareVersions(left: String, right: String): Int {
        fun parts(value: String): List<Int>? {
            val clean = value.removePrefix("v").substringBefore("-").substringBefore("+")
            val segments = clean.split(".")
            if (segments.isEmpty() || segments.any { it.isEmpty() || it.any { char -> !char.isDigit() } }) {
                return null
            }
            return segments.map { it.toIntOrNull() ?: return null }
        }

        val leftParts = parts(left) ?: return Int.MIN_VALUE
        val rightParts = parts(right) ?: return Int.MIN_VALUE
        for (index in 0 until maxOf(leftParts.size, rightParts.size)) {
            val a = leftParts.getOrElse(index) { 0 }
            val b = rightParts.getOrElse(index) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }
}
