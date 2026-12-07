package app.xijian.still.domain

import app.xijian.still.R

data class AmbientTrack(
    val id: String,
    val title: String,
    val rawRes: Int,
    val categoryId: String,
)

data class AmbientCategory(
    val id: String,
    val title: String,
    val tracks: List<AmbientTrack>,
    val defaultTrackId: String,
)

object AmbientCatalog {
    val categories: List<AmbientCategory> = listOf(
        cat("rain", "雨声", "rain_window",
            t("rain_window", "窗上细雨", R.raw.amb_rain_window),
            t("rain_thunder", "远雷阵雨", R.raw.amb_rain_thunder),
            t("rain_tent", "帐篷雨声", R.raw.amb_rain_tent),
            t("rain_uetersen", "夏雨雷声", R.raw.amb_rain_uetersen),
            t("rain_glenshaw", "林间大雨", R.raw.amb_rain_glenshaw),
            t("storm_city", "城里远雷", R.raw.amb_storm_city),
        ),
        cat("cafe", "咖啡馆", "cafe_room",
            t("cafe_room", "店里低语", R.raw.amb_cafe_room),
        ),
        cat("forest", "林间", "forest_costa",
            t("forest_costa", "林间风鸟", R.raw.amb_forest_costa),
            t("forest_birds", "混交林鸟鸣", R.raw.amb_forest_birds),
            t("forest_dobroide", "林中午后", R.raw.amb_forest_dobroide),
        ),
        cat("stream", "溪流", "stream_close",
            t("stream_close", "近处溪流", R.raw.amb_stream_close),
        ),
        cat("ocean", "海浪", "ocean_tropical",
            t("ocean_tropical", "热带海滩", R.raw.amb_ocean_tropical),
        ),
        cat("fire", "壁炉", "fire_camp",
            t("fire_camp", "营火", R.raw.amb_fire_camp),
        ),
        cat("wind", "风声", "wind_pine",
            t("wind_pine", "松林劲风", R.raw.amb_wind_pine),
        ),
        cat("fan", "风扇", "fan_ac",
            t("fan_ac", "户外空调", R.raw.amb_fan_ac),
        ),
        cat("insects", "夜虫", "insects_crickets",
            t("insects_crickets", "虫鸣合唱", R.raw.amb_insects_crickets),
        ),
        cat("train", "列车与车流", "train_ride",
            t("train_ride", "列车行程", R.raw.amb_train_ride),
            t("train_car", "车厢里", R.raw.amb_train_car),
            t("traffic_sunday", "周日街声", R.raw.amb_traffic_sunday),
            t("traffic_sunday2", "午后街声", R.raw.amb_traffic_sunday2),
        ),
        cat("library", "图书馆", "library_delft",
            t("library_delft", "阅览室", R.raw.amb_library_delft),
        ),
        cat("waterfall", "瀑布", "waterfall_gully",
            t("waterfall_gully", "谷中瀑布", R.raw.amb_waterfall_gully),
            t("waterfall_pacchacc", "帕查瀑布", R.raw.amb_waterfall_pacchacc),
        ),
        cat("birds", "鸟鸣", "birds_bourne",
            t("birds_bourne", "林雨鸟鸣", R.raw.amb_birds_bourne),
        ),
    )

    val tracks: List<AmbientTrack> = categories.flatMap { it.tracks }

    val tracksById: Map<String, AmbientTrack> = tracks.associateBy { it.id }

    val categoriesById: Map<String, AmbientCategory> = categories.associateBy { it.id }

    fun migrateLegacyId(id: String): String = when (id) {
        "rain", "rain_steady", "rain_light", "rain_window" -> "rain_window"
        "rain_heavy", "rain_thunder" -> "rain_thunder"
        "cafe", "cafe_murmur", "cafe_cups", "cafe_corner", "cafe_room" -> "cafe_room"
        "forest", "forest_deep", "forest_morning", "forest_leaves", "forest_costa" -> "forest_costa"
        "forest_birds" -> "forest_birds"
        "stream", "stream_brook", "stream_shallow", "stream_pebbles", "stream_close" -> "stream_close"
        "ocean_gentle", "ocean_shore", "ocean_swell", "ocean_tropical" -> "ocean_tropical"
        "fire_embers", "fire_steady", "fire_crackling", "fire_camp" -> "fire_camp"
        "wind", "wind_night", "wind_window", "wind_trees", "wind_pine",
        "blizzard_light", "blizzard_window" -> "wind_pine"
        "white", "noise_white_soft", "noise_white_bright", "noise_white_full",
        "pink", "noise_pink_soft", "noise_pink_warm", "noise_pink_deep",
        "brown", "noise_brown_soft", "noise_brown_deep", "noise_brown_rumble",
        "noise_blue", "fan_desk", "fan_air", "fan_ac" -> "fan_ac"
        "insects_soft", "insects_summer", "insects_field", "insects_crickets" -> "insects_crickets"
        "train_track", "train_ride" -> "train_ride"
        "train_carriage", "train_car" -> "train_car"
        "traffic_distant", "traffic_sunday" -> "traffic_sunday"
        "room_quiet", "library_reading", "library_pages", "library_delft" -> "library_delft"
        "waterfall_far", "waterfall_near", "waterfall_curtain", "waterfall_gully" -> "waterfall_gully"
        "birds_distant", "birds_dawn", "birds_sparse", "birds_bourne" -> "birds_bourne"
        else -> id
    }

    fun categoryVolume(volumes: Map<String, Float>, category: AmbientCategory): Float {
        return category.tracks.maxOfOrNull { volumes[it.id] ?: 0f } ?: 0f
    }

    fun selectedTrackId(volumes: Map<String, Float>, picks: Map<String, String>, category: AmbientCategory): String {
        val picked = picks[category.id]?.let { migrateLegacyId(it) }
        if (picked != null && category.tracks.any { it.id == picked }) return picked
        val sounding = category.tracks.firstOrNull { (volumes[it.id] ?: 0f) > 0.01f }
        return sounding?.id ?: category.defaultTrackId
    }

    private fun t(id: String, title: String, raw: Int) = AmbientTrack(id, title, raw, "")

    private fun cat(id: String, title: String, defaultId: String, vararg rawTracks: AmbientTrack) =
        AmbientCategory(
            id = id,
            title = title,
            defaultTrackId = defaultId,
            tracks = rawTracks.map { it.copy(categoryId = id) },
        )
}
