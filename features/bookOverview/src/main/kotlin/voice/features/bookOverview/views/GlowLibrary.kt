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
import voice.core.ui.ProgressWave
import voice.core.ui.glowBehind
import voice.core.ui.glowGlass
import voice.core.ui.glowGlassFill
import voice.core.ui.glowNight
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.sp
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
  val night = glowNight()
  val seed = rememberCoverSeedColor(cover)
  val wash by
    animateColorAsState(
      targetValue = seed?.let { coverColorScheme(it, dark = night).primary } ?: surface,
      animationSpec = tween(600),
      label = "wash",
    )
  Box(
    Modifier.fillMaxSize()
      .background(
        Brush.verticalGradient(
          if (night) {
            listOf(wash.copy(alpha = 0.16F), wash.copy(alpha = 0.06F), Color.Transparent)
          } else {
            listOf(wash.copy(alpha = 0.10F), wash.copy(alpha = 0.03F), Color.Transparent)
          },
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
            alpha = if (night) 0.28F else 0.16F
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
  glowBlur: Dp = 44.dp,
) {
  Box(modifier) {
    GlowHalo(
      color = glow,
      shape = CoverShape,
      blur = glowBlur,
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
    val night = glowNight()
    val focusedPlaying = playing && focused.id == currentBookId
    Column(
      modifier
        .fillMaxWidth()
        .padding(top = 4.dp)
        .glowGlass(accent = glow, shape = HeroShape, glow = 1F, glowRadius = 18.dp, rimWidth = 1.8.dp)
        .background(glow.copy(alpha = if (night) 0.07F else 0.05F), HeroShape)
        .padding(vertical = 18.dp),
    ) {
      Text(
        text =
          (stringResource(greetingRes()) + " · " + stringResource(R.string.library_continue_listening))
            .uppercase(),
        style = MaterialTheme.typography.labelMediumEmphasized.copy(letterSpacing = 1.6.sp),
        color = glow,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 18.dp),
      )
      // swipe between the books in progress, each a cover with its details beside it
      HorizontalPager(
        state = pagerState,
        // vertical room, as the pager cuts off whatever reaches past it, like the cover's glow
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        pageSpacing = 18.dp,
        modifier = Modifier.fillMaxWidth(),
      ) { page ->
        val book = books[page].value
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.fillMaxWidth()
              .graphicsLayer {
                alpha = 1F - 0.5F * pageDistance(pagerState.currentPage, pagerState.currentPageOffsetFraction, page)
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
        ) {
          GlowCover(
            book = book,
            glow = glow,
            glowStrength = 0.8F,
            glowBlur = 18.dp,
            modifier = Modifier.size(HeroCoverSize),
          )
          Spacer(Modifier.width(16.dp))
          Column(Modifier.weight(1F)) {
            Text(
              text = book.name,
              style = MaterialTheme.typography.titleLargeEmphasized.bookText(),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            if (book.author != null) {
              Text(
                text = book.author,
                style = MaterialTheme.typography.bodyMedium.bookText(),
                color = glow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              if (book.series != null) {
                GlowChip(book.series, glow, Modifier.weight(1F, fill = false))
              }
              GlowChip(
                stringResource(R.string.playback_book_progress_remaining, book.remainingTime),
                glow,
              )
            }
          }
        }
      }
      Spacer(Modifier.height(2.dp))
      GlowWave(
        progress = focused.progress,
        playing = focusedPlaying,
        glow = glow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
      )
      Spacer(Modifier.height(4.dp))
      val percentFormat = remember { NumberFormat.getPercentInstance() }
      Text(
        text =
          stringResource(
            R.string.playback_book_progress_read,
            percentFormat.format(focused.progress.toDouble()),
          ),
        style = MaterialTheme.typography.labelLargeEmphasized,
        color = glow,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 18.dp),
      )
      if (!selection) {
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
        ) {
          val canRewind = focused.id == currentBookId
          FilledTonalIconButton(
            onClick = onRewindClick,
            enabled = canRewind,
            modifier =
              Modifier.size(48.dp)
                .graphicsLayer { alpha = if (canRewind) 1F else 0.4F }
                .glowGlass(glow, CircleShape, glow = 0.4F, glowRadius = 10.dp),
            colors = glassButtonColors(),
          ) {
            Icon(
              painter = painterResource(UiR.drawable.ic_replay),
              contentDescription = stringResource(R.string.playback_action_rewind),
            )
          }
          Box(contentAlignment = Alignment.Center) {
            GlowHalo(
              color = glow,
              shape = CircleShape,
              blur = 26.dp,
              alpha = 0.9F,
              modifier = Modifier.size(78.dp),
            )
            PlayButton(
              playing = focusedPlaying,
              onClick = {
                val starting = !focusedPlaying
                keepFocusOn = focused.id
                onPlayClick(focused.id)
                if (starting) onBookClick(focused.id)
              },
              size = 66.dp,
            )
          }
          FilledTonalIconButton(
            onClick = { onBookClick(focused.id) },
            modifier = Modifier.size(48.dp).glowGlass(glow, CircleShape, glow = 0.4F, glowRadius = 10.dp),
            colors = glassButtonColors(),
          ) {
            Icon(
              painter = painterResource(UiR.drawable.ic_chevron_right),
              contentDescription = stringResource(R.string.library_continue_listening),
            )
          }
        }
      }
      if (books.size > 1) {
        Spacer(Modifier.height(12.dp))
        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
          repeat(books.size.coerceAtMost(8)) { index ->
            val active = index == pagerState.currentPage
            Box(
              Modifier.size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                .background(glow.copy(alpha = if (active) 1F else 0.3F), CircleShape),
            )
          }
        }
      }
    }
  }
}

/** A small glass pill with [text], rimmed in [accent]. */
@Composable
private fun GlowChip(
  text: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
    color = MaterialTheme.colorScheme.onSurface,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier =
      modifier
        .background(accent.copy(alpha = if (glowNight()) 0.16F else 0.10F), CircleShape)
        .border(1.dp, accent.copy(alpha = 0.55F), CircleShape)
        .padding(horizontal = 10.dp, vertical = 4.dp),
  )
}

