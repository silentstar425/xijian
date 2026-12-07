package app.xijian.still.update

import java.io.IOException
import java.net.HttpURLConnection
import java.net.UnknownHostException
import java.net.URL
import java.util.concurrent.TimeUnit

object UpdateChecker {
    private const val CONNECT_MS = 12_000
    private const val READ_MS = 20_000

    fun check(manifestUrl: String, currentVersionCode: Int, currentVersionName: String): UpdateCheckResult {
        return try {
            val body = httpGetText(manifestUrl)
            val manifest = try {
                UpdateManifestParser.parse(body)
            } catch (_: Exception) {
                return UpdateCheckResult.Failed(UpdateFailure.BadManifest)
            }
            if (manifest.versionCode <= currentVersionCode) {
                UpdateCheckResult.UpToDate(currentVersionName, currentVersionCode)
            } else {
                UpdateCheckResult.Available(manifest, currentVersionName, currentVersionCode)
            }
        } catch (e: UnknownHostException) {
            UpdateCheckResult.Failed(UpdateFailure.NoNetwork)
        } catch (e: IOException) {
            UpdateCheckResult.Failed(UpdateFailure.Unreachable)
        } catch (_: Exception) {
            UpdateCheckResult.Failed(UpdateFailure.Unknown)
        }
    }

    fun httpGetText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_MS
            readTimeout = READ_MS
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun httpDownload(url: String, onBytes: (ByteArray, Int) -> Unit) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_MS
            readTimeout = TimeUnit.MINUTES.toMillis(5).toInt()
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            conn.inputStream.use { input ->
                val buf = ByteArray(8192)
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    onBytes(buf, n)
                }
            }
        } finally {
            conn.disconnect()
        }
    }
}
