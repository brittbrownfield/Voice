@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package voice.features.bookOverview.views

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import java.text.NumberFormat
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch
import voice.core.data.BookId
import voice.core.strings.R
import voice.core.ui.CoverTheme
import voice.core.ui.PlayButton
import voice.core.ui.R as UiR
import voice.core.ui.bookText
import voice.core.ui.rememberCoverThumbnailRequest
import voice.features.bookOverview.overview.BookOverviewItemViewState

/** A soft, blurred copy of the cover behind the top of the library. */
@Composable
internal fun GlowBackdrop(
  cover: String?,
  modifier: Modifier = Modifier,
) {
  val surface = MaterialTheme.colorScheme.surface
  Crossfade(targetState = cover, animationSpec = tween(600), modifier = modifier) { shown ->
    Box(Modifier.fillMaxWidth().height(560.dp)) {
      AsyncImage(
        model = rememberCoverThumbnailRequest(shown),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().blur(80.dp).graphicsLayer { alpha = 0.6F },
      )
      Box(
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(surface.copy(alpha = 0.35F), surface.copy(alpha = 0.6F), surface),
            ),
          ),
      )
    }
  }
}

/** A cover with a glow in [glow] behind it. */
@Composable
internal fun GlowCover(
  book: BookOverviewItemViewState,
  glow: Color,
  glowStrength: Float,
  modifier: Modifier = Modifier,
) {
  Box(modifier) {
    Box(
      Modifier.fillMaxSize()
        .padding(10.dp)
        .graphicsLayer { alpha = glowStrength }
        .blur(32.dp, BlurredEdgeTreatment.Unbounded)
        .background(glow.copy(alpha = 0.85F), CoverShape),
    )
    BookCover(
      bookId = book.id,
      cover = book.cover,
      unavailable = book.unavailable,
      download = book.download,
      modifier =
        Modifier.fillMaxSize().border(1.dp, Color.White.copy(alpha = 0.22F), CoverShape),
    )
  }
}

/**
 * The books in progress as a swipeable row of covers. The one in the middle glows in its cover
 * color, and the controls below play or open it.
 */
