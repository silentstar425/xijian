package app.xijian.still.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import app.xijian.still.R

/** 资源圆体 SC：圆角黑体，标题与正文共用，读起来软一些、不那么严肃。 */
val RoundedSc: FontFamily = FontFamily(
    Font(R.font.rhr_sc_regular, FontWeight.Normal),
    Font(R.font.rhr_sc_medium, FontWeight.Medium),
)

/** Nunito：圆角拉丁/数字，用在计时。 */
val Nunito: FontFamily = FontFamily(
    Font(R.font.nunito_semibold, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_semibold, FontWeight.Normal),
)

private val tightLine = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

data class XijianType(
    val display: TextStyle,
    val title: TextStyle,
    val titleSmall: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val caption: TextStyle,
    val label: TextStyle,
    val timer: TextStyle,
    val timerSmall: TextStyle,
)

@Composable
fun rememberXijianType(): XijianType = remember {
    XijianType(
        display = TextStyle(
            fontFamily = RoundedSc,
            fontWeight = FontWeight.Normal,
            fontSize = 36.sp,
            lineHeight = 46.sp,
            letterSpacing = 0.2.sp,
        ),
        title = TextStyle(
            fontFamily = RoundedSc,
            fontWeight = FontWeight.Medium,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            letterSpacing = 0.15.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = RoundedSc,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            lineHeight = 26.sp,
        ),
        body = TextStyle(
            fontFamily = RoundedSc,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 24.sp,
        ),
        bodyStrong = TextStyle(
            fontFamily = RoundedSc,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 24.sp,
        ),
        caption = TextStyle(
            fontFamily = RoundedSc,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.15.sp,
        ),
        label = TextStyle(
            fontFamily = RoundedSc,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.4.sp,
        ),
        timer = TextStyle(
            fontFamily = Nunito,
            fontWeight = FontWeight.SemiBold,
            fontSize = 72.sp,
            lineHeight = 80.sp,
            letterSpacing = (-0.5).sp,
            lineHeightStyle = tightLine,
        ),
        timerSmall = TextStyle(
            fontFamily = Nunito,
            fontWeight = FontWeight.SemiBold,
            fontSize = 56.sp,
            lineHeight = 64.sp,
            letterSpacing = (-0.3).sp,
            lineHeightStyle = tightLine,
        ),
    )
}

val LocalXijianType = androidx.compose.runtime.staticCompositionLocalOf {
    XijianType(
        display = TextStyle.Default,
        title = TextStyle.Default,
        titleSmall = TextStyle.Default,
        body = TextStyle.Default,
        bodyStrong = TextStyle.Default,
        caption = TextStyle.Default,
        label = TextStyle.Default,
        timer = TextStyle.Default,
        timerSmall = TextStyle.Default,
    )
}
