package moe.melody.music.music

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryModuleTest {
    @Test fun missingOrderUsesAllModulesInDefaultOrder() {
        assertEquals(LibraryModule.entries.toList(), LibraryModule.decodeOrder(null))
        assertEquals(emptyList<LibraryModule>(), LibraryModule.decodeKeys(null))
    }

    @Test fun savedOrderSurvivesReload() {
        val order = LibraryModule.entries.reversed()
        assertEquals(order, LibraryModule.decodeOrder(order.joinToString(",") { it.key }))
    }

    @Test fun unknownAndDuplicateKeysDoNotLoseValidOrder() {
        assertEquals(listOf(LibraryModule.CLOUD_SONGS, LibraryModule.RECENT, LibraryModule.ALBUM_SHELF,
            LibraryModule.PLAYLISTS, LibraryModule.FOLLOWED_ARTISTS, LibraryModule.LOCAL_SONGS),
            LibraryModule.decodeOrder("cloud_songs,unknown,cloud_songs,recent"))
    }

    @Test fun visibilityDoesNotChangeSavedOrder() {
        val order = LibraryModule.entries.reversed()
        val hidden = setOf(LibraryModule.RECENT, LibraryModule.ALBUM_SHELF)
        val visible = order.filterNot { it in hidden }
        assertEquals(visible, LibraryModule.decodeKeys(visible.joinToString(",") { it.key }))
        assertEquals(order, LibraryModule.decodeOrder(order.joinToString(",") { it.key }))
        assertEquals(emptyList<LibraryModule>(), LibraryModule.decodeKeys(""))
    }
}
