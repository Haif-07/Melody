package moe.melody.music.ui.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusBarAppearanceTest {
    @Test fun coveredAndOutgoingPagesCannotOverrideTheActiveOwner() {
        val state = StatusBarAppearanceState()
        state.set("artist", true)
        state.set("album", false)
        assertFalse(state.lightIcons("album", true))
        state.set("artist", false)
        assertFalse(state.lightIcons("album", true))
        state.set("artist", true)
        assertTrue(state.lightIcons("artist", false))
        state.remove("album")
        assertTrue(state.lightIcons("artist", false))
    }

    @Test fun leavingThePlayerRestoresTheAlbumInsteadOfTheGlobalTheme() {
        val state = StatusBarAppearanceState()
        state.set("album", false)
        state.set(PlayerStatusBarOwner, true)
        assertTrue(state.lightIcons(PlayerStatusBarOwner, false))
        assertFalse(state.lightIcons("album", true))
        state.remove(PlayerStatusBarOwner)
        assertFalse(state.lightIcons("album", true))
    }

    @Test fun pagesWithoutArtworkAndTheSearchOverlayFollowTheAppTheme() {
        val state = StatusBarAppearanceState()
        state.set("album", true)
        assertFalse(state.lightIcons("settings", false))
        assertTrue(state.lightIcons("settings", true))
        assertFalse(state.lightIcons(null, false))
    }
}
