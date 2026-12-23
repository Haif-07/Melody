package moe.melody.music.music

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal data class ListeningIncrement(
    val trackKey: String,
    val day: String,
    val durationMs: Long,
    val plays: Long,
    val hour: Int = 0,
    val startedAtMs: Long? = null,
)

/** Measures time actually spent playing, independently of seeking and playback speed. */
internal class ListeningTracker(private val zone: ZoneId = ZoneId.systemDefault()) {
    private var trackKey: String? = null
    private var playing = false
    private var lastElapsedMs = 0L
    private var sessionDurationMs = 0L
    private var counted = false
    private var sessionStartedAtMs: Long? = null

    companion object {
        const val MIN_LISTENING_MS = 15_000L
    }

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
            if (sessionStartedAtMs == null) sessionStartedAtMs = wallTimeMs - duration
            sessionDurationMs += duration
            val play = !counted && sessionDurationMs >= MIN_LISTENING_MS
            if (play) counted = true
            var cursor = wallTimeMs - duration
            while (cursor < wallTimeMs) {
                val moment = Instant.ofEpochMilli(cursor).atZone(zone)
                val end = minOf(wallTimeMs, moment.truncatedTo(ChronoUnit.HOURS)
                    .plusHours(1).toInstant().toEpochMilli())
                increments += ListeningIncrement(oldKey, moment.toLocalDate().toString(), end - cursor,
                    if (play && end == wallTimeMs) 1L else 0L, moment.hour,
                    if (play && end == wallTimeMs) sessionStartedAtMs else null)
                cursor = end
            }
        }
        if (oldKey != key || newSession) {
            sessionDurationMs = 0L
            counted = false
            sessionStartedAtMs = null
        }
        trackKey = key
        playing = key != null && isPlaying
        lastElapsedMs = elapsedMs
        return increments
    }
}