@Composable
internal fun GlowCoverFlow(
  books: List<State<BookOverviewItemViewState>>,
  currentBookId: BookId?,
  playing: Boolean,
  selection: Boolean,
  onBookClick: (BookId) -> Unit,
  onBookLongClick: (BookId) -> Unit,
  onPlayClick: (BookId) -> Unit,
  onFocusedCoverChange: (String?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val pagerState = rememberPagerState(pageCount = { books.size })
  val scope = rememberCoroutineScope()
  val focused = books[pagerState.currentPage.coerceIn(0, books.lastIndex)].value
  LaunchedEffect(focused.cover) { onFocusedCoverChange(focused.cover) }
  CoverTheme(cover = focused.cover) {
    val glow = MaterialTheme.colorScheme.primary
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
      BoxWithConstraints(Modifier.fillMaxWidth()) {
        val coverSize: Dp = (maxWidth * 0.62F).coerceAtMost(300.dp)
        val side = (maxWidth - coverSize) / 2
        HorizontalPager(
          state = pagerState,
          contentPadding = PaddingValues(horizontal = side),
          modifier = Modifier.fillMaxWidth().height(coverSize + 56.dp),
        ) { page ->
          val book = books[page].value
          Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GlowCover(
              book = book,
              glow = glow,
              glowStrength = 1F - pageDistance(pagerState.currentPage, pagerState.currentPageOffsetFraction, page),
              modifier =
                Modifier.size(coverSize)
                  .graphicsLayer {
                    val offset =
                      (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val distance = offset.absoluteValue.coerceAtMost(1F)
                    rotationY = (offset * 45F).coerceIn(-50F, 50F)
                    val scale = 1F - 0.24F * distance
                    scaleX = scale
                    scaleY = scale
                    alpha = 1F - 0.45F * distance
                    cameraDistance = 14F * density
                  }
                  .libraryItemClickable(
                    selected = null,
                    onClick = {
                      if (page == pagerState.currentPage || selection) {
                        onBookClick(book.id)
                      } else {
                        scope.launch { pagerState.animateScrollToPage(page) }
                      }
                    },
                    onLongClick = { onBookLongClick(book.id) },
                  ),
            )
          }
        }
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = focused.name,
        style = MaterialTheme.typography.headlineSmallEmphasized.bookText(),
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 24.dp),
      )
      if (focused.author != null) {
        Text(
          text = focused.author,
          style = MaterialTheme.typography.bodyLarge.bookText(),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.height(16.dp))
      GlowProgress(
        progress = focused.progress,
        glow = glow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
      )
      Spacer(Modifier.height(8.dp))
      val percentFormat = remember { NumberFormat.getPercentInstance() }
      Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp)) {
        Text(
          text =
            stringResource(
              R.string.playback_book_progress_read,
              percentFormat.format(focused.progress.toDouble()),
            ),
          style = MaterialTheme.typography.labelLargeEmphasized,
          color = glow,
          modifier = Modifier.weight(1F),
          maxLines = 1,
        )
        Text(
          text = stringResource(R.string.playback_book_progress_remaining, focused.remainingTime),
          style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
      if (!selection) {
        Spacer(Modifier.height(16.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
          Spacer(Modifier.size(48.dp))
          Box(contentAlignment = Alignment.Center) {
            Box(
              Modifier.size(72.dp)
                .blur(24.dp, BlurredEdgeTreatment.Unbounded)
                .background(glow.copy(alpha = 0.7F), CircleShape),
            )
            PlayButton(
              playing = playing && focused.id == currentBookId,
              onClick = { onPlayClick(focused.id) },
              size = 76.dp,
            )
          }
          FilledTonalIconButton(
            onClick = { onBookClick(focused.id) },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              painter = painterResource(UiR.drawable.ic_chevron_right),
              contentDescription = stringResource(R.string.library_continue_listening),
            )
          }
        }
      }
    }
  }
}

private fun pageDistance(
  currentPage: Int,
  offsetFraction: Float,
  page: Int,
): Float = ((currentPage - page) + offsetFraction).absoluteValue.coerceAtMost(1F)

@Composable
private fun GlowProgress(
  progress: Float,
  glow: Color,
  modifier: Modifier = Modifier,
) {
  Box(modifier.height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12F))) {
    Box(
      Modifier.fillMaxHeight()
        .fillMaxWidth(progress.coerceIn(0F, 1F))
        .clip(CircleShape)
        .background(glow),
    )
  }
}

/** The books after the current one in its series, numbered in series order. */
@Composable
internal fun UpNextShelf(
  books: List<State<BookOverviewItemViewState>>,
  onBookClick: (BookId) -> Unit,
  onBookLongClick: (BookId) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyRow(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(horizontal = 4.dp),
  ) {
    itemsIndexed(books, key = { _, book -> book.value.id.value }) { _, state ->
      val book = state.value
      Column(
        Modifier.width(ShelfTileWidth)
          .clip(MaterialTheme.shapes.medium)
          .libraryItemClickable(
            selected = null,
            onClick = { onBookClick(book.id) },
            onLongClick = { onBookLongClick(book.id) },
          ),
      ) {
        BookCover(
          bookId = book.id,
          cover = book.cover,
          unavailable = book.unavailable,
          download = book.download,
          modifier = Modifier.size(ShelfTileWidth),
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = book.name,
          style = MaterialTheme.typography.bodyMedium.bookText(),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (book.series != null) {
          Text(
            text = book.series,
            style = MaterialTheme.typography.bodySmall.bookText(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis,
          )
        }
      }
    }
  }
}

internal val ShelfTileWidth = 132.dp
