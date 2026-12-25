package com.music.bitchord.data

import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.Song

/** Opt-in recommendation filter using exact artist channel IDs from the bundled community list. */
object AiMusicFilter {
    @Volatile var enabled = false
    @Volatile private var artistIds = emptySet<String>()
    private val channelId = Regex("UC[A-Za-z0-9_-]{22}")

    fun install(ids: Iterable<String>) {
        artistIds = ids.filter { channelId.matches(it) }.toSet()
    }

    fun blocked(vararg ids: String?): Boolean = enabled && ids.any { it in artistIds }

    fun songs(songs: List<Song>): List<Song> = if (!enabled) songs else songs.filterNot {
        blocked(it.artistId, *it.artists.map { artist -> artist.browseId }.toTypedArray())
    }

    fun shelves(shelves: List<HomeShelf>): List<HomeShelf> = if (!enabled) shelves else shelves.mapNotNull { shelf ->
        val items = shelf.items.filterNot { blocked(it.browseId, *it.artistIds.toTypedArray()) }
        if (items.isEmpty()) null else shelf.copy(items = items)
    }
}