private val HeroCoverSize = 112.dp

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

/** The book's progress as a wave that rolls while it plays and lies flat while paused. */
@Composable
private fun GlowWave(
  progress: Float,
  playing: Boolean,
  glow: Color,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val stroke = remember(density) { Stroke(width = with(density) { 5.dp.toPx() }, cap = StrokeCap.Round) }
  val amplitude =
    ProgressWave.Amplitude * 1.6F /
      ((WavyProgressIndicatorDefaults.LinearContainerHeight - 5.dp) / 2)
  Box(modifier, contentAlignment = Alignment.CenterStart) {
    GlowHalo(
      color = glow,
      shape = CircleShape,
      blur = 10.dp,
      alpha = 0.7F,
      modifier = Modifier.fillMaxWidth(progress.coerceIn(0.02F, 1F)).height(8.dp),
    )
    LinearWavyProgressIndicator(
      progress = { progress },
      modifier = Modifier.fillMaxWidth(),
      color = glow,
      trackColor = glow.copy(alpha = 0.22F),
      stroke = stroke,
      trackStroke = stroke,
      amplitude = { amplitude },
      wavelength = 26.dp,
      waveSpeed = if (playing) 26.dp * ProgressWave.WavesPerSecond * 2 else 0.dp,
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
            val accent = MaterialTheme.colorScheme.primary
            Text(
              text = number,
              style = MaterialTheme.typography.labelLargeEmphasized,
              color = MaterialTheme.colorScheme.onPrimary,
              modifier =
                Modifier.padding(6.dp)
                  .glowBehind(accent.copy(alpha = 0.7F), CircleShape, 8.dp)
                  .background(accent, CircleShape)
                  .border(1.dp, Color.White.copy(alpha = 0.35F), CircleShape)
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

private val HeroShape = RoundedCornerShape(32.dp)

@Composable
private fun glassButtonColors() =
  IconButtonDefaults.filledTonalIconButtonColors(
    containerColor = Color.Transparent,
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
  val shape = RoundedCornerShape(percent = 50)
  CoverTheme(cover = book.cover) {
    val glow = MaterialTheme.colorScheme.primary
    val night = glowNight()
    Box(modifier) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .glowBehind(glow.copy(alpha = if (night) 0.45F else 0.3F), shape, 22.dp)
            .clip(shape)
            // the books scroll under it, so it's more solid than the other glass
            .background(if (night) Color(0xFF151827).copy(alpha = 0.9F) else Color.White.copy(alpha = 0.9F))
            .background(glow.copy(alpha = 0.10F))
            .border(1.5.dp, glow.copy(alpha = 0.6F), shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AsyncImage(
          model = rememberCoverThumbnailRequest(book.cover),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(48.dp).clip(CircleShape),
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
          Spacer(Modifier.height(4.dp))
          GlowWave(
            progress = book.progress,
            playing = playing,
            glow = glow,
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
          )
        }
        Spacer(Modifier.width(8.dp))
        Box(contentAlignment = Alignment.Center) {
          GlowHalo(color = glow, shape = CircleShape, blur = 16.dp, alpha = 0.7F, modifier = Modifier.size(44.dp))
          PlayButton(playing = playing, onClick = onPlayClick, size = 48.dp)
        }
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
    val accent = MaterialTheme.colorScheme.primary
    val night = glowNight()
    tabs.forEachIndexed { index, tab ->
      val active = index == selected
      val glowAlpha by animateFloatAsState(if (active) 1F else 0F, label = "tabGlow")
      Text(
        text = tab,
        style = MaterialTheme.typography.labelLargeEmphasized,
        color =
          if (active) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
          Modifier.glowBehind(accent.copy(alpha = 0.45F * glowAlpha), CircleShape, 12.dp)
            .clip(CircleShape)
            .background(glowGlassFill())
            .background(accent.copy(alpha = (if (night) 0.22F else 0.14F) * glowAlpha))
            .border(
              1.5.dp,
              if (active) accent.copy(alpha = 0.75F)
              else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12F),
              CircleShape,
            )
            .clickable { onSelect(index) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
      )
    }
  }
}
