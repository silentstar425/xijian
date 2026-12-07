package app.xijian.still.ui.settings

import android.content.res.AssetManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.xijian.still.ui.components.GlyphClose
import app.xijian.still.ui.theme.XijianTheme

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val context = LocalContext.current
    val text = remember {
        buildString {
            appendLine("息间完全离线运行。字体、插画与声音均打包在应用内，运行时不会访问网络。")
            appendLine()
            appendLine("—— 字体 ——")
            appendLine()
            appendLine("标题与中文界面使用「资源圆体」（Resource Han Rounded SC，Cyano Hao，源自 Source Han Sans），SIL Open Font License 1.1。")
            appendLine()
            append(readAsset(context.assets, "licenses/OFL-ResourceHanRounded.txt"))
            appendLine()
            appendLine()
            appendLine("计时数字使用 Nunito（Vernon Adams 等），SIL Open Font License 1.1。")
            appendLine()
            append(readAsset(context.assets, "licenses/OFL-Nunito.txt"))
            appendLine()
            appendLine("—— 声音与图形 ——")
            appendLine()
            append(readAsset(context.assets, "licenses/AUDIO-LICENSE.txt"))
            appendLine()
            appendLine("应用图标、界面插画与动效由息间原作，可随本应用一并由你本地使用。")
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceHigh)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { GlyphClose(colors.onBackground) }
            Spacer(Modifier.size(12.dp))
            Text("关于与许可", style = typography.title, color = colors.onBackground)
        }
        Text(
            text = text,
            style = typography.caption,
            color = colors.onBackgroundMuted,
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 32.dp),
        )
    }
}

private fun readAsset(assets: AssetManager, path: String): String =
    runCatching { assets.open(path).bufferedReader().use { it.readText() } }.getOrElse { "（未能读取 $path）" }
