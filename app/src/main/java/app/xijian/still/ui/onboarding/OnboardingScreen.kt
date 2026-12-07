package app.xijian.still.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.xijian.still.ui.components.BreathMarkCrescent
import app.xijian.still.ui.components.XijianPrimaryButton
import app.xijian.still.ui.components.XijianTextButton
import app.xijian.still.ui.theme.ThemeCatalog
import app.xijian.still.ui.theme.XijianTheme
import kotlinx.coroutines.launch

private data class Page(val title: String, val body: String)

private val pages = listOf(
    Page("欢迎来到息间", "这里没有喧哗，只有一段段属于你的时间。一切都只留在这台手机上。"),
    Page("专注，可以很简单", "一段按分钟选择的倒计时，或一次不设终点的正计时。你也可以先写下一句此刻的意图。"),
    Page("选一处光线，陪着你", "森绿是晨光、薄雾与新叶；潮蓝是海水与流动的光。之后可在设置里随时切换。"),
    Page("准备好了吗", "选好时长，也可以先写下一句意图，然后走进第一段专注。"),
)

@Composable
fun OnboardingScreen(
    onSkip: () -> Unit,
    onFinished: () -> Unit,
    selectedTheme: String,
    onTheme: (String) -> Unit,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            XijianTextButton("跳过", onSkip)
        }
        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f),
        ) { index ->
            Column(
                Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BreathMarkCrescent(88.dp, colors.primary)
                Spacer(Modifier.height(36.dp))
                Text(pages[index].title, style = typography.display, color = colors.onBackground, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Text(pages[index].body, style = typography.body, color = colors.onBackgroundMuted, textAlign = TextAlign.Center)
                if (index == 2) {
                    Spacer(Modifier.height(28.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        ThemeCatalog.forEach { opt ->
                            val swatch = opt.light
                            val on = selectedTheme == opt.id
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
                                    .background(swatch.atmosphereMid)
                                    .clickable { onTheme(opt.id) }
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(swatch.primary),
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(opt.title, style = typography.bodyStrong, color = swatch.onBackground)
                                Text(
                                    if (on) "正在使用" else opt.subtitle,
                                    style = typography.caption,
                                    color = swatch.onBackgroundMuted,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            pages.indices.forEach { i ->
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (pager.currentPage == i) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (pager.currentPage == i) colors.primary else colors.surfaceHighest),
                )
            }
        }
        val last = pager.currentPage == pages.lastIndex
        XijianPrimaryButton(
            text = if (last) "进入息间" else "下一步",
            onClick = {
                if (last) onFinished()
                else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
        )
        Spacer(Modifier.height(16.dp))
    }
}
