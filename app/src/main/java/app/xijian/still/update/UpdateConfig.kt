package app.xijian.still.update

import app.xijian.still.BuildConfig

/**
 * Single place to change the update manifest base.
 * Production default points at GitHub Releases latest assets.
 */
object UpdateConfig {
    val manifestUrl: String
        get() = overrideManifestUrl ?: BuildConfig.UPDATE_MANIFEST_URL

    /** Test-only override; null in production. */
    @Volatile
    var overrideManifestUrl: String? = null
}
