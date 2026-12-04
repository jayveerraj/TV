package com.jayveerraj.tv.data.channels

import com.jayveerraj.tv.domain.Channel
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryTest {

    private fun channel(id: String) = Channel(id, id, "Hindi", "News", false, "https://a/$id.m3u8")

    @Test
    fun favouritesFollowTheSavedOrderWithUnsortedOnesLast() {
        val library = Library(favoriteOrder = listOf("c", "a"))

        val sorted = library.sortFavorites(listOf(channel("a"), channel("b"), channel("c")))

        assertEquals(listOf("c", "a", "b"), sorted.map { it.id })
    }
}
