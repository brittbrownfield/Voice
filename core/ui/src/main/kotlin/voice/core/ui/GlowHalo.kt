package voice.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A soft blurred shape in [color], drawn behind something to make it glow. */
@Composable
fun GlowHalo(
  color: Color,
  shape: Shape,
  modifier: Modifier = Modifier,
  blur: Dp = 32.dp,
  alpha: Float = 0.8F,
) {
  Box(
    modifier
      .blur(blur, BlurredEdgeTreatment.Unbounded)
      .background(color.copy(alpha = alpha), shape),
  )
}
