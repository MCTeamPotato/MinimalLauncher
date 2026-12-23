package me.kall.minimal.data

import android.icu.text.Transliterator
import android.util.Log

data class PinyinText(val full: String, val initials: String) {
    companion object {
        val EMPTY = PinyinText("", "")
    }
}

object PinyinIndex {
    private const val TAG = "PinyinIndex"
    private const val IDS = "Han-Latin; Latin-ASCII; Any-Lower"

    private val transliterator: Transliterator? by lazy {
        try {
            Transliterator.getInstance(IDS)
        } catch (e: Throwable) {
            Log.w(TAG, "transliterator unavailable", e)
            null
        }
    }

    fun build(label: String): PinyinText {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return PinyinText.EMPTY
        val translit = transliterator ?: return PinyinText.EMPTY
        val latin = try {
            translit.transliterate(trimmed)
        } catch (e: Throwable) {
            Log.w(TAG, "transliterate failed: " + trimmed, e)
            return PinyinText.EMPTY
        }
        val syllables = latin.split(" ", "\t", "\n").filter { it.isNotEmpty() }
        if (syllables.isEmpty()) return PinyinText.EMPTY
        val full = syllables.joinToString("").filter { it.isLetterOrDigit() }
        val initials = syllables.mapNotNull { syllable ->
            syllable.firstOrNull { it.isLetterOrDigit() }
        }.joinToString("")
        return PinyinText(full, initials)
    }
}
