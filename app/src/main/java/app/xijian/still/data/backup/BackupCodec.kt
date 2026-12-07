package app.xijian.still.data.backup

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Encode / decode / checksum for 息间 backup files.
 * Checksum is SHA-256 of a stable, key-sorted JSON encoding of [BackupPayload] only.
 */
object BackupCodec {

    fun encode(document: BackupDocument): String {
        val root = JSONObject()
        root.put("format", document.format)
        root.put("version", document.version)
        root.put("exportedAt", document.exportedAt)
        root.put("app", document.app)
        root.put("package", document.packageName)
        root.put("payload", payloadToJson(document.payload))
        root.put("checksum", document.checksum)
        return root.toString(2)
    }

    fun decode(text: String): BackupDocument {
        val root = JSONObject(text)
        val format = root.optString("format", "")
        if (format != BackupDocument.FORMAT) {
            throw BackupFormatException("不是息间备份文件（format 应为 ${BackupDocument.FORMAT}）。")
        }
        val version = root.optInt("version", -1)
        if (version < 1) {
            throw BackupFormatException("备份版本无法识别。")
        }
        if (version > BackupDocument.VERSION) {
            throw BackupFormatException("这份备份来自更新的息间，请先升级应用后再导入。")
        }
        val payloadObj = root.optJSONObject("payload")
            ?: throw BackupFormatException("备份缺少 payload。")
        val payload = payloadFromJson(payloadObj)
        val checksum = root.optString("checksum", "")
        val expected = checksumOf(payload)
        if (checksum.isBlank() || !checksum.equals(expected, ignoreCase = true)) {
            throw BackupFormatException("备份校验失败，文件可能已损坏或不完整。")
        }
        return BackupDocument(
            format = format,
            version = version,
            exportedAt = root.optString("exportedAt", ""),
            app = root.optString("app", BackupDocument.APP_NAME),
            packageName = root.optString("package", BackupDocument.PACKAGE_ID),
            payload = payload,
            checksum = checksum.lowercase(),
        )
    }

