package top.crazying.forum.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.theme.YjDesign

/** 自绘线性图标；不引入 material-icons，保持依赖轻量。 */
enum class YjIconType {
    Search, Mail, Back, Menu, Plus, Post, Guild, Journal, Profile, Dots,
    Eye, Like, Comment, Flag, Check, Close, ChevronRight, ChevronDown,
    Sun, Moon, System, Download, External, Calendar, Clock, Edit, Logout, Lock,
    Bookmark, Share, World, Send, Image,
}

@Composable
fun YjIcon(
    type: YjIconType,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    color: Color = YjDesign.colors.textSecondary,
    strokeWidth: Dp = 1.8.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 24f
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (type) {
            YjIconType.Search -> {
                drawCircle(color, radius = 6.2f * s, center = p(10.8f, 10.8f), style = stroke)
                drawLine(color, p(15.6f, 15.6f), p(20f, 20f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Mail -> {
                drawRoundRect(color, topLeft = p(3.5f, 5.5f), size = Size(17f * s, 13f * s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f * s), style = stroke)
                drawLine(color, p(4.5f, 8f), p(12f, 13.2f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(12f, 13.2f), p(19.5f, 8f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Back -> {
                drawLine(color, p(14.5f, 5f), p(7.5f, 12f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(7.5f, 12f), p(14.5f, 19f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Menu -> {
                drawLine(color, p(4f, 7f), p(20f, 7f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(4f, 12f), p(20f, 12f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(4f, 17f), p(20f, 17f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Plus -> {
                drawLine(color, p(12f, 5f), p(12f, 19f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(5f, 12f), p(19f, 12f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Post -> {
                val path = Path().apply {
                    moveTo(4f * s, 5.5f * s); lineTo(20f * s, 5.5f * s); lineTo(20f * s, 15.5f * s)
                    lineTo(9f * s, 15.5f * s); lineTo(4f * s, 20f * s); close()
                }
                drawPath(path, color, style = stroke)
            }
            YjIconType.Guild -> {
                val path = Path().apply {
                    moveTo(3f * s, 10f * s); lineTo(12f * s, 4f * s); lineTo(21f * s, 10f * s)
                    lineTo(21f * s, 19f * s); lineTo(3f * s, 19f * s); close()
                }
                drawPath(path, color, style = stroke)
                drawLine(color, p(9.5f, 19f), p(9.5f, 14f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(14.5f, 19f), p(14.5f, 14f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Journal -> {
                drawRoundRect(color, topLeft = p(5f, 4.5f), size = Size(14f * s, 15.5f * s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f * s), style = stroke)
                drawLine(color, p(9f, 9f), p(15f, 9f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(9f, 13f), p(14f, 13f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Profile -> {
                drawCircle(color, radius = 3.4f * s, center = p(12f, 8f), style = stroke)
                drawArc(color, startAngle = 200f, sweepAngle = 140f, useCenter = false, topLeft = p(4.5f, 12f), size = Size(15f * s, 10f * s), style = stroke)
            }
            YjIconType.Dots -> {
                drawCircle(color, 1.6f * s, p(12f, 5.5f)); drawCircle(color, 1.6f * s, p(12f, 12f)); drawCircle(color, 1.6f * s, p(12f, 18.5f))
            }
            YjIconType.Eye -> {
                drawOval(color, topLeft = p(2.5f, 6.5f), size = Size(19f * s, 11f * s), style = stroke)
                drawCircle(color, 2.4f * s, p(12f, 12f), style = stroke)
            }
            YjIconType.Like -> {
                val path = Path().apply {
                    moveTo(7f * s, 10f * s); lineTo(7f * s, 20f * s); lineTo(4f * s, 20f * s); lineTo(4f * s, 10f * s); close()
                    moveTo(9f * s, 20f * s); lineTo(9f * s, 10f * s); lineTo(13f * s, 4f * s)
                    cubicTo(14.8f * s, 4f * s, 15.6f * s, 5.4f * s, 15f * s, 7f * s)
                    lineTo(14f * s, 10f * s); lineTo(19f * s, 10f * s)
                    cubicTo(20.3f * s, 10f * s, 21f * s, 11f * s, 20.7f * s, 12.2f * s)
                    lineTo(19.5f * s, 18.4f * s); cubicTo(19.3f * s, 19.4f * s, 18.5f * s, 20f * s, 17.5f * s, 20f * s); close()
                }
                drawPath(path, color, style = stroke)
            }
            YjIconType.Comment -> {
                val path = Path().apply {
                    moveTo(20f * s, 11.5f * s); cubicTo(20f * s, 15.5f * s, 16.2f * s, 18.7f * s, 12f * s, 18.7f * s)
                    cubicTo(11f * s, 18.7f * s, 10f * s, 18.5f * s, 9.1f * s, 18.2f * s)
                    lineTo(4f * s, 20f * s); lineTo(5.5f * s, 16.4f * s)
                    cubicTo(4.6f * s, 15.1f * s, 4f * s, 13.4f * s, 4f * s, 11.5f * s)
                    cubicTo(4f * s, 7.5f * s, 7.8f * s, 4.3f * s, 12f * s, 4.3f * s)
                    cubicTo(16.2f * s, 4.3f * s, 20f * s, 7.5f * s, 20f * s, 11.5f * s); close()
                }
                drawPath(path, color, style = stroke)
            }
            YjIconType.Flag -> {
                drawLine(color, p(6f, 3.5f), p(6f, 20.5f), strokeWidth.toPx(), StrokeCap.Round)
                val path = Path().apply {
                    moveTo(6f * s, 5f * s); lineTo(18f * s, 5f * s); lineTo(15f * s, 9f * s); lineTo(18f * s, 13f * s); lineTo(6f * s, 13f * s); close()
                }
                drawPath(path, color, style = stroke)
            }
            YjIconType.Check -> {
                drawLine(color, p(5f, 12.5f), p(9.5f, 17f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(9.5f, 17f), p(19f, 7f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Close -> {
                drawLine(color, p(6f, 6f), p(18f, 18f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(18f, 6f), p(6f, 18f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.ChevronRight -> {
                drawLine(color, p(9f, 5f), p(16f, 12f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(16f, 12f), p(9f, 19f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.ChevronDown -> {
                drawLine(color, p(5f, 9f), p(12f, 16f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(12f, 16f), p(19f, 9f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Sun -> {
                drawCircle(color, 4f * s, p(12f, 12f), style = stroke)
                listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f).forEach { deg ->
                    val rad = Math.toRadians(deg.toDouble()); val dx = Math.cos(rad).toFloat(); val dy = Math.sin(rad).toFloat()
                    drawLine(color, p(12f + dx * 7f, 12f + dy * 7f), p(12f + dx * 9f, 12f + dy * 9f), strokeWidth.toPx(), StrokeCap.Round)
                }
            }
            YjIconType.Moon -> {
                val path = Path().apply {
                    moveTo(15.5f * s, 4f * s)
                    cubicTo(10f * s, 4.5f * s, 6.5f * s, 8.5f * s, 7.5f * s, 13.5f * s)
                    cubicTo(8.5f * s, 18.5f * s, 13f * s, 20.5f * s, 18.5f * s, 18.5f * s)
                    cubicTo(13.5f * s, 16.5f * s, 12f * s, 9.5f * s, 15.5f * s, 4f * s); close()
                }
                drawPath(path, color, style = stroke)
            }
            YjIconType.System -> {
                drawRoundRect(color, topLeft = p(3.5f, 5f), size = Size(17f * s, 11f * s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * s), style = stroke)
                drawLine(color, p(9f, 20f), p(15f, 20f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(12f, 16f), p(12f, 20f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Download -> {
                drawLine(color, p(12f, 4f), p(12f, 15f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(7.5f, 10.5f), p(12f, 15f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(12f, 15f), p(16.5f, 10.5f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(5f, 19.5f), p(19f, 19.5f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.External -> {
                drawRoundRect(color, topLeft = p(5f, 8f), size = Size(11f * s, 11f * s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * s), style = stroke)
                drawLine(color, p(13f, 5f), p(19f, 5f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(19f, 5f), p(19f, 11f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(19f, 5f), p(11f, 13f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Lock -> {
                drawRoundRect(color, topLeft = p(5f, 10f), size = Size(14f * s, 10f * s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f * s), style = stroke)
                drawArc(color, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = p(7f, 4f), size = Size(10f * s, 12f * s), style = stroke)
                drawCircle(color, 1.5f * s, p(12f, 15f))
            }
            YjIconType.Calendar -> {
                drawRoundRect(color, topLeft = p(4f, 6f), size = Size(16f * s, 14f * s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f * s), style = stroke)
                drawLine(color, p(4f, 10f), p(20f, 10f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(8f, 4f), p(8f, 8f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(16f, 4f), p(16f, 8f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Clock -> {
                drawCircle(color, 8f * s, p(12f, 12f), style = stroke)
                drawLine(color, p(12f, 7.5f), p(12f, 12f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(12f, 12f), p(15.5f, 14f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Edit -> {
                drawLine(color, p(5f, 19f), p(7f, 14f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(7f, 14f), p(16.5f, 4.5f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(16.5f, 4.5f), p(19.5f, 7.5f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(19.5f, 7.5f), p(10f, 17f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(10f, 17f), p(5f, 19f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Logout -> {
                drawRoundRect(color, topLeft = p(4f, 4.5f), size = Size(10f * s, 15f * s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * s), style = stroke)
                drawLine(color, p(11f, 12f), p(20f, 12f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(16f, 8f), p(20f, 12f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(20f, 12f), p(16f, 16f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Bookmark -> {
                val path = Path().apply {
                    moveTo(6f * s, 4f * s); lineTo(18f * s, 4f * s); lineTo(18f * s, 20f * s)
                    lineTo(12f * s, 15.5f * s); lineTo(6f * s, 20f * s); close()
                }
                drawPath(path, color, style = stroke)
            }
            YjIconType.Share -> {
                drawCircle(color, 2.4f * s, p(18f, 5.5f), style = stroke)
                drawCircle(color, 2.4f * s, p(6f, 12f), style = stroke)
                drawCircle(color, 2.4f * s, p(18f, 18.5f), style = stroke)
                drawLine(color, p(8.2f, 10.8f), p(15.8f, 6.7f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(8.2f, 13.2f), p(15.8f, 17.3f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.World -> {
                drawCircle(color, 8.5f * s, p(12f, 12f), style = stroke)
                drawOval(color, topLeft = p(7f, 3.5f), size = Size(10f * s, 17f * s), style = stroke)
                drawLine(color, p(3.5f, 12f), p(20.5f, 12f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(4.8f, 7.5f), p(19.2f, 7.5f), strokeWidth.toPx(), StrokeCap.Round)
                drawLine(color, p(4.8f, 16.5f), p(19.2f, 16.5f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Send -> {
                val path = Path().apply {
                    moveTo(3.5f * s, 12f * s); lineTo(20.5f * s, 4f * s); lineTo(14f * s, 20f * s)
                    lineTo(11.2f * s, 13.6f * s); close()
                }
                drawPath(path, color, style = stroke)
                drawLine(color, p(11.2f, 13.6f), p(20.5f, 4f), strokeWidth.toPx(), StrokeCap.Round)
            }
            YjIconType.Image -> {
                drawRoundRect(color, topLeft = p(3.5f, 5f), size = Size(17f * s, 14f * s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f * s), style = stroke)
                drawCircle(color, 1.8f * s, p(9f, 9.5f), style = stroke)
                val path = Path().apply {
                    moveTo(4.5f * s, 17f * s); lineTo(9.5f * s, 12.5f * s); lineTo(13f * s, 15.5f * s)
                    lineTo(16f * s, 12.5f * s); lineTo(19.5f * s, 16f * s)
                }
                drawPath(path, color, style = stroke)
            }
        }
    }
}
