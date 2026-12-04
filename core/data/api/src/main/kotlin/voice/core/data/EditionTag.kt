package voice.core.data

private val Binaural = Regex("""\s*[(\[]\s*binaural\s*[)\]]""", RegexOption.IGNORE_CASE)

/** The name without a "(Binaural)" tag, for showing. */
public fun String.withoutEditionTag(): String = Binaural.replace(this, "").trim()
