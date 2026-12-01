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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 应用内启动动画：品牌色圆盘淡入，白色 X 两笔依次绘制。
 *
 * 不依赖系统启动图标动画，ColorOS / MIUI 等把系统 splash 图标隐藏掉的设备也能看到。
 */
@Composable
fun LaunchSplash(onFinished: () -> Unit) {
    val discAlpha = remember { Animatable(0f) }
    val discScale = remember { Animatable(0.92f) }
    val firstStroke = remember { Animatable(0f) }
    val secondStroke = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch { discAlpha.animateTo(1f, tween(220)) }
        launch { discScale.animateTo(1f, tween(360, easing = FastOutSlowInEasing)) }
        launch { firstStroke.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
        launch {
            delay(200)
            secondStroke.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        }
        delay(620)
        fade.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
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
        Canvas(
            modifier = Modifier
                .size(156.dp)
                .graphicsLayer {
                    alpha = discAlpha.value
                    scaleX = discScale.value
                    scaleY = discScale.value
                },
        ) {
            drawCircle(Color(0xFFFED549), radius = size.minDimension / 2f, center = center)

            val stroke = size.minDimension * 0.095f
            val firstStart = Offset(size.width * 0.32f, size.height * 0.32f)
            val firstEnd = Offset(size.width * 0.68f, size.height * 0.68f)
            if (firstStroke.value > 0f) {
                drawLine(
                    color = Color.White,
                    start = firstStart,
                    end = firstStart + (firstEnd - firstStart) * firstStroke.value,
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }

            val secondStart = Offset(size.width * 0.68f, size.height * 0.32f)
            val secondEnd = Offset(size.width * 0.32f, size.height * 0.68f)
            if (secondStroke.value > 0f) {
                drawLine(
                    color = Color.White,
                    start = secondStart,
                    end = secondStart + (secondEnd - secondStart) * secondStroke.value,
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
