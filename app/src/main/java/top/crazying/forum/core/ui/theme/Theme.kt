package top.crazying.forum.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 自研设计系统：不依赖 material / material3。 */
data class YjColors(
    val background: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val primary: Color,
    val primaryPressed: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val danger: Color,
    val divider: Color,
)

data class YjTypography(
    val title: TextStyle,
    val subtitle: TextStyle,
    val body: TextStyle,
    val caption: TextStyle,
    val button: TextStyle,
)

data class YjShapes(
    val card: RoundedCornerShape,
    val button: RoundedCornerShape,
    val pill: RoundedCornerShape,
)

private val LightYjColors = YjColors(
    background = Color(0xFFF4F7F6),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFEDF3F1),
    primary = Color(0xFF557C79),
    primaryPressed = Color(0xFF457875),
    primarySoft = Color(0xFFE3EDEB),
    onPrimary = Color.White,
    textPrimary = Color(0xFF1A2423),
    textSecondary = Color(0xFF5A7573),
    danger = Color(0xFFB3261E),
    divider = Color(0xFFE2E9E7),
)

private val DarkYjColors = YjColors(
    background = Color(0xFF101414),
    surface = Color(0xFF161B1B),
    surfaceMuted = Color(0xFF1E2525),
    primary = Color(0xFF9FC9C5),
    primaryPressed = Color(0xFF7FB2AD),
    primarySoft = Color(0xFF20302E),
    onPrimary = Color(0xFF10201E),
    textPrimary = Color(0xFFE8EEED),
    textSecondary = Color(0xFFB4CCD3),
    danger = Color(0xFFF2B8B5),
    divider = Color(0xFF2A3232),
)

private val YjTypographyTokens = YjTypography(
    title = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp),
    subtitle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    body = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    caption = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    button = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
)

private val YjShapesTokens = YjShapes(
    card = RoundedCornerShape(16.dp),
    button = RoundedCornerShape(12.dp),
    pill = RoundedCornerShape(999.dp),
)

private val LocalYjColors = staticCompositionLocalOf { LightYjColors }
private val LocalYjTypography = staticCompositionLocalOf { YjTypographyTokens }
private val LocalYjShapes = staticCompositionLocalOf { YjShapesTokens }

object YjDesign {
    val colors: YjColors @Composable get() = LocalYjColors.current
    val typography: YjTypography @Composable get() = LocalYjTypography.current
    val shapes: YjShapes @Composable get() = LocalYjShapes.current
}

@Composable
fun YjTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalYjColors provides if (darkTheme) DarkYjColors else LightYjColors,
        LocalYjTypography provides YjTypographyTokens,
        LocalYjShapes provides YjShapesTokens,
        content = content,
    )
}
