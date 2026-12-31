package voice.core.ui

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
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

/** The screen behind everything: deep navy at night, soft lavender white by day. */
@Composable
fun Modifier.glowScreenBackground(): Modifier =
  background(
    if (glowNight()) {
      Brush.verticalGradient(listOf(Color(0xFF1B1330), Color(0xFF111426), Color(0xFF0B0D1A)))
    } else {
      Brush.verticalGradient(listOf(Color(0xFFF3F0FB), Color(0xFFF1F2FA), Color(0xFFEEF1F8)))
    },
  )

/** The fill of a glass surface. */
@Composable
@ReadOnlyComposable
fun glowGlassFill(strength: Float = 1F): Color =
  if (glowNight()) Color.White.copy(alpha = 0.08F * strength)
  else Color.White.copy(alpha = (0.62F * strength).coerceAtMost(0.9F))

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
  val glowColor = accent.copy(alpha = (if (night) 0.38F else 0.26F) * glow)
  val rim = accent.copy(alpha = if (night) 0.6F else 0.55F)
  val fill = glowGlassFill()
  return this
    .then(if (glow > 0F) Modifier.glowBehind(glowColor, shape, glowRadius) else Modifier)
    // drawn without clipping, so covers and their own glows can reach past the card
    .background(fill, shape)
    .border(rimWidth, rim, shape)
}

/** A soft blurred copy of [shape] in [color] behind the content, spilling past its bounds. */
fun Modifier.glowBehind(
  color: Color,
  shape: Shape,
  radius: Dp,
): Modifier =
  drawBehind {
    if (color.alpha <= 0F) return@drawBehind
    val argb = color.toArgb()
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawBehind)) }
    val paint =
      android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = argb
        maskFilter = BlurMaskFilter(radius.toPx(), BlurMaskFilter.Blur.NORMAL)
      }
    drawIntoCanvas { it.nativeCanvas.drawPath(path.asAndroidPath(), paint) }
  }

/** The gradient rim of the Glow search bar, in [accent]. */
fun glowRimBrush(accent: Color): Brush =
  Brush.horizontalGradient(
    listOf(accent, accent.copy(alpha = 0.55F), accent.copy(alpha = 0.4F), accent.copy(alpha = 0.85F)),
  )
