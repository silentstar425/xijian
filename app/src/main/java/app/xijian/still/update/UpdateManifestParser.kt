package app.xijian.still.update

/**
 * Tiny JSON reader for the flat update manifest.
 * Avoids org.json so JVM unit tests can run without Android stubs.
 */
object UpdateManifestParser {
    fun parse(text: String): UpdateManifest {
        val root = FlatJson.objectOf(text)
        val versionCode = root.int("versionCode") ?: throw UpdateParseException("versionCode")
        val versionName = root.string("versionName")?.trim().orEmpty()
        val apkUrl = root.string("apkUrl")?.trim().orEmpty()
        val sha256 = root.string("sha256")?.trim()?.lowercase().orEmpty()
        val changelog = root.string("changelog")?.trim()?.takeIf { it.isNotEmpty() }
        if (versionCode < 1) throw UpdateParseException("versionCode")
        if (versionName.isEmpty()) throw UpdateParseException("versionName")
        if (apkUrl.isEmpty() || !(apkUrl.startsWith("https://") || apkUrl.startsWith("http://"))) {
            throw UpdateParseException("apkUrl")
        }
        if (!sha256.matches(Regex("^[a-f0-9]{64}$"))) throw UpdateParseException("sha256")
        return UpdateManifest(
            versionCode = versionCode,
            versionName = versionName,
            apkUrl = apkUrl,
            sha256 = sha256,
            changelog = changelog,
        )
    }
}

class UpdateParseException(val field: String) : Exception("bad field: $field")

internal object FlatJson {
    data class Obj(val map: Map<String, Any?>) {
        fun string(key: String): String? = map[key] as? String
        fun int(key: String): Int? = when (val v = map[key]) {
            is Int -> v
            is Long -> v.toInt()
            is Double -> v.toInt()
            is String -> v.toIntOrNull()
            else -> null
        }
    }

    fun objectOf(text: String): Obj {
        val s = text.trim()
        require(s.startsWith("{") && s.endsWith("}")) { "not an object" }
        val map = linkedMapOf<String, Any?>()
        var i = 1
        fun skipWs() {
            while (i < s.length && s[i].isWhitespace()) i++
        }
        fun parseString(): String {
            require(s[i] == '"')
            i++
            val sb = StringBuilder()
            while (i < s.length) {
                val c = s[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        val n = s[i++]
                        sb.append(
                            when (n) {
                                '"', '\\', '/' -> n
                                'n' -> '\n'
                                't' -> '\t'
                                'r' -> '\r'
                                'b' -> '\b'
                                'f' -> '\u000c'
                                'u' -> {
                                    val hex = s.substring(i, i + 4)
                                    i += 4
                                    hex.toInt(16).toChar()
                                }
                                else -> n
                            },
                        )
                    }
                    else -> sb.append(c)
                }
            }
            error("unterminated string")
        }
        fun parseValue(): Any? {
            skipWs()
            return when (s[i]) {
                '"' -> parseString()
                't' -> {
                    require(s.startsWith("true", i)); i += 4; true
                }
                'f' -> {
                    require(s.startsWith("false", i)); i += 5; false
                }
                'n' -> {
                    require(s.startsWith("null", i)); i += 4; null
                }
                '-', in '0'..'9' -> {
                    val start = i
                    if (s[i] == '-') i++
                    while (i < s.length && (s[i].isDigit() || s[i] == '.' || s[i] == 'e' || s[i] == 'E' || s[i] == '+' || s[i] == '-')) {
                        // stop minus after first unless exponent — keep simple
                        if (s[i] == '-' && i != start && s[i - 1] !in setOf('e', 'E')) break
                        i++
                    }
                    val num = s.substring(start, i)
                    if (num.contains('.') || num.contains('e', true)) num.toDouble() else num.toLong()
                }
                else -> error("unexpected ${s[i]}")
            }
        }
        skipWs()
        if (s[i] == '}') return Obj(map)
        while (i < s.length) {
            skipWs()
            val key = parseString()
            skipWs()
            require(s[i] == ':')
            i++
            val value = parseValue()
            map[key] = value
            skipWs()
            when (s[i]) {
                ',' -> i++
                '}' -> {
                    i++; break
                }
                else -> error("expected comma or end")
            }
        }
        return Obj(map)
    }
}
