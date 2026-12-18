package moe.melody.music.music

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileModuleTest {
    @Test fun missingSettingsUseDefaultOrder() {
        assertEquals(ProfileModule.DEFAULTS, ProfileModule.decodeOrder(null))
        assertEquals(emptyList<ProfileModule>(), ProfileModule.decodeKeys(null))
    }

    @Test fun savedOrderSurvivesReload() {
        val order = listOf(ProfileModule.SONGS, ProfileModule.ARTISTS, ProfileModule.WEEK,
            ProfileModule.OVERVIEW, ProfileModule.COLLECTION)
        assertEquals(order, ProfileModule.decodeOrder(order.joinToString(",") { it.key }))
    }

    @Test fun unknownAndDuplicateKeysDoNotLoseValidOrder() {
        assertEquals(listOf(ProfileModule.SONGS, ProfileModule.WEEK, ProfileModule.OVERVIEW,
            ProfileModule.COLLECTION, ProfileModule.ARTISTS), ProfileModule.decodeOrder("songs,unknown,songs,week"))
    }

    @Test fun hidingEveryModuleAndRestoringKeepsOrder() {
        val hidden = ProfileModule.DEFAULTS.joinToString(",") { it.key }
        assertEquals(ProfileModule.DEFAULTS.toSet(), ProfileModule.decodeKeys(hidden).toSet())
        assertEquals(emptyList<ProfileModule>(), ProfileModule.decodeKeys(""))
        assertEquals(listOf(ProfileModule.WEEK), ProfileModule.decodeKeys("unknown,week,week"))
    }
}
