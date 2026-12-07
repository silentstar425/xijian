package app.xijian.still.domain

import android.content.Context
import android.media.MediaPlayer
import app.xijian.still.R
import app.xijian.still.data.prefs.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AmbientController(
    context: Context,
    private val settings: SettingsRepository,
) {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val bank = AmbientBank(app)

    private val _volumes = MutableStateFlow<Map<String, Float>>(emptyMap())
    val volumes: StateFlow<Map<String, Float>> = _volumes.asStateFlow()

    private val _picks = MutableStateFlow<Map<String, String>>(emptyMap())
    val picks: StateFlow<Map<String, String>> = _picks.asStateFlow()

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    val anyAudible: Boolean
        get() = _volumes.value.values.any { it > 0.01f }

    init {
        scope.launch {
            settings.settings.collectLatest { s ->
                _volumes.value = s.ambientVolumes
                _picks.value = s.ambientPicks
                if (_playing.value) applyAll()
            }
        }
    }

    fun setVolume(id: String, volume: Float) {
        // id may be a track or a category
        val trackId = resolveTrackId(id)
        val v = volume.coerceIn(0f, 1f)
        val cat = AmbientCatalog.tracksById[trackId]?.categoryId
        val next = _volumes.value.toMutableMap()
        if (cat != null) {
            AmbientCatalog.categoriesById[cat]?.tracks?.forEach { next.remove(it.id) }
        }
        if (v <= 0.01f) next.remove(trackId) else next[trackId] = v
        val picks = _picks.value.toMutableMap()
        if (cat != null) picks[cat] = trackId
        _volumes.value = next
        _picks.value = picks
        scope.launch {
            settings.update { it.copy(ambientVolumes = next, ambientPicks = picks) }
        }
        if (_playing.value) applyAll()
    }

    fun pickTrack(trackId: String) {
        val track = AmbientCatalog.tracksById[trackId] ?: return
        val cat = AmbientCatalog.categoriesById[track.categoryId] ?: return
        val vols = _volumes.value.toMutableMap()
        val currentVol = cat.tracks.maxOfOrNull { vols[it.id] ?: 0f } ?: 0f
        cat.tracks.forEach { vols.remove(it.id) }
        if (currentVol > 0.01f) vols[trackId] = currentVol
        val picks = _picks.value.toMutableMap()
        picks[cat.id] = trackId
        _volumes.value = vols
        _picks.value = picks
        scope.launch {
            settings.update { it.copy(ambientVolumes = vols, ambientPicks = picks) }
        }
        if (_playing.value) applyAll()
    }

    fun start() {
        _playing.value = anyAudible
        applyAll()
    }

    fun stop() {
        bank.stopAll()
        _playing.value = false
    }

    fun release() {
        stop()
        bank.release()
    }

    private fun resolveTrackId(id: String): String {
        val migrated = AmbientCatalog.migrateLegacyId(id)
        if (migrated in AmbientCatalog.tracksById) return migrated
        val cat = AmbientCatalog.categoriesById[id] ?: return migrated
        return AmbientCatalog.selectedTrackId(_volumes.value, _picks.value, cat)
    }

    private fun applyAll() {
        val play = _playing.value
        val vols = _volumes.value
        val active = vols.filter { it.value > 0.01f }
        // release anything no longer needed
        AmbientCatalog.tracks.forEach { track ->
            val vol = active[track.id] ?: 0f
            bank.set(track.id, track.rawRes, vol, play && vol > 0.01f)
        }
        _playing.value = play && anyAudible
    }
}

class ChimePlayer(context: Context) {
    private val app = context.applicationContext

    fun playEnd() = play(R.raw.chime_end)

    private fun play(res: Int) {
        try {
            val p = MediaPlayer.create(app, res) ?: return
            p.setOnCompletionListener { runCatching { it.release() } }
            p.setOnErrorListener { mp, _, _ ->
                runCatching { mp.release() }
                true
            }
            p.start()
        } catch (_: Exception) {
        }
    }
}
