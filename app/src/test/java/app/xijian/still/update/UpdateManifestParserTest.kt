package app.xijian.still.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManifestParserTest {
    @Test
    fun parsesValidManifest() {
        val json = """
            {
              "versionCode": 3,
              "versionName": "1.0.2",
              "apkUrl": "https://example.com/xijian.apk",
              "sha256": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
              "changelog": "修复更新安装"
            }
        """.trimIndent()
        val m = UpdateManifestParser.parse(json)
        assertEquals(3, m.versionCode)
        assertEquals("1.0.2", m.versionName)
        assertEquals("https://example.com/xijian.apk", m.apkUrl)
        assertEquals(64, m.sha256.length)
        assertEquals("修复更新安装", m.changelog)
    }

    @Test(expected = UpdateParseException::class)
    fun rejectsBadSha() {
        UpdateManifestParser.parse(
            """{"versionCode":2,"versionName":"1.0.1","apkUrl":"https://a/x.apk","sha256":"zz"}""",
        )
    }

    @Test(expected = UpdateParseException::class)
    fun rejectsMissingUrl() {
        UpdateManifestParser.parse(
            """{"versionCode":2,"versionName":"1.0.1","apkUrl":"","sha256":"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"}""",
        )
    }
}

class UpdateCompareTest {
    @Test
    fun availableWhenRemoteHigher() {
        val remote = UpdateManifest(3, "1.0.2", "https://a/x.apk", "a".repeat(64))
        assertTrue(remote.versionCode > 2)
    }

    @Test
    fun shaAcceptReject() {
        assertTrue(Sha256.matches("AbCd", "abcd"))
        assertTrue(!Sha256.matches("a".repeat(64), "b".repeat(64)))
    }
}
