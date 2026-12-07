package app.xijian.still.update

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

object Sha256 {
    fun ofStream(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(8192)
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            digest.update(buf, 0, n)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun ofFile(file: File): String = file.inputStream().use { ofStream(it) }

    fun matches(expected: String, actual: String): Boolean =
        expected.trim().equals(actual.trim(), ignoreCase = true)
}