    fun checksumOf(payload: BackupPayload): String {
        val bytes = canonicalPayload(payload).toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun withChecksum(exportedAt: String, payload: BackupPayload): BackupDocument =
        BackupDocument(
            exportedAt = exportedAt,
            payload = payload,
            checksum = checksumOf(payload),
        )

    fun summarize(payload: BackupPayload): BackupExportSummary {
        val focus = payload.sessions.filter {
            it.phase == "WORK" || it.phase == "CUSTOM" || it.phase == "COUNT_UP"
        }
        return BackupExportSummary(
            sessionCount = payload.sessions.size,
            taskCount = payload.tasks.size,
            unlockCount = payload.unlocks.size,
            focusMillis = focus.sumOf { it.durationMillis.coerceAtLeast(0L) },
            earliestStartedAt = payload.sessions.minOfOrNull { it.startedAt },
            latestStartedAt = payload.sessions.maxOfOrNull { it.startedAt },
        )
    }

    fun previewOf(document: BackupDocument): BackupPreview {
        val s = summarize(document.payload)
        return BackupPreview(
            document = document,
            sessionCount = s.sessionCount,
            taskCount = s.taskCount,
            unlockCount = s.unlockCount,
            focusMillis = s.focusMillis,
            earliestStartedAt = s.earliestStartedAt,
            latestStartedAt = s.latestStartedAt,
        )
    }

    /** Stable UTF-8 JSON of payload with recursively sorted object keys. */
    fun canonicalPayload(payload: BackupPayload): String =
        canonicalize(payloadToJson(payload))

    private fun payloadToJson(payload: BackupPayload): JSONObject {
        val o = JSONObject()
        val sessions = JSONArray()
        payload.sessions.forEach { s ->
            sessions.put(
                JSONObject()
                    .put("startedAt", s.startedAt)
                    .put("endedAt", s.endedAt)
                    .put("durationMillis", s.durationMillis)
                    .put("plannedMillis", s.plannedMillis)
                    .put("phase", s.phase)
                    .put("mode", s.mode)
                    .put("completed", s.completed)
                    .put("taskRef", s.taskRef ?: JSONObject.NULL)
                    .put("intention", s.intention ?: JSONObject.NULL)
                    .put("note", s.note ?: JSONObject.NULL),
            )
        }
        val tasks = JSONArray()
        payload.tasks.forEach { t ->
            tasks.put(
                JSONObject()
                    .put("ref", t.ref)
                    .put("title", t.title)
                    .put("tag", t.tag)
                    .put("estimatedSessions", t.estimatedSessions)
                    .put("completedSessions", t.completedSessions)
                    .put("focusMillis", t.focusMillis)
                    .put("isDone", t.isDone)
                    .put("createdAt", t.createdAt)
                    .put("completedAt", t.completedAt ?: JSONObject.NULL)
                    .put("archived", t.archived),
            )
        }
        val unlocks = JSONArray()
        payload.unlocks.forEach { u ->
            unlocks.put(
                JSONObject()
                    .put("key", u.key)
                    .put("unlockedAt", u.unlockedAt),
            )
        }
        o.put("sessions", sessions)
        o.put("tasks", tasks)
        o.put("unlocks", unlocks)
        o.put("preferences", preferencesToJson(payload.preferences))
        return o
    }

    private fun preferencesToJson(p: BackupPreferences): JSONObject {
        val vols = JSONObject()
        p.ambientVolumes.toSortedMap().forEach { (k, v) -> vols.put(k, v.toDouble()) }
        val picks = JSONObject()
        p.ambientPicks.toSortedMap().forEach { (k, v) -> picks.put(k, v) }
        val presets = JSONArray()
        p.presets.forEach { presets.put(it) }
        return JSONObject()
            .put("workMinutes", p.workMinutes)
            .put("shortBreakMinutes", p.shortBreakMinutes)
            .put("longBreakMinutes", p.longBreakMinutes)
            .put("sessionsUntilLongBreak", p.sessionsUntilLongBreak)
            .put("autoStartNext", p.autoStartNext)
            .put("soundEnabled", p.soundEnabled)
            .put("hapticEnabled", p.hapticEnabled)
            .put("chimeEnabled", p.chimeEnabled)
            .put("themeId", p.themeId)
            .put("darkMode", p.darkMode)
            .put("reduceMotion", p.reduceMotion)
            .put("dailyGoalMinutes", p.dailyGoalMinutes)
            .put("timerStyle", p.timerStyle)
            .put("onboardingComplete", p.onboardingComplete)
            .put("breathingEnabled", p.breathingEnabled)
            .put("presets", presets)
            .put("customMinutes", p.customMinutes)
            .put("ambientVolumes", vols)
            .put("ambientPicks", picks)
            .put("lastMode", p.lastMode)
            .put("bestStreak", p.bestStreak)
    }

    private fun payloadFromJson(o: JSONObject): BackupPayload {
        val sessions = mutableListOf<BackupSession>()
        val sessionsArr = o.optJSONArray("sessions") ?: JSONArray()
        for (i in 0 until sessionsArr.length()) {
            val s = sessionsArr.getJSONObject(i)
            sessions += BackupSession(
                startedAt = s.getLong("startedAt"),
                endedAt = s.getLong("endedAt"),
                durationMillis = s.getLong("durationMillis"),
                plannedMillis = s.getLong("plannedMillis"),
                phase = s.getString("phase"),
                mode = s.getString("mode"),
                completed = s.getBoolean("completed"),
                taskRef = if (s.isNull("taskRef")) null else s.getLong("taskRef"),
                intention = if (s.isNull("intention")) null else s.getString("intention"),
                note = if (s.isNull("note")) null else s.getString("note"),
            )
        }
        val tasks = mutableListOf<BackupTask>()
        val tasksArr = o.optJSONArray("tasks") ?: JSONArray()
        for (i in 0 until tasksArr.length()) {
            val t = tasksArr.getJSONObject(i)
            tasks += BackupTask(
                ref = t.getLong("ref"),
                title = t.getString("title"),
                tag = t.getString("tag"),
                estimatedSessions = t.getInt("estimatedSessions"),
                completedSessions = t.getInt("completedSessions"),
                focusMillis = t.getLong("focusMillis"),
                isDone = t.getBoolean("isDone"),
                createdAt = t.getLong("createdAt"),
                completedAt = if (t.isNull("completedAt")) null else t.getLong("completedAt"),
                archived = t.optBoolean("archived", false),
            )
        }
        val unlocks = mutableListOf<BackupUnlock>()
        val unlocksArr = o.optJSONArray("unlocks") ?: JSONArray()
        for (i in 0 until unlocksArr.length()) {
            val u = unlocksArr.getJSONObject(i)
            unlocks += BackupUnlock(
                key = u.getString("key"),
                unlockedAt = u.getLong("unlockedAt"),
            )
        }
        val prefsObj = o.optJSONObject("preferences")
            ?: throw BackupFormatException("备份缺少 preferences。")
        return BackupPayload(
            sessions = sessions,
            tasks = tasks,
            unlocks = unlocks,
            preferences = preferencesFromJson(prefsObj),
        )
    }

    private fun preferencesFromJson(o: JSONObject): BackupPreferences {
        val presetsArr = o.optJSONArray("presets") ?: JSONArray()
        val presets = buildList {
            for (i in 0 until presetsArr.length()) add(presetsArr.getInt(i))
        }
        val volsObj = o.optJSONObject("ambientVolumes") ?: JSONObject()
        val vols = mutableMapOf<String, Float>()
        volsObj.keys().forEach { key ->
            vols[key] = volsObj.getDouble(key).toFloat()
        }
        val picksObj = o.optJSONObject("ambientPicks") ?: JSONObject()
        val picks = mutableMapOf<String, String>()
        picksObj.keys().forEach { key ->
            picks[key] = picksObj.getString(key)
        }
        return BackupPreferences(
            workMinutes = o.optInt("workMinutes", 25),
            shortBreakMinutes = o.optInt("shortBreakMinutes", 5),
            longBreakMinutes = o.optInt("longBreakMinutes", 15),
            sessionsUntilLongBreak = o.optInt("sessionsUntilLongBreak", 4),
            autoStartNext = o.optBoolean("autoStartNext", false),
            soundEnabled = o.optBoolean("soundEnabled", true),
            hapticEnabled = o.optBoolean("hapticEnabled", true),
            chimeEnabled = o.optBoolean("chimeEnabled", true),
            themeId = o.optString("themeId", "grove"),
            darkMode = o.optString("darkMode", "light"),
            reduceMotion = o.optBoolean("reduceMotion", false),
            dailyGoalMinutes = o.optInt("dailyGoalMinutes", 120),
            timerStyle = o.optString("timerStyle", "ring"),
            onboardingComplete = o.optBoolean("onboardingComplete", false),
            breathingEnabled = o.optBoolean("breathingEnabled", false),
            presets = presets.ifEmpty { listOf(15, 25, 45, 60, 90) },
            customMinutes = o.optInt("customMinutes", 25).coerceIn(5, 120),
            ambientVolumes = vols,
            ambientPicks = picks,
            lastMode = o.optString("lastMode", "CUSTOM"),
            bestStreak = o.optInt("bestStreak", 0),
        )
    }

    private fun canonicalize(value: Any?): String = when (value) {
        null, JSONObject.NULL -> "null"
        is JSONObject -> {
            val keys = sortedKeys(value)
            buildString {
                append('{')
                keys.forEachIndexed { index, key ->
                    if (index > 0) append(',')
                    append(JSONObject.quote(key))
                    append(':')
                    append(canonicalize(value.get(key)))
                }
                append('}')
            }
        }
        is JSONArray -> {
            buildString {
                append('[')
                for (i in 0 until value.length()) {
                    if (i > 0) append(',')
                    append(canonicalize(value.get(i)))
                }
                append(']')
            }
        }
        is Number -> {
            val d = value.toDouble()
            if (d % 1.0 == 0.0 && d in Long.MIN_VALUE.toDouble()..Long.MAX_VALUE.toDouble()) {
                d.toLong().toString()
            } else {
                // Avoid scientific notation quirks; JSONObject number string is fine for floats.
                value.toString()
            }
        }
        is Boolean -> value.toString()
        is String -> JSONObject.quote(value)
        else -> JSONObject.quote(value.toString())
    }

    private fun sortedKeys(o: JSONObject): List<String> {
        val keys = mutableListOf<String>()
        val it = o.keys()
        while (it.hasNext()) keys += it.next()
        return keys.sorted()
    }
}

class BackupFormatException(message: String) : Exception(message)
