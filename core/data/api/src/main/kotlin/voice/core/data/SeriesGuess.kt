package voice.core.data

/** A series and its part read from a book's name, for books whose files don't say. */
internal data class SeriesGuess(
  val series: String,
  val part: String?,
)

// "Title: Series Name, Book 6" or "Title (Series Name #6)"
private val NamedPart =
  Regex(
    """[:(\[]\s*([^:()\[\],]+?)\s*,?\s+(?:book|volume|vol\.?|part|#)\s*(\d+(?:\.\d+)?)""",
    RegexOption.IGNORE_CASE,
  )

private val HarryPotter =
  listOf(
    listOf("philosopher", "sorcerer") to "1",
    listOf("chamber of secrets") to "2",
    listOf("prisoner of azkaban") to "3",
    listOf("goblet of fire") to "4",
    listOf("order of the phoenix") to "5",
    listOf("half-blood prince", "half blood prince") to "6",
    listOf("deathly hallows") to "7",
  )

private val SplitPart = Regex("""\bpart\s*(\d+)\b""")

internal fun guessSeries(name: String): SeriesGuess? {
  NamedPart.find(name)?.let { match ->
    return SeriesGuess(match.groupValues[1].trim(), match.groupValues[2])
  }
  val lower = name.lowercase()
  if (lower.startsWith("harry potter")) {
    val part = HarryPotter.firstOrNull { (keys, _) -> keys.any { it in lower } }?.second
    if (part != null) {
      // long books can come in two files, "Part 1" and "Part 2"
      val split = SplitPart.find(lower)?.groupValues?.get(1)
      return SeriesGuess("Harry Potter", if (split != null) "$part.$split" else part)
    }
  }
  return null
}
