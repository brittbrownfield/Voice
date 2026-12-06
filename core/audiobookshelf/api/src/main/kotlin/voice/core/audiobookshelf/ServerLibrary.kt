package voice.core.audiobookshelf

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import voice.core.data.BookId

/** What the screens around the library need to know about the books on the server. */
interface ServerLibrary {

  val syncing: StateFlow<Boolean>

  val reachability: StateFlow<ServerReachability>

  /** What the last sync found, or why it failed. Null until a sync finished. */
  val lastSync: StateFlow<SyncReport?>

  /** Server books that can't play right now: not downloaded while the server can't be reached. */
  val unavailableBooks: Flow<Set<BookId>>

  /** The libraries picked in the settings, once a sync got their names. */
  val libraries: Flow<List<PickedLibrary>>

  /**
   * Syncs with the server, unless there is no server. Without [force], a sync that is running or
   * finished less than a minute ago is enough.
   */
  fun sync(force: Boolean = false)

  suspend fun updateBook(
    bookId: BookId,
    edit: ServerBookEdit,
  ): ServerEdit
}

data class PickedLibrary(
  val id: String,
  val name: String,
)

/** Whether the server can be reached right now, as far as Voice knows. */
enum class ServerReachability {
  Unknown,
  Reachable,
  Unreachable,
}

/** What's null stays as the server has it. */
data class ServerBookEdit(
  val title: String? = null,
  val author: String? = null,
  /**
   * Replaces the series Voice shows, together with [part]. The other series the book has on the
   * server stay.
   */
  val series: String? = null,
  val part: String? = null,
)

enum class ServerEdit {
  Saved,
  NotAllowed,
  Unreachable,
  Failed,
}

/** The result of a sync. All counts are null when the sync stopped before it got them. */
data class SyncReport(
  val libraries: Int? = null,
  val itemsOnServer: Int? = null,
  val booksOnServer: Int? = null,
  val playableOnServer: Int? = null,
  val booksInVoice: Int? = null,
  val problem: String? = null,
)
