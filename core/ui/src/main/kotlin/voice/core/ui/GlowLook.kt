package voice.core.ui

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The Glow family look (shared with Glow Launcher): frosted glass with a rim and a soft glow in an
 * accent color. Night is deep navy glass, Day is frosted white. Which one follows the theme, so it
 * matches the phone's dark mode.
 */

/** Whether the surrounding theme is dark, which picks Glow Night over Glow Day. */
@Composable
@ReadOnlyComposable
fun glowNight(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5F

/**
 * The screen behind everything: deep navy with soft violet and indigo light at night, lavender
 * white with a faint blush by day.
 */
@Composable
fun Modifier.glowScreenBackground(): Modifier {
  val night = glowNight()
  return drawBehind {
    if (night) {
      drawRect(Brush.verticalGradient(listOf(Color(0xFF15122A), Color(0xFF0F1224), Color(0xFF0A0C18))))
    } else {
      drawRect(Brush.verticalGradient(listOf(Color(0xFFF6F3FC), Color(0xFFF2F2FA), Color(0xFFEFF1F8))))
    }
    val r = size.maxDimension * 0.6F
    drawCircle(
      Brush.radialGradient(
        listOf((if (night) Color(0xFF6D3FD8) else Color(0xFFC9B6FF)).copy(alpha = if (night) 0.30F else 0.35F), Color.Transparent),
        center = Offset(size.width * 0.95F, size.height * 0.08F),
        radius = r,
      ),
      radius = r,
      center = Offset(size.width * 0.95F, size.height * 0.08F),
    )
    drawCircle(
      Brush.radialGradient(
        listOf((if (night) Color(0xFF2C3BA8) else Color(0xFFFFD3C2)).copy(alpha = if (night) 0.28F else 0.30F), Color.Transparent),
        center = Offset(size.width * 0.05F, size.height * 0.72F),
        radius = r,
      ),
      radius = r,
      center = Offset(size.width * 0.05F, size.height * 0.72F),
    )
  }
}

/** The fill of a glass surface. */
@Composable
@ReadOnlyComposable
fun glowGlassFill(strength: Float = 1F): Color =
  if (glowNight()) Color(0xFF1C2038).copy(alpha = (0.72F * strength).coerceAtMost(0.95F))
  else Color.White.copy(alpha = (0.78F * strength).coerceAtMost(0.95F))

/**
 * A glass surface in [shape]: a soft [accent] glow behind it, a frosted fill and an [accent] rim.
 * [glow] scales the glow (0 for none).
 */
@Composable
fun Modifier.glowGlass(
  accent: Color,
  shape: Shape,
  glow: Float = 1F,
  glowRadius: Dp = 18.dp,
  rimWidth: Dp = 1.5.dp,
): Modifier {
  val night = glowNight()
  val glowColor = accent.copy(alpha = (if (night) 0.42F else 0.32F) * glow)
  val rim = accent.copy(alpha = if (night) 0.85F else 0.7F)
  val fill = glowGlassFill()
  return this
    .then(if (glow > 0F) Modifier.glowBehind(glowColor, shape, glowRadius) else Modifier)
    // drawn without clipping, so covers and their own glows can reach past the card
    .background(fill, shape)
    .border(rimWidth, rim, shape)
}

/**
 * A soft blurred ring along [shape]'s edge in [color], spilling past its bounds. [filled] blurs the
 * whole shape instead, for something solid like a cover.
 */
fun Modifier.glowBehind(
  color: Color,
  shape: Shape,
  radius: Dp,
  filled: Boolean = false,
): Modifier =
  drawBehind {
    if (color.alpha <= 0F) return@drawBehind
    val argb = color.toArgb()
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawBehind)) }
    val paint =
      android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = argb
        if (!filled) {
          style = android.graphics.Paint.Style.STROKE
          strokeWidth = radius.toPx() * 0.9F
        }
        maskFilter = BlurMaskFilter(radius.toPx(), BlurMaskFilter.Blur.NORMAL)
      }
    drawIntoCanvas { it.nativeCanvas.drawPath(path.asAndroidPath(), paint) }
  }

/** The gradient rim of the Glow search bar, in [accent]. */
fun glowRimBrush(accent: Color): Brush =
  Brush.horizontalGradient(
    listOf(accent, accent.copy(alpha = 0.55F), accent.copy(alpha = 0.4F), accent.copy(alpha = 0.85F)),
  )
