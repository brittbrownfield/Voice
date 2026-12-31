@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package voice.features.bookOverview.views

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import voice.core.ui.glowGlass
import voice.core.ui.bookText
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import java.util.Calendar
import kotlin.time.Duration
import voice.core.data.BookCategory
import voice.core.data.BookId
import voice.core.strings.R
import voice.core.ui.CenteredContent
import voice.core.ui.HoldSplashScreenWhile
import voice.core.ui.MaxContentWidth
import voice.core.ui.R as UiR
import voice.core.ui.entrance
import voice.core.ui.rememberEntranceState
import voice.core.ui.segmentedShape
import voice.features.bookOverview.overview.AuthorEntryViewState
import voice.features.bookOverview.overview.BookOverviewLayoutMode
import voice.features.bookOverview.overview.BookOverviewViewState
import voice.features.bookOverview.overview.LibraryItem
import voice.features.bookOverview.stats.listenedText

/**
 * Opening the app keeps the splash screen up until the library is loaded, then the sections float
 * in one after another. That only happens once, not when coming back from another screen.
 */
@Composable
internal fun Library(
  viewState: BookOverviewViewState,
  gridState: LazyGridState,
  onBookClick: (BookId) -> Unit,
  onBookLongClick: (BookId) -> Unit,
  onSeriesClick: (String) -> Unit,
  onSeriesLongClick: (String) -> Unit,
  onAuthorClick: (String?) -> Unit,
  onAuthorLongClick: (AuthorEntryViewState) -> Unit,
  onPlayClick: (BookId) -> Unit,
  onPermissionBugCardClick: () -> Unit,
  onListeningClick: () -> Unit,
  onSurveyClick: () -> Unit,
  onSurveyDismiss: () -> Unit,
  onSupportCardClick: () -> Unit,
  onSupportCardDismiss: () -> Unit,
  onShowFoldersClick: () -> Unit,
  onHiddenBooksClick: () -> Unit,
  onSelectionToggle: (List<BookId>) -> Unit,
  modifier: Modifier = Modifier,
  onFocusedCoverChange: (String?) -> Unit = {},
  onRewindClick: () -> Unit = {},
) {
  var entered by rememberSaveable { mutableStateOf(false) }
  // an author can be in two sections, and only the tapped tile flies
  var openedAuthor by rememberSaveable { mutableStateOf<String?>(null) }
  var libraryTab by rememberSaveable { mutableIntStateOf(0) }
  // by identity, as a loaded empty library can equal the loading state
  val loading = viewState === BookOverviewViewState.Loading
  HoldSplashScreenWhile(loading = loading)
  if (loading) return
  val entrance = rememberEntranceState(animate = !entered)
  LaunchedEffect(Unit) { entered = true }
  // the library shows each section as a row of covers
  val glowShelves = true
  val grid = !glowShelves && viewState.layoutMode == BookOverviewLayoutMode.Grid
  val hero = viewState.hero
  val selection = viewState.selection
  val selected: (List<BookId>) -> Boolean? = { ids -> selection?.ids?.containsAll(ids) }
  val onItemClick: (List<BookId>, open: () -> Unit) -> Unit = { ids, open ->
    if (selection != null) onSelectionToggle(ids) else open()
  }

  Box(modifier) {
  CenteredContent { centeredPadding ->
    val horizontalPadding = if (grid) 16.dp else centeredPadding
    // sections further down join the stagger at the same time, so they don't lag behind when
    // scrolled to
    var nextEntranceIndex = 0
    fun entranceIndex() = nextEntranceIndex++.coerceAtMost(MAX_ENTRANCE_INDEX)
    // in the grid, a card across a wide grid would leave a lot of empty space next to its content
    val cardWidth = Modifier.wrapContentWidth(Alignment.Start).widthIn(max = MaxContentWidth)
    LazyVerticalGrid(
      state = gridState,
      columns = if (grid) BookGridCells else GridCells.Adaptive(104.dp),
      contentPadding =
        PaddingValues(
          start = horizontalPadding,
          end = horizontalPadding,
          // room for the Continue listening card's glow, which the grid would cut off
          top = 24.dp,
          // room to scroll the last books above the floating play button or toolbar
          bottom = if (viewState.playButtonState != null || selection != null) 104.dp else 24.dp,
        ),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (viewState.showStoragePermissionBugCard) {
        val index = entranceIndex()
        item(span = { GridItemSpan(maxLineSpan) }) {
          PermissionBugCard(onPermissionBugCardClick, cardWidth.entrance(entrance, index))
        }
      }
      val greetingIndex = entranceIndex()
      if (viewState.coverFlow.isEmpty()) item(key = "greeting", span = { GridItemSpan(maxLineSpan) }, contentType = "greeting") {
        LibraryGreeting(
          inProgressCount = viewState.inProgressCount,
          listenedThisWeek = viewState.listenedThisWeek,
          onListeningClick = onListeningClick,
          modifier =
            Modifier.entrance(entrance, greetingIndex)
              .padding(top = 16.dp, bottom = 20.dp, start = 4.dp),
        )
      }
      if (viewState.showEmptyLibrary) {
        val index = entranceIndex()
        item(span = { GridItemSpan(maxLineSpan) }) {
          EmptyLibrary(onShowFoldersClick, Modifier.entrance(entrance, index))
        }
      }
      if (viewState.coverFlow.isNotEmpty()) {
        val index = entranceIndex()
        item(key = HERO_KEY, span = { GridItemSpan(maxLineSpan) }, contentType = "coverFlow") {
          GlowCoverFlow(
            books = viewState.coverFlow,
            currentBookId = viewState.currentBookId,
            playing = viewState.playButtonState == BookOverviewViewState.PlayButtonState.Playing,
            selection = selection != null,
            onBookClick = { id -> onItemClick(listOf(id)) { onBookClick(id) } },
            onBookLongClick = onBookLongClick,
            onPlayClick = onPlayClick,
            onFocusedCoverChange = onFocusedCoverChange,
            onRewindClick = onRewindClick,
            modifier = Modifier.entrance(entrance, index),
          )
        }
        val upNextSeries = viewState.upNextSeries
        if (upNextSeries != null && viewState.upNextShelf.isNotEmpty()) {
          val upNextIndex = entranceIndex()
          item(key = "upNextShelf", span = { GridItemSpan(maxLineSpan) }, contentType = "shelf") {
            Column(Modifier.entrance(entrance, upNextIndex)) {
              Text(
                text = stringResource(R.string.series_up_next) + " · " + upNextSeries,
                style = MaterialTheme.typography.titleLargeEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 32.dp, bottom = 12.dp, start = 4.dp),
              )
              UpNextShelf(
                books = viewState.upNextShelf,
                onBookClick = { id -> onItemClick(listOf(id)) { onBookClick(id) } },
                onBookLongClick = onBookLongClick,
              )
            }
          }
        }
      } else if (hero != null) {
        val index = entranceIndex()
        item(key = HERO_KEY, span = { GridItemSpan(maxLineSpan) }, contentType = "hero") {
          ContinueListeningCard(
            book = hero.value,
            upNext = viewState.upNext,
            playing = viewState.playButtonState == BookOverviewViewState.PlayButtonState.Playing,
            onClick = { onItemClick(listOf(hero.value.id)) { onBookClick(hero.value.id) } },
            onLongClick = { onBookLongClick(hero.value.id) },
            onPlayClick = { onPlayClick(hero.value.id) },
            selected = selected(listOf(hero.value.id)),
            modifier = cardWidth.entrance(entrance, index),
          )
        }
      }
      if (viewState.showSurveyCard) {
        val index = entranceIndex()
        item(key = "survey", span = { GridItemSpan(maxLineSpan) }, contentType = "survey") {
          SurveyCard(
            onClick = onSurveyClick,
            onDismiss = onSurveyDismiss,
            modifier =
              cardWidth.entrance(entrance, index).padding(top = if (hero != null) 16.dp else 0.dp),
          )
        }
      }
      val supportCard = viewState.supportCard
      if (supportCard != null) {
        val index = entranceIndex()
        item(key = "support", span = { GridItemSpan(maxLineSpan) }, contentType = "support") {
          SupportCard(
            state = supportCard,
            onClick = onSupportCardClick,
            onDismiss = onSupportCardDismiss,
            modifier =
              cardWidth.entrance(entrance, index).padding(top = if (hero != null) 16.dp else 0.dp),
          )
        }
      }
      if (glowShelves && viewState.allSeries.isNotEmpty()) {
        item(key = "yourSeries", span = { GridItemSpan(maxLineSpan) }, contentType = "shelf") {
          Column {
            Text(
              text = stringResource(UiR.string.glow_your_series),
              style = MaterialTheme.typography.titleLargeEmphasized.bookText(),
              modifier = Modifier.padding(top = 32.dp, bottom = 12.dp, start = 4.dp),
            )
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              // edge to edge, so the cards' glows fade out instead of being cut at the grid's padding
              modifier = Modifier.bleed(horizontalPadding),
              contentPadding = PaddingValues(horizontal = horizontalPadding + 4.dp),
            ) {
              items(items = viewState.allSeries, key = { item -> item.key }) { item ->
                val glassCard =
                  Modifier.padding(vertical = 14.dp)
                    .width(ShelfTileWidth + 24.dp)
                    .glowGlass(MaterialTheme.colorScheme.primary, GlassCardShape, glow = 0.5F)
                    .padding(12.dp)
                if (item is LibraryItem.Book) {
                  GridBook(
                    book = item.state.value,
                    onBookClick = { id -> onItemClick(listOf(id)) { onBookClick(id) } },
                    onBookLongClick = onBookLongClick,
                    selected = selected(listOf(item.id)),
                    modifier = glassCard,
                  )
                }
                if (item is LibraryItem.Series) {
                  GridSeries(
                    series = item.series,
                    onClick = {
                      onItemClick(item.series.bookIds) { onSeriesClick(item.series.name) }
                    },
                    onLongClick = { onSeriesLongClick(item.series.name) },
                    selected = selected(item.series.bookIds),
                    glass = true,
                    modifier = Modifier.padding(vertical = 14.dp).width(ShelfTileWidth + 24.dp),
                  )
                }
              }
            }
          }
        }
      }
      // the Your library section below shows every book, so the sections are only for the classic
      // layout
      BookCategory.entries.filter { !glowShelves }.forEach { category ->
        val items = viewState.sections[category].orEmpty()
        if (items.isEmpty()) return@forEach
        val finished = category == BookCategory.FINISHED
        val headerIndex = entranceIndex()
        item(key = category, span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
          Header(
            category = category,
            count = items.size,
            modifier =
              Modifier.entrance(entrance, headerIndex)
                .padding(top = 32.dp, bottom = 12.dp, start = 4.dp),
          )
        }
        val itemIndexes = items.map { entranceIndex() }
        if (glowShelves) {
          val shelfIndex = itemIndexes.first()
          item(
            key = "shelf:${category.name}",
            span = { GridItemSpan(maxLineSpan) },
            contentType = "shelf",
          ) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              // edge to edge, so the cards' glows fade out instead of being cut at the grid's padding
              modifier = Modifier.entrance(entrance, shelfIndex).bleed(horizontalPadding),
              contentPadding = PaddingValues(horizontal = horizontalPadding + 4.dp),
            ) {
              items(items = items, key = { item -> item.key }) { item ->
                val itemModifier = Modifier.width(ShelfTileWidth)
                when (item) {
                  is LibraryItem.Book ->
                    GridBook(
                      book = item.state.value,
                      onBookClick = { id -> onItemClick(listOf(id)) { onBookClick(id) } },
                      onBookLongClick = onBookLongClick,
                      finished = finished,
                      selected = selected(listOf(item.id)),
                      modifier = itemModifier,
                    )
                  is LibraryItem.Series ->
                    GridSeries(
                      series = item.series,
                      onClick = {
                        onItemClick(item.series.bookIds) { onSeriesClick(item.series.name) }
                      },
                      onLongClick = { onSeriesLongClick(item.series.name) },
                      selected = selected(item.series.bookIds),
                      glass = true,
                      modifier = Modifier.padding(vertical = 14.dp).width(ShelfTileWidth + 24.dp),
                    )
                  is LibraryItem.Author ->
                    GridAuthor(
                      author = item.author,
                      onClick = {
                        onItemClick(item.author.bookIds) {
                          openedAuthor = item.key
                          onAuthorClick(item.author.name)
                        }
                      },
                      flies = item.key == openedAuthor,
                      selected = selected(item.author.bookIds),
                      onLongClick = { onAuthorLongClick(item.author) },
                      modifier = itemModifier,
                    )
                }
              }
            }
          }
        } else if (grid) {
          itemsIndexed(
            items = items,
            key = { _, item -> item.key },
            contentType = { _, item ->
              when (item) {
                is LibraryItem.Book -> "gridBook"
                is LibraryItem.Series -> "gridSeries"
                is LibraryItem.Author -> "gridAuthor"
              }
            },
          ) { index, item ->
            val itemModifier =
              Modifier.entrance(entrance, itemIndexes[index]).padding(bottom = 8.dp)
            when (item) {
              is LibraryItem.Book ->
                GridBook(
                  book = item.state.value,
                  onBookClick = { id -> onItemClick(listOf(id)) { onBookClick(id) } },
                  onBookLongClick = onBookLongClick,
                  finished = finished,
                  selected = selected(listOf(item.id)),
                  modifier = itemModifier,
                )
              is LibraryItem.Series ->
                GridSeries(
                  series = item.series,
                  onClick = {
                    onItemClick(item.series.bookIds) { onSeriesClick(item.series.name) }
                  },
                  onLongClick = { onSeriesLongClick(item.series.name) },
                  selected = selected(item.series.bookIds),
                  modifier = itemModifier,
                )
              is LibraryItem.Author ->
                GridAuthor(
                  author = item.author,
                  onClick = {
                    onItemClick(item.author.bookIds) {
                      openedAuthor = item.key
                      onAuthorClick(item.author.name)
                    }
                  },
                  flies = item.key == openedAuthor,
                  selected = selected(item.author.bookIds),
                  onLongClick = { onAuthorLongClick(item.author) },
                  modifier = itemModifier,
                )
            }
          }
        } else {
          itemsIndexed(
            items = items,
            key = { _, item -> item.key },
            contentType = { _, item ->
              when (item) {
                is LibraryItem.Book -> "listBook"
                is LibraryItem.Series -> "listSeries"
                is LibraryItem.Author -> "listAuthor"
              }
            },
          ) { index, item ->
            val shape = segmentedShape(index, items.size)
            val itemModifier =
              Modifier.entrance(entrance, itemIndexes[index]).padding(bottom = 2.dp)
            when (item) {
              is LibraryItem.Book ->
                ListBookRow(
                  book = item.state.value,
                  onBookClick = { id -> onItemClick(listOf(id)) { onBookClick(id) } },
                  onBookLongClick = onBookLongClick,
                  finished = finished,
                  shape = shape,
                  selected = selected(listOf(item.id)),
                  modifier = itemModifier,
                )
              is LibraryItem.Series ->
                ListSeriesRow(
                  series = item.series,
                  onClick = {
                    onItemClick(item.series.bookIds) { onSeriesClick(item.series.name) }
                  },
                  onLongClick = { onSeriesLongClick(item.series.name) },
                  shape = shape,
                  selected = selected(item.series.bookIds),
                  modifier = itemModifier,
                )
              is LibraryItem.Author ->
                ListAuthorRow(
                  author = item.author,
                  onClick = {
                    onItemClick(item.author.bookIds) {
                      openedAuthor = item.key
                      onAuthorClick(item.author.name)
                    }
                  },
                  flies = item.key == openedAuthor,
                  shape = shape,
                  selected = selected(item.author.bookIds),
                  onLongClick = { onAuthorLongClick(item.author) },
                  modifier = itemModifier,
                )
            }
          }
        }
      }
      if (glowShelves && viewState.allBooks.isNotEmpty()) {
        item(key = "yourLibrary", span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
          Column(Modifier.padding(top = 36.dp, bottom = 12.dp, start = 4.dp)) {
            Text(
              text = stringResource(UiR.string.glow_library_title),
              style = MaterialTheme.typography.titleLargeEmphasized.bookText(),
            )
            Spacer(Modifier.height(12.dp))
            GlowTabs(
              tabs =
                listOf(
                  stringResource(UiR.string.glow_tab_books),
                  stringResource(UiR.string.glow_tab_series),
                  stringResource(UiR.string.glow_tab_authors),
                ),
              selected = libraryTab,
              onSelect = { libraryTab = it },
            )
          }
        }
        val shown =
          when (libraryTab) {
            1 -> viewState.allSeries
            2 -> viewState.allAuthors
            else -> viewState.allBooks
          }
        itemsIndexed(
          items = shown,
          key = { _, item -> "all:${item.key}" },
          contentType = { _, item ->
            when (item) {
              is LibraryItem.Book -> "allBook"
              is LibraryItem.Series -> "allSeries"
              is LibraryItem.Author -> "allAuthor"
            }
          },
        ) { _, item ->
          val itemModifier = Modifier.padding(bottom = 12.dp)
          when (item) {
            is LibraryItem.Book ->
              GridBook(
                book = item.state.value,
                onBookClick = { id -> onItemClick(listOf(id)) { onBookClick(id) } },
                onBookLongClick = onBookLongClick,
                selected = selected(listOf(item.id)),
                modifier = itemModifier,
              )
            is LibraryItem.Series ->
              GridSeries(
                series = item.series,
                onClick = { onItemClick(item.series.bookIds) { onSeriesClick(item.series.name) } },
                onLongClick = { onSeriesLongClick(item.series.name) },
                selected = selected(item.series.bookIds),
                glass = true,
                modifier = itemModifier,
              )
            is LibraryItem.Author ->
              GridAuthor(
                author = item.author,
                onClick = {
                  onItemClick(item.author.bookIds) {
                    openedAuthor = item.key
                    onAuthorClick(item.author.name)
                  }
                },
                flies = item.key == openedAuthor,
                selected = selected(item.author.bookIds),
                onLongClick = { onAuthorLongClick(item.author) },
                modifier = itemModifier,
              )
          }
        }
      }
      // where the books were, so they can still be found weeks later
      if (viewState.hiddenBookCount > 0 && !viewState.showHiddenBooks) {
        val index = entranceIndex()
        item(
          key = "hiddenBooks",
          span = { GridItemSpan(maxLineSpan) },
          contentType = "hiddenBooks",
        ) {
          HiddenBooksButton(
            count = viewState.hiddenBookCount,
            onClick = onHiddenBooksClick,
            modifier =
              Modifier.entrance(entrance, index)
                .padding(top = 24.dp)
                .wrapContentWidth(Alignment.CenterHorizontally),
          )
        }
      }
      item(span = { GridItemSpan(maxLineSpan) }, contentType = "navigationBarSpacer") {
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
      }
    }
  }
  }
}

