package voice.features.playbackScreen.view

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import voice.core.ui.GlowHalo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import voice.core.data.BookId
import voice.core.ui.PlayButton
import voice.core.ui.playButtonSharedElementModifier

@Composable
internal fun TransportControls(
  bookId: BookId,
  playing: Boolean,
  skipAmount: Duration,
  onRewindClick: () -> Unit,
  onPlayClick: () -> Unit,
  onFastForwardClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    SkipButton(
      forward = false,
      amount = skipAmount,
      onClick = onRewindClick,
      modifier = Modifier.fillMaxHeight(0.72F).testTag("rewind"),
    )
    Box(
      modifier = Modifier.fillMaxHeight().aspectRatio(1F, matchHeightConstraintsFirst = true),
      contentAlignment = Alignment.Center,
    ) {
      GlowHalo(
        color = MaterialTheme.colorScheme.primary,
        shape = CircleShape,
        blur = 36.dp,
        alpha = 0.75F,
        modifier = Modifier.fillMaxSize(0.9F),
      )
      PlayButton(
        playing = playing,
        onClick = onPlayClick,
        modifier = Modifier.playButtonSharedElementModifier(bookId).fillMaxSize(),
      )
    }
    SkipButton(
      forward = true,
      amount = skipAmount,
      onClick = onFastForwardClick,
      modifier = Modifier.fillMaxHeight(0.72F).testTag("fast_forward"),
    )
  }
}
