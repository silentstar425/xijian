package app.xijian.still.update

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.BufferedOutputStream
import java.io.File
import java.net.ServerSocket
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/** Minimal HTTP/1.1 stub so tests do not depend on com.sun.net.httpserver. */
class UpdateHttpIntegrationTest {
    private lateinit var base: String
    private lateinit var apkBytes: ByteArray
    private lateinit var apkSha: String
    private val running = AtomicBoolean(true)
    private var serverThread: Thread? = null
    private var serverSocket: ServerSocket? = null

    @Before
    fun setUp() {
        apkBytes = ByteArray(4096) { i -> (i * 17).toByte() }
        apkSha = MessageDigest.getInstance("SHA-256").digest(apkBytes).joinToString("") { "%02x".format(it) }
        val ss = ServerSocket(0)
        serverSocket = ss
        val port = ss.localPort
        base = "http://127.0.0.1:$port"
        serverThread = thread(isDaemon = true, name = "xijian-upd-http") {
            while (running.get()) {
                try {
                    val socket = ss.accept()
                    Executors.newSingleThreadExecutor().execute {
                        socket.use { s ->
                            val input = s.getInputStream().bufferedReader()
                            val requestLine = input.readLine() ?: return@execute
                            while (true) {
                                val line = input.readLine() ?: break
                                if (line.isEmpty()) break
                            }
                            val path = requestLine.split(" ").getOrNull(1) ?: "/"
                            val (code, body, contentType) = when (path) {
                                "/latest.json" -> Triple(
                                    200,
                                    """{"versionCode":3,"versionName":"1.0.2","apkUrl":"$base/app.apk","sha256":"$apkSha","changelog":"test"}"""
                                        .toByteArray(),
                                    "application/json",
                                )
                                "/latest-same.json" -> Triple(
                                    200,
                                    """{"versionCode":2,"versionName":"1.0.1","apkUrl":"$base/app.apk","sha256":"$apkSha"}"""
                                        .toByteArray(),
                                    "application/json",
                                )
                                "/app.apk" -> Triple(200, apkBytes, "application/vnd.android.package-archive")
                                "/gone.json" -> Triple(404, ByteArray(0), "text/plain")
                                else -> Triple(404, ByteArray(0), "text/plain")
                            }
                            val out = BufferedOutputStream(s.getOutputStream())
                            val headers = buildString {
                                append("HTTP/1.1 $code OK\r\n")
                                if (code == 404) {
                                    // rewrite status for 404
                                }
                                clear()
                                append(if (code == 200) "HTTP/1.1 200 OK\r\n" else "HTTP/1.1 404 Not Found\r\n")
                                append("Content-Type: $contentType\r\n")
                                append("Content-Length: ${body.size}\r\n")
                                append("Connection: close\r\n\r\n")
                            }.toByteArray()
                            out.write(headers)
                            if (body.isNotEmpty()) out.write(body)
                            out.flush()
                        }
                    }
                } catch (_: Exception) {
                    if (!running.get()) break
                }
            }
        }
    }

    @After
    fun tearDown() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverThread?.join(1000)
    }

    @Test
    fun checkFindsUpdate() {
        val result = UpdateChecker.check("$base/latest.json", currentVersionCode = 2, currentVersionName = "1.0.1")
        assertTrue(result is UpdateCheckResult.Available)
        result as UpdateCheckResult.Available
        assertEquals(3, result.manifest.versionCode)
    }

    @Test
    fun checkReportsUpToDate() {
        val result = UpdateChecker.check("$base/latest-same.json", 2, "1.0.1")
        assertTrue(result is UpdateCheckResult.UpToDate)
    }

    @Test
    fun checkUnreachable() {
        val result = UpdateChecker.check("$base/gone.json", 2, "1.0.1")
        assertTrue(result is UpdateCheckResult.Failed)
        assertEquals(UpdateFailure.Unreachable, (result as UpdateCheckResult.Failed).reason)
    }

    @Test
    fun downloadAcceptsMatchingSha() {
        val dir = createTempDir(prefix = "xijian-upd-")
        try {
            val file = File(dir, "out.apk")
            val digest = MessageDigest.getInstance("SHA-256")
            file.outputStream().use { fos ->
                UpdateChecker.httpDownload("$base/app.apk") { buf, n ->
                    fos.write(buf, 0, n)
                    digest.update(buf, 0, n)
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            assertTrue(Sha256.matches(apkSha, actual))
            assertEquals(apkBytes.size.toLong(), file.length())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun downloadRejectsMismatchedShaLogic() {
        val manifest = UpdateManifestParser.parse(
            """{"versionCode":3,"versionName":"1.0.2","apkUrl":"$base/app.apk","sha256":"${"b".repeat(64)}"}""",
        )
        assertTrue(!Sha256.matches(manifest.sha256, apkSha))
    }
}