private const val MAX_ENTRANCE_INDEX = 6

internal const val HERO_KEY = "hero"

private val GlassCardShape = RoundedCornerShape(20.dp)

@Composable
internal fun LibraryGreeting(
  inProgressCount: Int,
  listenedThisWeek: Duration?,
  onListeningClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val greeting = remember {
    when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
      in 5..11 -> R.string.library_greeting_morning
      in 12..16 -> R.string.library_greeting_afternoon
      in 17..21 -> R.string.library_greeting_evening
      else -> R.string.library_greeting_night
    }
  }
  Column(modifier = modifier) {
    Text(
      text = stringResource(greeting),
      style = MaterialTheme.typography.displaySmallEmphasized,
    )
    val inProgress =
      if (inProgressCount > 0) {
        pluralStringResource(R.plurals.library_header_in_progress, inProgressCount, inProgressCount)
      } else {
        null
      }
    if (listenedThisWeek == null) {
      if (inProgress != null) {
        // the same height as the row below, so the books don't jump when the time loads
        Text(
          text = inProgress,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.heightIn(min = 48.dp).wrapContentHeight(),
        )
      }
      return@Column
    }
    val week =
      listenedThisWeek
        .takeIf { it.inWholeMinutes > 0 || inProgress == null }
        ?.let { stringResource(R.string.library_header_listened_this_week, listenedText(it)) }
    val emphasis =
      SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    Row(
      Modifier.heightIn(min = 48.dp)
        .clip(MaterialTheme.shapes.small)
        .clickable(role = Role.Button, onClick = onListeningClick),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text =
          buildAnnotatedString {
            if (inProgress != null) append(inProgress)
            if (inProgress != null && week != null) append(" · ")
            if (week != null) withStyle(emphasis) { append(week) }
          },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1F, fill = false),
      )
      Icon(
        painterResource(UiR.drawable.ic_chevron_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun HiddenBooksButton(
  count: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  TextButton(
    onClick = onClick,
    modifier = modifier,
    colors =
      ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
  ) {
    Icon(
      painter = painterResource(UiR.drawable.ic_visibility_off),
      contentDescription = null,
      modifier = Modifier.size(ButtonDefaults.IconSize),
    )
    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
    Text(pluralStringResource(R.plurals.library_hidden_books, count, count))
  }
}

/** Reaches [by] past the parent's padding on both sides. */
private fun Modifier.bleed(by: Dp): Modifier =
  layout { measurable, constraints ->
    val extra = if (constraints.hasBoundedWidth) by.roundToPx() * 2 else 0
    val placeable =
      measurable.measure(
        constraints.copy(
          minWidth = constraints.minWidth + extra,
          maxWidth = constraints.maxWidth + extra,
        ),
      )
    layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
  }
