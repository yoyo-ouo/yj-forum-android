package top.crazying.forum.core.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 主题三态：亮色 / 暗色 / 跟随系统（不引入按小时切换）。 */
enum class YjThemeMode { Light, Dark, System }

/** 自研设计系统：不依赖 material / material3；扁平、无渐变、无高光。 */
data class YjColors(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceInput: Color,
    val primary: Color,
    val primaryPressed: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
    val divider: Color,
    val overlay: Color,
    val guildFallback: Color,
)

data class YjTypography(
    val display: TextStyle,
    val title: TextStyle,
    val headline: TextStyle,
    val subtitle: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val caption: TextStyle,
    val label: TextStyle,
    val button: TextStyle,
)

/** 期刊专用：报头、期号、标题、目录使用宋体；正文仍用系统无衬线。 */
data class YjJournalTypography(
    val masthead: TextStyle,
    val issueNo: TextStyle,
    val articleTitle: TextStyle,
    val tocTitle: TextStyle,
    val byline: TextStyle,
)

data class YjShapes(
    val card: RoundedCornerShape,
    val cardSmall: RoundedCornerShape,
    val input: RoundedCornerShape,
    val button: RoundedCornerShape,
    val sheet: RoundedCornerShape,
    val pill: RoundedCornerShape,
)

object YjSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val xxxl: Dp = 32.dp
}

object YjSizes {
    val topBarHeight: Dp = 52.dp
    val bottomBarHeight: Dp = 56.dp
    val plusButton: Dp = 44.dp
    val touchTarget: Dp = 48.dp
    val cardRadius: Dp = 18.dp
    val avatarSm: Dp = 22.dp
    val avatarMd: Dp = 38.dp
    val avatarLg: Dp = 66.dp
}

object YjMotion {
    const val pressScale = 0.97f
    val pressSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 620f)
    val settleSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    const val pageMillis = 240
    const val sheetMillis = 300
    const val toastMillis = 220
}

private val LightColors = YjColors(
    background = Color(0xFFD8E6E4),
    surface = Color(0xFFF9FBFB),
    surfaceAlt = Color(0xFFE9F1EF),
    surfaceInput = Color(0xFFEFF5F3),
    // primary/textTertiary 略微加深，保证白字与浅底小字达到 WCAG AA（4.5:1）。
    primary = Color(0xFF5A7B78),
    primaryPressed = Color(0xFF4E6C69),
    primarySoft = Color(0xFFDCE8E6),
    onPrimary = Color.White,
    textPrimary = Color(0xFF1A2423),
    textSecondary = Color(0xFF2E4659),
    textTertiary = Color(0xFF5A6E6C),
    danger = Color(0xFFB3261E),
    success = Color(0xFF1D7A52),
    warning = Color(0xFFB9770E),
    divider = Color(0x246A8C89),
    overlay = Color(0x66142423),
    guildFallback = Color(0xFF6A8C89),
)

private val DarkColors = YjColors(
    background = Color(0xFF325A64),
    surface = Color(0xFF1A2423),
    surfaceAlt = Color(0xFF22302E),
    surfaceInput = Color(0xFF24312F),
    primary = Color(0xFF84A8B9),
    primaryPressed = Color(0xFF6A8C89),
    primarySoft = Color(0xFF2B4140),
    onPrimary = Color(0xFF10201E),
    textPrimary = Color(0xFFE8EEED),
    textSecondary = Color(0xFFD8E6E4),
    textTertiary = Color(0xFF84A8B9),
    danger = Color(0xFFF2B8B5),
    success = Color(0xFF6BD3A0),
    warning = Color(0xFFF0C36A),
    divider = Color(0x2984A8B9),
    overlay = Color(0x8C000000),
    guildFallback = Color(0xFF84A8B9),
)

private val TypographyTokens = YjTypography(
    display = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.SemiBold, lineHeight = 38.sp),
    title = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, lineHeight = 30.sp),
    headline = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, lineHeight = 27.sp),
    subtitle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp),
    body = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodyStrong = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp),
    caption = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    label = TextStyle(fontSize = 11.sp, lineHeight = 15.sp),
    button = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
)

private val JournalTypographyTokens = YjJournalTypography(
    masthead = TextStyle(fontFamily = FontFamily.Serif, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 38.sp),
    issueNo = TextStyle(fontFamily = FontFamily.Serif, fontSize = 11.sp, lineHeight = 18.sp, letterSpacing = 2.sp),
    articleTitle = TextStyle(fontFamily = FontFamily.Serif, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, lineHeight = 31.sp),
    tocTitle = TextStyle(fontFamily = FontFamily.Serif, fontSize = 12.sp, lineHeight = 18.sp, letterSpacing = 3.sp),
    byline = TextStyle(fontSize = 11.sp, lineHeight = 16.sp),
)

private val ShapesTokens = YjShapes(
    card = RoundedCornerShape(18.dp),
    cardSmall = RoundedCornerShape(14.dp),
    input = RoundedCornerShape(14.dp),
    button = RoundedCornerShape(14.dp),
    sheet = RoundedCornerShape(24.dp),
    pill = RoundedCornerShape(999.dp),
)

private val LocalColors = staticCompositionLocalOf { LightColors }
private val LocalTypography = staticCompositionLocalOf { TypographyTokens }
private val LocalJournalTypography = staticCompositionLocalOf { JournalTypographyTokens }
private val LocalShapes = staticCompositionLocalOf { ShapesTokens }
private val LocalThemeMode = staticCompositionLocalOf { YjThemeMode.System }

object YjDesign {
    val colors: YjColors @Composable get() = LocalColors.current
    val typography: YjTypography @Composable get() = LocalTypography.current
    val journal: YjJournalTypography @Composable get() = LocalJournalTypography.current
    val shapes: YjShapes @Composable get() = LocalShapes.current
    val mode: YjThemeMode @Composable get() = LocalThemeMode.current
}

@Composable
fun YjTheme(
    mode: YjThemeMode = YjThemeMode.System,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        YjThemeMode.Light -> false
        YjThemeMode.Dark -> true
        YjThemeMode.System -> isSystemInDarkTheme()
    }
    CompositionLocalProvider(
        LocalColors provides if (dark) DarkColors else LightColors,
        LocalTypography provides TypographyTokens,
        LocalJournalTypography provides JournalTypographyTokens,
        LocalShapes provides ShapesTokens,
        LocalThemeMode provides mode,
        content = content,
    )
}

