package app.dpartygame

import java.text.Normalizer

/** Lower case, without accents, spaces and punctuation: "Forlì" and "forli" are the same word. */
internal fun plain(word: String): String =
    Normalizer.normalize(word, Normalizer.Form.NFD).filter(Char::isLetterOrDigit).lowercase()

internal fun clean(text: String, length: Int): String = text.replace(Regex("\\s+"), " ").take(length)
