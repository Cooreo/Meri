package app.meridian.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import app.meridian.domain.ParsedApkVersion
import app.meridian.domain.SemVer
import app.meridian.domain.UpdateLogic
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray

data class UpdateCheckResult(
    val available: Boolean,
    val versionName: String,
    val versionCode: Int = 0,
    val downloadUrl: String? = null
)

class UpdateCheckFailed(message: String) : IOException(message)

class GitHubUpdateChecker(private val context: Context) {
    fun check(): UpdateCheckResult {
        val connection = URL(API_URL).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "Meridian-Updater")
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw UpdateCheckFailed("Update check unavailable (HTTP $status)")
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            val array = JSONArray(text)
            val currentCode = currentVersionCode()
            val currentName = currentVersionName()
            val currentSemVer = SemVer.parse(currentName)

            var newestSemVer: Pair<SemVer, String>? = null
            var newestLegacy: Pair<Int, String>? = null

            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val name = item.optString("name")
                val url = item.optString("download_url")
                if (url.isBlank()) continue
                when (val parsed = UpdateLogic.parseApkName(name)) {
                    is ParsedApkVersion.Semantic -> {
                        val newerThanInstalled = if (currentSemVer != null) {
                            UpdateLogic.isNewerSemVer(parsed.version, currentSemVer)
                        } else {
                            true
                        }
                        if (newerThanInstalled && (newestSemVer == null || parsed.version > newestSemVer!!.first)) {
                            newestSemVer = parsed.version to url
                        }
                    }
                    is ParsedApkVersion.Legacy -> {
                        if (UpdateLogic.isNewer(parsed.code, currentCode) &&
                            (newestLegacy == null || parsed.code > newestLegacy!!.first)
                        ) {
                            newestLegacy = parsed.code to url
                        }
                    }
                    null -> Unit
                }
            }

            if (newestSemVer != null) {
                return UpdateCheckResult(
                    available = true,
                    versionName = newestSemVer!!.first.toString(),
                    versionCode = newestLegacy?.first ?: currentCode,
                    downloadUrl = newestSemVer!!.second
                )
            }
            if (newestLegacy != null && currentSemVer == null) {
                return UpdateCheckResult(
                    available = true,
                    versionName = "v${newestLegacy!!.first}",
                    versionCode = newestLegacy!!.first,
                    downloadUrl = newestLegacy!!.second
                )
            }
            return UpdateCheckResult(false, currentName, currentCode)
        } finally {
            connection.disconnect()
        }
    }

    fun download(url: String): File {
        context.cacheDir.listFiles { file ->
            file.name.startsWith("meridian-") && file.name.endsWith(".apk")
        }?.forEach { runCatching { it.delete() } }

        val connection = URL(url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = true
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", "Meridian-Updater")
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw UpdateCheckFailed("Download unavailable (HTTP $status)")
            val file = File.createTempFile("meridian-", ".apk", context.cacheDir)
            connection.inputStream.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            if (file.length() <= 0L) {
                runCatching { file.delete() }
                throw UpdateCheckFailed("Downloaded APK was empty.")
            }
            return file
        } finally {
            connection.disconnect()
        }
    }

    private fun packageInfo() = if (Build.VERSION.SDK_INT >= 33) {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
    }

    private fun currentVersionCode(): Int {
        val info = packageInfo()
        return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else {
            @Suppress("DEPRECATION")
            info.versionCode
        }
    }

    private fun currentVersionName(): String = packageInfo().versionName ?: "0.0.0"

    companion object {
        const val API_URL = "https://api.github.com/repos/Cooreo/Meri/contents/app/release?ref=arena/3f62718c-meri"
    }
}
