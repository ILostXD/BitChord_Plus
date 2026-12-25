package com.music.bitchord.data

import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AiMusicFilterTest {
    private val listed = "UC" + "a".repeat(22)
    private val other = "UC" + "b".repeat(22)

    private fun song(title: String, artistId: String?, featured: String? = null) = Song(
        videoId = title,
        title = title,
        artist = "",
        thumbnailUrl = null,
        artistId = artistId,
        artists = listOfNotNull(featured?.let { ArtistRef("", it) }),
    )

    @AfterTest
    fun reset() {
        AiMusicFilter.enabled = false
        AiMusicFilter.install(emptyList())
    }

    @Test
    fun `drops a listed artist as lead or feature, and a shelf it empties`() {
        AiMusicFilter.install(listOf("# a comment line", listed))
        val songs = listOf(song("lead", listed), song("feature", other, featured = listed), song("kept", other))
        val shelf = HomeShelf("Picks", listOf(ShelfItem("artist card", "", null, null, listed)))

        assertEquals(3, AiMusicFilter.songs(songs).size)

        AiMusicFilter.enabled = true
        assertEquals(listOf("kept"), AiMusicFilter.songs(songs).map { it.title })
        assertEquals(emptyList(), AiMusicFilter.shelves(listOf(shelf)))
    }
}
