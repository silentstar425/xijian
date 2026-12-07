package app.xijian.still.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.xijianStore: DataStore<Preferences> by preferencesDataStore(name = "xijian_settings")

data class AppSettings(
    val workMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val sessionsUntilLongBreak: Int = 4,
    val autoStartNext: Boolean = false,
    val soundEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val chimeEnabled: Boolean = true,
    val themeId: String = "grove",
    val darkMode: String = "light",
    val reduceMotion: Boolean = false,
    val dailyGoalMinutes: Int = 120,
    val timerStyle: String = "ring",
    val onboardingComplete: Boolean = false,
    val breathingEnabled: Boolean = false,
    val presets: List<Int> = listOf(15, 25, 45, 60, 90),
    val customMinutes: Int = 25,
    val ambientVolumes: Map<String, Float> = emptyMap(),
    val ambientPicks: Map<String, String> = emptyMap(),
    val lastMode: String = "CUSTOM",
    val bestStreak: Int = 0,
)

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.xijianStore

    val settings: Flow<AppSettings> = store.data.map { it.toSettings() }.distinctUntilChanged()

    suspend fun current(): AppSettings = store.data.map { it.toSettings() }.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { prefs ->
            val next = transform(prefs.toSettings())
            prefs.writeSettings(next)
        }
    }

    suspend fun setTimerSnapshot(json: String?) {
        store.edit { prefs ->
            if (json.isNullOrBlank()) prefs.remove(Keys.TIMER) else prefs[Keys.TIMER] = json
        }
    }

    val timerSnapshot: Flow<String?> = store.data.map { it[Keys.TIMER] }

    suspend fun readTimerSnapshot(): String? = store.data.map { it[Keys.TIMER] }.first()
}

internal object Keys {
    val WORK = intPreferencesKey("work_min")
    val SHORT = intPreferencesKey("short_min")
    val LONG = intPreferencesKey("long_min")
    val UNTIL = intPreferencesKey("until_long")
    val AUTO = booleanPreferencesKey("auto_start")
    val SOUND = booleanPreferencesKey("sound")
    val HAPTIC = booleanPreferencesKey("haptic")
    val CHIME = booleanPreferencesKey("chime")
    val THEME = stringPreferencesKey("theme")
    val DARK = stringPreferencesKey("dark")
    val GOAL = intPreferencesKey("goal_min")
    val STYLE = stringPreferencesKey("timer_style")
    val ONBOARD = booleanPreferencesKey("onboard")
    val BREATH = booleanPreferencesKey("breath")
    val PRESETS = stringPreferencesKey("presets")
    val CUSTOM = intPreferencesKey("custom_min")
    val AMBIENT = stringPreferencesKey("ambient")
    val AMBIENT_PICKS = stringPreferencesKey("ambient_picks")
    val MODE = stringPreferencesKey("last_mode")
    val BEST = intPreferencesKey("best_streak")
    val TIMER = stringPreferencesKey("timer_snapshot")
    val REDUCE = booleanPreferencesKey("reduce_motion")
}

private fun Preferences.toSettings(): AppSettings {
    val presets = this[Keys.PRESETS]?.split(",")
        ?.mapNotNull { it.trim().toIntOrNull() }
        ?.filter { it in 5..120 }
        ?: listOf(15, 25, 45, 60, 90)
    val ambient = this[Keys.AMBIENT].orEmpty()
        .split(",")
        .mapNotNull { part ->
            val bits = part.split(":")
            if (bits.size != 2) return@mapNotNull null
            val vol = bits[1].toFloatOrNull() ?: return@mapNotNull null
            val id = app.xijian.still.domain.AmbientCatalog.migrateLegacyId(bits[0])
            id to vol
        }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, vols) -> vols.maxOrNull() ?: 0f }
    val picks = this[Keys.AMBIENT_PICKS].orEmpty()
        .split(",")
        .mapNotNull { part ->
            val bits = part.split(":")
            if (bits.size != 2) return@mapNotNull null
            bits[0] to app.xijian.still.domain.AmbientCatalog.migrateLegacyId(bits[1])
        }
        .toMap()
    return AppSettings(
        workMinutes = this[Keys.WORK] ?: 25,
        shortBreakMinutes = this[Keys.SHORT] ?: 5,
        longBreakMinutes = this[Keys.LONG] ?: 15,
        sessionsUntilLongBreak = this[Keys.UNTIL] ?: 4,
        autoStartNext = this[Keys.AUTO] ?: false,
        soundEnabled = this[Keys.SOUND] ?: true,
        hapticEnabled = this[Keys.HAPTIC] ?: true,
        chimeEnabled = this[Keys.CHIME] ?: true,
        themeId = app.xijian.still.ui.theme.migrateThemeId(this[Keys.THEME]),
        darkMode = run {
            val rawTheme = this[Keys.THEME]
            val stored = this[Keys.DARK]
            when {
                stored == "dark" || stored == "light" -> stored
                rawTheme == null || rawTheme !in setOf("grove", "tide") -> "light"
                else -> stored ?: "light"
            }
        },
        reduceMotion = this[Keys.REDUCE] ?: false,
        dailyGoalMinutes = this[Keys.GOAL] ?: 120,
        timerStyle = this[Keys.STYLE] ?: "ring",
        onboardingComplete = this[Keys.ONBOARD] ?: false,
        breathingEnabled = this[Keys.BREATH] ?: false,
        presets = presets.ifEmpty { listOf(15, 25, 45, 60, 90) },
        customMinutes = (this[Keys.CUSTOM] ?: 25).coerceIn(5, 120),
        ambientVolumes = ambient,
        ambientPicks = picks,
        lastMode = app.xijian.still.domain.migrateFocusMode(this[Keys.MODE]).name,
        bestStreak = this[Keys.BEST] ?: 0,
    )
}

private fun MutablePreferences.writeSettings(s: AppSettings) {
    this[Keys.WORK] = s.workMinutes
    this[Keys.SHORT] = s.shortBreakMinutes
    this[Keys.LONG] = s.longBreakMinutes
    this[Keys.UNTIL] = s.sessionsUntilLongBreak
    this[Keys.AUTO] = s.autoStartNext
    this[Keys.SOUND] = s.soundEnabled
    this[Keys.HAPTIC] = s.hapticEnabled
    this[Keys.CHIME] = s.chimeEnabled
    this[Keys.THEME] = s.themeId
    this[Keys.DARK] = s.darkMode
    this[Keys.GOAL] = s.dailyGoalMinutes
    this[Keys.STYLE] = s.timerStyle
    this[Keys.ONBOARD] = s.onboardingComplete
    this[Keys.BREATH] = s.breathingEnabled
    this[Keys.PRESETS] = s.presets.joinToString(",")
    this[Keys.CUSTOM] = s.customMinutes
    this[Keys.AMBIENT] = s.ambientVolumes.entries.joinToString(",") { "${it.key}:${it.value}" }
    this[Keys.AMBIENT_PICKS] = s.ambientPicks.entries.joinToString(",") { "${it.key}:${it.value}" }
    this[Keys.MODE] = s.lastMode
    this[Keys.BEST] = s.bestStreak
    this[Keys.REDUCE] = s.reduceMotion
}
