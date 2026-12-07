package app.xijian.still.update

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest

object ApkDownloader {
    fun downloadAndVerify(context: Context, manifest: UpdateManifest): DownloadedApk {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outFile = File(dir, "xijian-update-${manifest.versionCode}.apk")
        if (outFile.exists()) outFile.delete()
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            FileOutputStream(outFile).use { fos ->
                UpdateChecker.httpDownload(manifest.apkUrl) { buf, n ->
                    fos.write(buf, 0, n)
                    digest.update(buf, 0, n)
                }
            }
        } catch (e: IOException) {
            outFile.delete()
            throw DownloadException(UpdateFailure.DownloadFailed, e)
        } catch (e: Exception) {
            outFile.delete()
            throw DownloadException(UpdateFailure.DownloadFailed, e)
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (!Sha256.matches(manifest.sha256, actual)) {
            outFile.delete()
            throw DownloadException(UpdateFailure.BadChecksum)
        }
        return DownloadedApk(file = outFile, sha256 = actual, manifest = manifest)
    }
}

class DownloadException(
    val failure: UpdateFailure,
    cause: Throwable? = null,
) : Exception(failure.name, cause)
