package app.xijian.still.update

data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val changelog: String? = null,
)

sealed class UpdateCheckResult {
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : UpdateCheckResult()
    data class Available(
        val manifest: UpdateManifest,
        val currentVersionName: String,
        val currentVersionCode: Int,
    ) : UpdateCheckResult()
    data class Failed(val reason: UpdateFailure) : UpdateCheckResult()
}

enum class UpdateFailure {
    NoNetwork,
    BadManifest,
    Unreachable,
    BadChecksum,
    DownloadFailed,
    InstallCancelled,
    NeedUnknownAppPermission,
    Unknown,
}

data class DownloadedApk(
    val file: java.io.File,
    val sha256: String,
    val manifest: UpdateManifest,
)
