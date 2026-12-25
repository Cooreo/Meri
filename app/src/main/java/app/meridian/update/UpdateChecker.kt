package app.meridian.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import app.meridian.domain.UpdateLogic
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray

data class UpdateCheckResult(
    val available: Boolean,
    val version: Int,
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
            val current = currentVersionCode()
            var newest: Pair<Int, String>? = null
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val version = UpdateLogic.versionFromName(item.optString("name")) ?: continue
                if (UpdateLogic.isNewer(version, current) && (newest == null || UpdateLogic.isNewer(version, newest!!.first))) {
                    newest = version to item.optString("download_url")
                }
            }
            return newest?.let { UpdateCheckResult(true, it.first, it.second) }
                ?: UpdateCheckResult(false, current)
        } finally {
            connection.disconnect()
        }
    }

    fun download(url: String): java.io.File {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", "Meridian-Updater")
        try {
            if (connection.responseCode !in 200..299) throw UpdateCheckFailed("Download unavailable")
            val file = java.io.File.createTempFile("meridian-v", ".apk", context.cacheDir)
            connection.inputStream.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            return file
        } finally {
            connection.disconnect()
        }
    }

    private fun currentVersionCode(): Int {
        val info = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else {
            @Suppress("DEPRECATION")
            info.versionCode
        }
    }

    companion object {
        const val API_URL = "https://api.github.com/repos/Cooreo/Meri/contents/app/release?ref=arena/0c30efb9-meri"
    }
}
