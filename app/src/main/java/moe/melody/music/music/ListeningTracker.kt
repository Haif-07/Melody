package moe.melody.music.music

import java.time.Instant
import java.time.ZoneId

internal data class ListeningIncrement(
    val trackKey: String,
    val day: String,
    val durationMs: Long,
    val plays: Long,
)

/** Measures time actually spent playing, independently of seeking and playback speed. */
internal class ListeningTracker(private val zone: ZoneId = ZoneId.systemDefault()) {
    private var trackKey: String? = null
    private var playing = false
    private var lastElapsedMs = 0L
    private var sessionDurationMs = 0L
    private var counted = false

    fun update(
        key: String?,
        isPlaying: Boolean,
        elapsedMs: Long,
        wallTimeMs: Long,
        newSession: Boolean = false,
    ): List<ListeningIncrement> {
        val oldKey = trackKey
        val duration = if (playing && oldKey != null) {
            (elapsedMs - lastElapsedMs).coerceIn(0L, 10_000L)
        } else 0L
        val increments = mutableListOf<ListeningIncrement>()
        if (duration > 0L && oldKey != null) {
            sessionDurationMs += duration
            val play = !counted && sessionDurationMs >= 30_000L
            if (play) counted = true
            var cursor = wallTimeMs - duration
            while (cursor < wallTimeMs) {
                val day = Instant.ofEpochMilli(cursor).atZone(zone).toLocalDate()
                val end = minOf(wallTimeMs, day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
                increments += ListeningIncrement(oldKey, day.toString(), end - cursor,
                    if (play && end == wallTimeMs) 1L else 0L)
                cursor = end
            }
        }
        if (oldKey != key || newSession) {
            sessionDurationMs = 0L
            counted = false
        }
        trackKey = key
        playing = key != null && isPlaying
        lastElapsedMs = elapsedMs
        return increments
    }
}
