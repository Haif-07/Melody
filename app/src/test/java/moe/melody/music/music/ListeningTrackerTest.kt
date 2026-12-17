package moe.melody.music.music

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningTrackerTest {
    private val wall = Instant.parse("2026-12-17T12:00:00Z").toEpochMilli()
    private fun tracker() = ListeningTracker(ZoneId.of("Asia/Shanghai"))

    @Test fun pausedAndBufferingTimeIsExcluded() {
        val tracker = tracker()
        tracker.update("song", false, 0L, wall)
        assertEquals(emptyList<ListeningIncrement>(), tracker.update("song", true, 20_000L, wall + 20_000L))
        val played = tracker.update("song", false, 24_000L, wall + 24_000L)
        assertEquals(4_000L, played.sumOf { it.durationMs })
        assertEquals(0L, played.sumOf { it.plays })
        assertEquals(emptyList<ListeningIncrement>(), tracker.update("song", false, 60_000L, wall + 60_000L))
    }

    @Test fun countsOnceAfterFiveSecondsAcrossPauseAndResume() {
        val tracker = tracker()
        tracker.update("song", true, 0L, wall)
        tracker.update("song", false, 3_000L, wall + 3_000L)
        tracker.update("song", true, 30_000L, wall + 30_000L)
        assertEquals(1L, tracker.update("song", true, 32_000L, wall + 32_000L).sumOf { it.plays })
        assertEquals(0L, tracker.update("song", true, 40_000L, wall + 40_000L).sumOf { it.plays })
    }

    @Test fun repeatStartsANewCountWhileSeekDoesNotChangeWallTime() {
        val tracker = tracker()
        tracker.update("song", true, 0L, wall)
        assertEquals(1L, tracker.update("song", true, 6_000L, wall + 6_000L, newSession = true).sumOf { it.plays })
        assertEquals(1L, tracker.update("song", true, 12_000L, wall + 12_000L).sumOf { it.plays })
    }

    @Test fun timeAcrossMidnightIsSplitIntoTwoDays() {
        val tracker = tracker()
        val midnight = Instant.parse("2026-12-17T16:00:00Z").toEpochMilli()
        tracker.update("song", true, 0L, midnight - 3_000L)
        val entries = tracker.update("song", false, 6_000L, midnight + 3_000L)
        assertEquals(listOf("2026-12-17", "2026-12-18"), entries.map { it.day })
        assertEquals(listOf(3_000L, 3_000L), entries.map { it.durationMs })
        assertEquals(1L, entries.sumOf { it.plays })
    }

    @Test fun switchingTracksCreditsTheOldTrackAndKeepsSourcesSeparate() {
        val tracker = tracker()
        tracker.update("source-a:song", true, 0L, wall)
        val old = tracker.update("source-b:song", true, 6_000L, wall + 6_000L)
        assertEquals("source-a:song", old.single().trackKey)
        val next = tracker.update("source-b:song", false, 12_000L, wall + 12_000L)
        assertEquals("source-b:song", next.single().trackKey)
        assertEquals(1L, next.single().plays)
    }

    @Test fun longStallsAndClockResetsCannotInflateStatistics() {
        val tracker = tracker()
        tracker.update("song", true, 100L, wall)
        assertEquals(emptyList<ListeningIncrement>(), tracker.update("song", true, 90L, wall))
        assertEquals(10_000L, tracker.update("song", false, 120_000L, wall + 120_000L).sumOf { it.durationMs })
    }
}
