package app.xijian.still.update

object UpdateMessages {
    fun failureTitle(f: UpdateFailure): String = when (f) {
        UpdateFailure.NoNetwork -> "没有网络"
        UpdateFailure.BadManifest -> "更新信息无法阅读"
        UpdateFailure.Unreachable -> "暂时连不上更新地址"
        UpdateFailure.BadChecksum -> "安装包校验失败"
        UpdateFailure.DownloadFailed -> "下载没有完成"
        UpdateFailure.InstallCancelled -> "安装已取消"
        UpdateFailure.NeedUnknownAppPermission -> "需要允许安装"
        UpdateFailure.Unknown -> "检查更新时出了问题"
    }

    fun failureBody(f: UpdateFailure): String = when (f) {
        UpdateFailure.NoNetwork -> "请先连上网络，再点一次检查更新。息间平时仍可离线使用。"
        UpdateFailure.BadManifest -> "服务器返回的版本说明不完整或格式不对，没有安装任何文件。"
        UpdateFailure.Unreachable -> "更新地址暂时无法访问。稍后再试，或确认托管的 Releases 是否已发布。"
        UpdateFailure.BadChecksum -> "下载到的文件与发布说明不一致，已丢弃，不会安装。"
        UpdateFailure.DownloadFailed -> "安装包没有下完。请检查网络后重试。"
        UpdateFailure.InstallCancelled -> "你取消了系统安装，或安装未完成。需要时再检查一次即可。"
        UpdateFailure.NeedUnknownAppPermission -> "系统需要你允许「息间」安装未知应用，才能覆盖安装更新。打开设置开关后，再回来继续。"
        UpdateFailure.Unknown -> "请稍后再试。若连续失败，可以把情况告诉维护者。"
    }
}
