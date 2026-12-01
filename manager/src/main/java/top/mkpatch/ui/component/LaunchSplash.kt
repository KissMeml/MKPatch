package top.mkpatch.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import top.mkpatch.R

/**
 * 应用内启动动画：把现有图标拆成四块，从四角滑入拼合，最后淡出。
 *
 * 不依赖系统启动图标动画，ColorOS / MIUI 等把系统 splash 图标隐藏掉的设备也能看到。
 */
@Composable
fun LaunchSplash(onFinished: () -> Unit) {
    val icon = painterResource(R.drawable.ic_launcher_playstore)
    val assemble = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        assemble.animateTo(1f, tween(durationMillis = 800, easing = FastOutSlowInEasing))
        delay(700)
        fade.animateTo(0f, tween(220))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(Color.White)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        val progress = assemble.value
        val spread = 1f - progress

        Canvas(
            modifier = Modifier
                .size(168.dp)
                .graphicsLayer {
                    val scale = 0.90f + 0.10f * progress
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(40.dp)),
        ) {
            val w = size.width
            val h = size.height
            val halfW = w / 2f
            val halfH = h / 2f
            val offset = size.minDimension * 0.14f * spread
            val angle = spread * 5f
            val alpha = (progress * 4f).coerceIn(0f, 1f)

            val pieces = listOf(
                Piece(0, 0, -1f, -1f),
                Piece(1, 0, 1f, -1f),
                Piece(0, 1, -1f, 1f),
                Piece(1, 1, 1f, 1f),
            )
            pieces.forEach { piece ->
                val pivot = Offset(
                    x = piece.column * halfW + halfW / 2f,
                    y = piece.row * halfH + halfH / 2f,
                )
                withTransform({
                    translate(piece.sx * offset, piece.sy * offset)
                    rotate(piece.sx * angle, pivot)
                    clipRect(
                        left = piece.column * halfW,
                        top = piece.row * halfH,
                        right = (piece.column + 1) * halfW,
                        bottom = (piece.row + 1) * halfH,
                    )
                }) {
                    with(icon) {
                        draw(Size(w, h), alpha = alpha)
                    }
                }
            }
        }
    }
}

private data class Piece(
    val column: Int,
    val row: Int,
    val sx: Float,
    val sy: Float,
)
