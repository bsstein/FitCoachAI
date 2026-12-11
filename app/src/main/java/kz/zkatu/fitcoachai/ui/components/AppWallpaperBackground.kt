package kz.zkatu.fitcoachai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate

@Composable
fun AppWallpaperBackground(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize()) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFE8F0FA), Color(0xFFD7E5F6))))
        val ink = Color(0xFF1A4B8C).copy(alpha = .07f)
        val step = 92f
        var row = 0
        var y = 35f
        while (y < size.height + step) {
            var x = if (row % 2 == 0) 25f else 70f
            while (x < size.width + step) {
                rotate(if ((row + (x / step).toInt()) % 2 == 0) 25f else -25f, Offset(x, y)) {
                    drawLine(ink, Offset(x - 24, y), Offset(x + 24, y), 4f)
                    drawCircle(ink, 8f, Offset(x - 18, y)); drawCircle(ink, 8f, Offset(x + 18, y))
                    drawCircle(ink, 5f, Offset(x - 30, y)); drawCircle(ink, 5f, Offset(x + 30, y))
                }
                x += step
            }
            y += step; row++
        }
    }
    content()
}
