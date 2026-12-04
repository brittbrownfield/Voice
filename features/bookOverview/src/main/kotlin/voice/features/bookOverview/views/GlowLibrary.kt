@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package voice.features.bookOverview.views

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import java.util.Calendar
import voice.core.ui.coverColorScheme
import voice.core.ui.rememberCoverSeedColor
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import voice.core.ui.GlowHalo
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
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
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
  val seed = rememberCoverSeedColor(cover)
  val wash by
    animateColorAsState(
      targetValue = seed?.let { coverColorScheme(it, dark = true).primary } ?: surface,
      animationSpec = tween(600),
      label = "wash",
    )
  Box(
    Modifier.fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(wash.copy(alpha = 0.42F), wash.copy(alpha = 0.22F), wash.copy(alpha = 0.12F)),
        ),
      ),
  )
  Crossfade(targetState = cover, animationSpec = tween(600), modifier = modifier) { shown ->
    AsyncImage(
      model = rememberCoverThumbnailRequest(shown),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.fillMaxWidth()
          .height(640.dp)
          .graphicsLayer {
            alpha = 0.55F
            compositingStrategy = CompositingStrategy.Offscreen
          }
          .blur(80.dp)
          .drawWithContent {
            drawContent()
            drawRect(
              brush = Brush.verticalGradient(listOf(Color.Black, Color.Black, Color.Transparent)),
              blendMode = BlendMode.DstIn,
            )
          },
    )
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
    GlowHalo(
      color = glow,
      shape = CoverShape,
      blur = 44.dp,
      alpha = 0.95F,
      modifier =
        Modifier.fillMaxSize().graphicsLayer {
          alpha = glowStrength
          scaleX = 1.08F
          scaleY = 1.08F
        },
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
  onRewindClick: () -> Unit = {},
) {
  val pagerState = rememberPagerState(pageCount = { books.size })
  val scope = rememberCoroutineScope()
  val focused = books[pagerState.currentPage.coerceIn(0, books.lastIndex)].value
  // starting a book moves it to the front, so the focus follows the book instead of the position
  var keepFocusOn by remember { mutableStateOf<BookId?>(null) }
  LaunchedEffect(pagerState.settledPage) {
    keepFocusOn = books.getOrNull(pagerState.settledPage)?.value?.id
  }
  val ids = books.map { it.value.id }
  LaunchedEffect(ids) {
    val index = ids.indexOf(keepFocusOn)
    if (index >= 0 && index != pagerState.currentPage) pagerState.scrollToPage(index)
  }
  LaunchedEffect(focused.cover) { onFocusedCoverChange(focused.cover) }
  CoverTheme(cover = focused.cover) {
    val glow = MaterialTheme.colorScheme.primary
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = stringResource(greetingRes()).uppercase(),
        style = MaterialTheme.typography.labelMediumEmphasized,
        color = glow,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
      )
      Text(
        text = stringResource(R.string.library_continue_listening),
        style = MaterialTheme.typography.headlineSmallEmphasized.bookText(),
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp),
      )
      BoxWithConstraints(Modifier.fillMaxWidth()) {
        val coverSize: Dp = (maxWidth * 0.58F).coerceAtMost(290.dp)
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
                    // pull the side covers in, so they peek out from behind the focused one
                    translationX = offset.coerceIn(-1.5F, 1.5F) * size.width * 0.32F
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
        style = MaterialTheme.typography.titleLargeEmphasized.bookText(),
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 24.dp),
      )
      val byline = listOfNotNull(focused.author, focused.series).joinToString(" · ")
      if (byline.isNotEmpty()) {
        Text(
          text = byline,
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
          if (focused.id == currentBookId) {
            FilledTonalIconButton(
              onClick = onRewindClick,
              modifier = Modifier.size(48.dp).border(1.dp, GlassRim, CircleShape),
              colors = glassButtonColors(),
            ) {
              Icon(
                painter = painterResource(UiR.drawable.ic_replay),
                contentDescription = stringResource(R.string.playback_action_rewind),
              )
            }
          } else {
            Spacer(Modifier.size(48.dp))
          }
          Box(contentAlignment = Alignment.Center) {
            GlowHalo(
              color = glow,
              shape = CircleShape,
              blur = 30.dp,
              alpha = 0.9F,
              modifier = Modifier.size(100.dp),
            )
            PlayButton(
              playing = playing && focused.id == currentBookId,
              onClick = {
                val starting = !(playing && focused.id == currentBookId)
                keepFocusOn = focused.id
                onPlayClick(focused.id)
                if (starting) onBookClick(focused.id)
              },
              size = 76.dp,
            )
          }
          FilledTonalIconButton(
            onClick = { onBookClick(focused.id) },
            modifier = Modifier.size(48.dp).border(1.dp, GlassRim, CircleShape),
            colors = glassButtonColors(),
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

private fun greetingRes(): Int =
  when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> R.string.library_greeting_morning
    in 12..16 -> R.string.library_greeting_afternoon
    in 17..21 -> R.string.library_greeting_evening
    else -> R.string.library_greeting_night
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
  val shown = progress.coerceIn(0.02F, 1F)
  Box(modifier.height(14.dp), contentAlignment = Alignment.CenterStart) {
    Box(
      Modifier.fillMaxWidth()
        .height(6.dp)
        .clip(CircleShape)
        .background(Color.White.copy(alpha = 0.14F)),
    )
    GlowHalo(
      color = glow,
      shape = CircleShape,
      blur = 8.dp,
      alpha = 0.9F,
      modifier = Modifier.fillMaxWidth(shown).height(8.dp),
    )
    Box(Modifier.fillMaxWidth(shown).height(6.dp).clip(CircleShape).background(glow))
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
        Box {
          BookCover(
            bookId = book.id,
            cover = book.cover,
            unavailable = book.unavailable,
            download = book.download,
            modifier = Modifier.size(ShelfTileWidth),
          )
          val number = book.series?.let { SeriesNumber.find(it)?.value }
          if (number != null) {
            Text(
              text = number,
              style = MaterialTheme.typography.labelLargeEmphasized,
              color = Color.White,
              modifier =
                Modifier.padding(6.dp)
                  .background(Color.Black.copy(alpha = 0.5F), CircleShape)
                  .border(1.dp, Color.White.copy(alpha = 0.25F), CircleShape)
                  .padding(horizontal = 9.dp, vertical = 2.dp),
            )
          }
        }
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

private val GlassRim = Color.White.copy(alpha = 0.16F)

@Composable
private fun glassButtonColors() =
  IconButtonDefaults.filledTonalIconButtonColors(
    containerColor = Color.White.copy(alpha = 0.12F),
    contentColor = MaterialTheme.colorScheme.onSurface,
  )

private val SeriesNumber = Regex("""\d+(\.\d+)?(?=\D*$)""")

/** A frosted bar with the book in progress, glowing in its cover color. */
@Composable
internal fun GlowMiniPlayer(
  book: BookOverviewItemViewState,
  playing: Boolean,
  onClick: () -> Unit,
  onPlayClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(28.dp)
  CoverTheme(cover = book.cover) {
    val glow = MaterialTheme.colorScheme.primary
    Box(modifier) {
      GlowHalo(
        color = glow,
        shape = shape,
        blur = 28.dp,
        alpha = 0.45F,
        modifier = Modifier.matchParentSize(),
      )
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82F))
            .background(glow.copy(alpha = 0.14F))
            .border(1.dp, Color.White.copy(alpha = 0.16F), shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AsyncImage(
          model = rememberCoverThumbnailRequest(book.cover),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1F)) {
          Text(
            text = book.name,
            style = MaterialTheme.typography.titleSmallEmphasized.bookText(),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (book.author != null) {
            Text(
              text = book.author,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(Modifier.width(8.dp))
        PlayButton(playing = playing, onClick = onPlayClick, size = 48.dp)
      }
    }
  }
}

/** Glass pills to switch between views, the selected one lit. */
@Composable
internal fun GlowTabs(
  tabs: List<String>,
  selected: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    tabs.forEachIndexed { index, tab ->
      val active = index == selected
      Text(
        text = tab,
        style = MaterialTheme.typography.labelLargeEmphasized,
        color =
          if (active) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
          Modifier.clip(CircleShape)
            .background(Color.White.copy(alpha = if (active) 0.22F else 0.06F))
            .border(1.dp, Color.White.copy(alpha = if (active) 0.4F else 0.12F), CircleShape)
            .clickable { onSelect(index) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
      )
    }
  }
}
