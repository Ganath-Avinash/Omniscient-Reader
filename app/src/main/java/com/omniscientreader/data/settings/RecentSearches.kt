package com.omniscientreader.data.settings

/** The "recent searches" list: newest first, no repeats, at most [MAX]. Plain Kotlin so it can be unit tested. */
object RecentSearches {
    const val MAX = 8

    fun add(list: List<String>, word: String): List<String> {
        val w = word.trim().lowercase()
        return if (w.isEmpty()) list else (listOf(w) + list.filter { it != w }).take(MAX)
    }

    // Words only ever hold letters, apostrophes and hyphens (see LookupEngine.clean), so a comma is a safe separator.
    fun serialize(list: List<String>): String = list.joinToString(",")
    fun parse(stored: String?): List<String> = stored.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX)
}
