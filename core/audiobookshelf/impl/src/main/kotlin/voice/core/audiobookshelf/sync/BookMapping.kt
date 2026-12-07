package voice.core.audiobookshelf.sync

import kotlin.math.roundToLong
import kotlin.time.Instant
import voice.core.audiobookshelf.AudiobookshelfIds
import voice.core.audiobookshelf.api.AbsChapter
import voice.core.audiobookshelf.api.AbsLibraryItem
import voice.core.audiobookshelf.api.AbsSeries
import voice.core.audiobookshelf.api.AbsTrack
import voice.core.data.Book
import voice.core.data.BookContent
import voice.core.data.BookMetadata
import voice.core.data.Chapter
import voice.core.data.ChapterId
import voice.core.data.MarkData

// the durations of the tracks and the chapters don't line up to the millisecond
private const val BOUNDARY_TOLERANCE_SECONDS = 0.5

internal fun AbsLibraryItem.chapters(): List<Chapter> {
  val bookChapters = media.chapters.orEmpty().sortedBy { it.start }
  return media.tracks
    .orEmpty()
    .sortedBy { it.index }
    .withDurations(media.duration)
    .map { track ->
      val marks = track.marks(bookChapters)
      Chapter(
        id = AudiobookshelfIds.chapterId(itemId = id, trackIndex = track.index, ino = track.ino),
        name = marks.singleOrNull()?.name?.takeIf { it.isNotBlank() } ?: track.name(),
        duration = ((track.duration ?: 0.0) * 1000).roundToLong().coerceAtLeast(1),
        // tells the sync whether the item changed since it was stored
        fileLastModified = Instant.fromEpochMilliseconds(updatedAt),
        fileSize = track.metadata?.size ?: 0L,
        markData = marks,
      )
    }
}

/**
 * Fills in a missing track length: up to where the next track starts, or for the last track, up to
 * the end of the book.
 */
internal fun List<AbsTrack>.withDurations(bookDuration: Double): List<AbsTrack> =
  mapIndexed { index, track ->
    if (track.duration != null) return@mapIndexed track
    val end = getOrNull(index + 1)?.startOffset ?: bookDuration
    track.copy(duration = (end - track.startOffset).coerceAtLeast(0.0))
  }

private fun AbsTrack.marks(bookChapters: List<AbsChapter>): List<MarkData> {
  val trackStart = startOffset
  val trackEnd = startOffset + (duration ?: 0.0)
  val running = bookChapters.lastOrNull { it.start <= trackStart + BOUNDARY_TOLERANCE_SECONDS }
  val startingInside = bookChapters.filter {
    it.start > trackStart + BOUNDARY_TOLERANCE_SECONDS &&
      it.start < trackEnd - BOUNDARY_TOLERANCE_SECONDS
  }
  return buildList {
    if (running != null) {
      add(MarkData(startMs = 0, name = running.title.orEmpty()))
    }
    startingInside.forEach { chapter ->
      add(
        MarkData(
          startMs = ((chapter.start - trackStart) * 1000).roundToLong(),
          name = chapter.title.orEmpty(),
        ),
      )
    }
  }
}

private fun AbsTrack.name(): String {
  val fileName = metadata?.filename ?: title ?: return "Track $index"
  return fileName.substringBeforeLast('.').ifEmpty { fileName }
}

internal fun AbsLibraryItem.toBookContent(
  chapters: List<Chapter>,
  existing: BookContent?,
  previousChapters: List<Chapter> = emptyList(),
): BookContent {
  val chapterIds = chapters.map { it.id }
  val metadata = media.metadata
  val series = metadata.series?.shown(existing?.metadata?.series)
  val position =
    existing?.let { content ->
      if (content.currentChapter in chapterIds) {
        BookPosition(content.currentChapter, content.positionInChapter)
      } else {
        // the server replaced the files, the place in the book stays
        previousChapters
          .positionInBook(content.currentChapter, content.positionInChapter)
          ?.let(chapters::positionAt)
      }
    } ?: BookPosition(chapterIds.first(), 0L)
  return BookContent(
    id = AudiobookshelfIds.bookId(id),
    playbackSpeed = existing?.playbackSpeed ?: 1F,
    skipSilence = existing?.skipSilence ?: false,
    isActive = true,
    lastPlayedAt = existing?.lastPlayedAt ?: Instant.fromEpochMilliseconds(0),
    addedAt = existing?.addedAt ?: Instant.fromEpochMilliseconds(addedAt),
    chapters = chapterIds,
    currentChapter = position.chapterId,
    positionInChapter =
      position.positionInChapter.coerceIn(
        0,
        chapters.first { it.id == position.chapterId }.duration,
      ),
    gain = existing?.gain ?: 0F,
    metadata =
      BookMetadata(
        name = metadata.title?.takeIf { it.isNotBlank() } ?: chapters.first().name ?: id,
        author = metadata.authorName?.takeIf { it.isNotBlank() },
        album = null,
        title = null,
        genre = metadata.genres.joinToString(", ").takeIf { it.isNotBlank() },
        narrator = metadata.narratorName?.takeIf { it.isNotBlank() },
        series =
          series?.name?.takeIf { it.isNotBlank() }
            ?: metadata.seriesName?.takeIf { it.isNotBlank() },
        part = series?.sequence?.takeIf { it.isNotBlank() },
        cover = existing?.metadata?.cover,
        fileLastModified = null,
      ),
    serverLibraryId = libraryId,
    markedCompletedAt = existing?.markedCompletedAt,
    startedBeforeMark = existing?.startedBeforeMark ?: false,
  )
}

// the server puts a series it just got last, so the one a listener gave the book stays while the
// server has it.
// The server matches series names ignoring case and keeps the spelling it had.
internal fun List<AbsSeries>.shown(current: String?): AbsSeries? {
  return firstOrNull { it.name.equals(current, ignoreCase = true) } ?: firstOrNull()
}

internal data class BookPosition(
  val chapterId: ChapterId,
  val positionInChapter: Long,
)

internal fun Book.positionAt(positionMs: Long): BookPosition = chapters.positionAt(positionMs)

internal fun List<Chapter>.positionAt(positionMs: Long): BookPosition {
  var remaining = positionMs.coerceIn(0, sumOf { it.duration })
  forEachIndexed { index, chapter ->
    if (remaining < chapter.duration || index == lastIndex) {
      return BookPosition(chapter.id, remaining.coerceAtMost(chapter.duration))
    }
    remaining -= chapter.duration
  }
  error("A book always has chapters")
}

internal fun List<Chapter>.positionInBook(
  chapterId: ChapterId,
  positionInChapter: Long,
): Long? {
  if (none { it.id == chapterId }) return null
  return takeWhile { it.id != chapterId }.sumOf { it.duration } + positionInChapter
}

// the server's line, as it resets a finished book to its start when it's told the book isn't
// finished
internal const val FINISHED_REMAINING_MS = 10_000L

internal val Book.isFinished: Boolean
  get() = position > 0 && duration - position < FINISHED_REMAINING_MS
