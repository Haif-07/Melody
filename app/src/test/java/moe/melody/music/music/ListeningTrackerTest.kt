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

    @Test fun countsAtFifteenSecondsExactlyAndOnlyOnce() {
        val tracker = tracker()
        tracker.update("song", true, 0L, wall)
        for (elapsed in listOf(5_000L, 10_000L, 14_999L)) {
            assertEquals(0L, tracker.update("song", true, elapsed, wall + elapsed).sumOf { it.plays })
        }
        val accepted = tracker.update("song", true, 15_000L, wall + 15_000L)
        assertEquals(1L, accepted.sumOf { it.plays })
        assertEquals(wall, accepted.single().startedAtMs)
        val later = tracker.update("song", true, 20_000L, wall + 20_000L)
        assertEquals(0L, later.sumOf { it.plays })
        assertEquals(null, later.single().startedAtMs)
    }

    @Test fun accumulatesFifteenSecondsAcrossPauseAndResume() {
        val tracker = tracker()
        tracker.update("song", true, 0L, wall)
        tracker.update("song", true, 10_000L, wall + 10_000L)
        assertEquals(0L, tracker.update("song", false, 12_000L, wall + 12_000L).sumOf { it.plays })
        assertEquals(emptyList<ListeningIncrement>(), tracker.update("song", true, 60_000L, wall + 60_000L))
        assertEquals(0L, tracker.update("song", true, 62_999L, wall + 62_999L).sumOf { it.plays })
        val accepted = tracker.update("song", true, 63_000L, wall + 63_000L)
        assertEquals(1L, accepted.sumOf { it.plays })
        assertEquals(wall, accepted.single().startedAtMs)
        assertEquals(0L, tracker.update("song", true, 70_000L, wall + 70_000L).sumOf { it.plays })
    }

    @Test fun repeatStartsANewCount() {
        val tracker = tracker()
        tracker.update("song", true, 0L, wall)
        tracker.update("song", true, 5_000L, wall + 5_000L)
        tracker.update("song", true, 10_000L, wall + 10_000L)
        assertEquals(1L, tracker.update("song", true, 15_000L, wall + 15_000L, newSession = true).sumOf { it.plays })
        for (elapsed in listOf(20_000L, 25_000L)) {
            assertEquals(0L, tracker.update("song", true, elapsed, wall + elapsed).sumOf { it.plays })
        }
        val repeated = tracker.update("song", true, 30_000L, wall + 30_000L)
        assertEquals(1L, repeated.sumOf { it.plays })
        assertEquals(wall + 15_000L, repeated.single().startedAtMs)
    }

    @Test fun timeAcrossMidnightIsSplitIntoTwoDays() {
        val tracker = tracker()
        val midnight = Instant.parse("2026-12-17T16:00:00Z").toEpochMilli()
        val start = midnight - 12_000L
        tracker.update("song", true, 0L, start)
        tracker.update("song", true, 5_000L, start + 5_000L)
        tracker.update("song", true, 10_000L, start + 10_000L)
        val entries = tracker.update("song", false, 15_000L, midnight + 3_000L)
        assertEquals(listOf("2026-12-17", "2026-12-18"), entries.map { it.day })
        assertEquals(listOf(2_000L, 3_000L), entries.map { it.durationMs })
        assertEquals(listOf(0L, 1L), entries.map { it.plays })
        assertEquals(listOf(null, start), entries.map { it.startedAtMs })
    }

    @Test fun switchingTracksCreditsTheOldTrackAndKeepsSourcesSeparate() {
        val tracker = tracker()
        tracker.update("source-a:song", true, 0L, wall)
        tracker.update("source-a:song", true, 5_000L, wall + 5_000L)
        tracker.update("source-a:song", true, 10_000L, wall + 10_000L)
        val old = tracker.update("source-b:song", true, 15_000L, wall + 15_000L)
        assertEquals("source-a:song", old.single().trackKey)
        assertEquals(1L, old.single().plays)
        tracker.update("source-b:song", true, 20_000L, wall + 20_000L)
        tracker.update("source-b:song", true, 25_000L, wall + 25_000L)
        val next = tracker.update("source-b:song", false, 30_000L, wall + 30_000L)
        assertEquals("source-b:song", next.single().trackKey)
        assertEquals(1L, next.single().plays)
    }

    @Test fun skippingBeforeFifteenSecondsDoesNotCarryTimeToNextSong() {
        val tracker = tracker()
        tracker.update("first", true, 0L, wall)
        tracker.update("first", true, 5_000L, wall + 5_000L)
        tracker.update("first", true, 10_000L, wall + 10_000L)
        assertEquals(0L, tracker.update("second", true, 14_999L, wall + 14_999L).sumOf { it.plays })
        assertEquals(0L, tracker.update("second", true, 15_000L, wall + 15_000L).sumOf { it.plays })
        assertEquals(0L, tracker.update("second", false, 24_999L, wall + 24_999L).sumOf { it.plays })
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
