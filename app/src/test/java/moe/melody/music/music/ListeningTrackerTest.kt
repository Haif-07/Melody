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

    @Test fun countsAtThirtySecondsExactlyAndOnlyOnce() {
        val tracker = tracker()
        tracker.update("song", true, 0L, wall)
        for (elapsed in listOf(10_000L, 20_000L, 29_999L)) {
            assertEquals(0L, tracker.update("song", true, elapsed, wall + elapsed).sumOf { it.plays })
        }
        assertEquals(1L, tracker.update("song", true, 30_000L, wall + 30_000L).sumOf { it.plays })
        assertEquals(0L, tracker.update("song", true, 40_000L, wall + 40_000L).sumOf { it.plays })
    }

    @Test fun accumulatesThirtySecondsAcrossPauseAndResume() {
        val tracker = tracker()
        tracker.update("song", true, 0L, wall)
        tracker.update("song", true, 10_000L, wall + 10_000L)
        tracker.update("song", true, 20_000L, wall + 20_000L)
        assertEquals(0L, tracker.update("song", false, 25_000L, wall + 25_000L).sumOf { it.plays })
        assertEquals(emptyList<ListeningIncrement>(), tracker.update("song", true, 60_000L, wall + 60_000L))
        assertEquals(0L, tracker.update("song", true, 64_999L, wall + 64_999L).sumOf { it.plays })
        assertEquals(1L, tracker.update("song", true, 65_000L, wall + 65_000L).sumOf { it.plays })
        assertEquals(0L, tracker.update("song", true, 70_000L, wall + 70_000L).sumOf { it.plays })
    }

    @Test fun repeatStartsANewCount() {
        val tracker = tracker()
        tracker.update("song", true, 0L, wall)
        tracker.update("song", true, 10_000L, wall + 10_000L)
        tracker.update("song", true, 20_000L, wall + 20_000L)
        assertEquals(1L, tracker.update("song", true, 30_000L, wall + 30_000L, newSession = true).sumOf { it.plays })
        for (elapsed in listOf(40_000L, 50_000L)) {
            assertEquals(0L, tracker.update("song", true, elapsed, wall + elapsed).sumOf { it.plays })
        }
        assertEquals(1L, tracker.update("song", true, 60_000L, wall + 60_000L).sumOf { it.plays })
    }

    @Test fun timeAcrossMidnightIsSplitIntoTwoDays() {
        val tracker = tracker()
        val midnight = Instant.parse("2026-12-17T16:00:00Z").toEpochMilli()
        val start = midnight - 27_000L
        tracker.update("song", true, 0L, start)
        tracker.update("song", true, 10_000L, start + 10_000L)
        tracker.update("song", true, 20_000L, start + 20_000L)
        val entries = tracker.update("song", false, 30_000L, midnight + 3_000L)
        assertEquals(listOf("2026-12-17", "2026-12-18"), entries.map { it.day })
        assertEquals(listOf(7_000L, 3_000L), entries.map { it.durationMs })
        assertEquals(listOf(0L, 1L), entries.map { it.plays })
    }

    @Test fun switchingTracksCreditsTheOldTrackAndKeepsSourcesSeparate() {
        val tracker = tracker()
        tracker.update("source-a:song", true, 0L, wall)
        tracker.update("source-a:song", true, 10_000L, wall + 10_000L)
        tracker.update("source-a:song", true, 20_000L, wall + 20_000L)
        val old = tracker.update("source-b:song", true, 30_000L, wall + 30_000L)
        assertEquals("source-a:song", old.single().trackKey)
        assertEquals(1L, old.single().plays)
        tracker.update("source-b:song", true, 40_000L, wall + 40_000L)
        tracker.update("source-b:song", true, 50_000L, wall + 50_000L)
        val next = tracker.update("source-b:song", false, 60_000L, wall + 60_000L)
        assertEquals("source-b:song", next.single().trackKey)
        assertEquals(1L, next.single().plays)
    }

    @Test fun skippingBeforeThirtySecondsDoesNotCarryTimeToNextSong() {
        val tracker = tracker()
        tracker.update("first", true, 0L, wall)
        tracker.update("first", true, 10_000L, wall + 10_000L)
        tracker.update("first", true, 20_000L, wall + 20_000L)
        assertEquals(0L, tracker.update("second", true, 29_999L, wall + 29_999L).sumOf { it.plays })
        assertEquals(0L, tracker.update("second", true, 30_000L, wall + 30_000L).sumOf { it.plays })
        assertEquals(0L, tracker.update("second", false, 40_000L, wall + 40_000L).sumOf { it.plays })
    }

    @Test fun longStallsAndClockResetsCannotInflateStatistics() {
        val tracker = tracker()
        tracker.update("song", true, 100L, wall)
        assertEquals(emptyList<ListeningIncrement>(), tracker.update("song", true, 90L, wall))
        val stalled = tracker.update("song", false, 120_000L, wall + 120_000L)
        assertEquals(10_000L, stalled.sumOf { it.durationMs })
        assertEquals(0L, stalled.sumOf { it.plays })
    }
}
