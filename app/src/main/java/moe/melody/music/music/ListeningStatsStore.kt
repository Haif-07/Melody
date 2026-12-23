package moe.melody.music.music

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.SystemClock
import android.util.Log
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.melody.music.R
import org.json.JSONObject

data class ListeningDay(val date: LocalDate, val durationMs: Long = 0L, val plays: Long = 0L)
data class ListeningTrack(val song: Song, val durationMs: Long, val plays: Long)
data class ListeningArtist(val name: String, val durationMs: Long)
data class ListeningStats(
    val totalDurationMs: Long = 0L,
    val totalPlays: Long = 0L,
    val uniqueSongs: Int = 0,
    val listeningDays: Int = 0,
    val days: List<ListeningDay> = emptyList(),
    val topTracks: List<ListeningTrack> = emptyList(),
    val topArtists: List<ListeningArtist> = emptyList(),
    val allDays: List<ListeningDay> = emptyList(),
    val uniqueArtists: Int = 0,
    val artistDurationMs: Long = 0L,
)

/** SQLite work stays off the player thread; checkpoints are batched every 15 seconds. */
object ListeningStatsStore {
    const val MAX_RANKED_SONGS = 10
    const val MAX_RANKED_ARTISTS = 5
    private val io = Dispatchers.IO.limitedParallelism(1)
    private val scope = CoroutineScope(SupervisorJob() + io)
    private val tracker = ListeningTracker()
    private val pending = mutableMapOf<PendingKey, Pending>()
    private val pendingEvents = mutableListOf<ListeningEvent>()
    private var lastSong: Song? = null
    private var lastFlushMs = 0L
    private lateinit var database: StatsDatabase
    private val _stats = MutableStateFlow(ListeningStats())
    val stats: StateFlow<ListeningStats> = _stats

    fun init(context: Context) {
        database = StatsDatabase(context.applicationContext)
        refresh()
        // Development fixtures must be explicitly enabled when building a test package.
        if (!context.resources.getBoolean(R.bool.listening_demo_data)) return
        scope.launch {
            MusicLibrary.awaitReady()
            runCatching {
                val db = database.writableDatabase
                ListeningDemoData.seedOnce(context.applicationContext, db)
                publish(db)
            }.onFailure { Log.e("ListeningStats", "Demo history could not be prepared", it) }
        }
    }

    /** Removes only the marked development history; the seed stays disabled after removal. */
    suspend fun clearDemoData() = withContext(io) {
        if (!::database.isInitialized) return@withContext
        val db = database.writableDatabase
        ListeningDemoData.clear(db)
        publish(db)
    }

    fun refresh() {
        if (!::database.isInitialized) return
        flush(SystemClock.elapsedRealtime())
        scope.launch { runCatching { publish(database.readableDatabase) }.onFailure { Log.e("ListeningStats", "Read failed", it) } }
    }

    suspend fun readPeriod(start: LocalDate, end: LocalDate, includeCovers: Boolean = false,
        trackLimit: Int = 10, includeGenres: Boolean = false, includeAlbums: Boolean = false,
        includeNightEvent: Boolean = false): ListeningPeriod =
        withContext(io) {
            if (!::database.isInitialized) ListeningPeriod(start, end)
            else readListeningPeriod(database.readableDatabase, start, end, includeCovers, trackLimit,
                includeGenres, includeAlbums, includeNightEvent)
        }

    /** Comparisons need only totals; avoid decoding an entire previous period. */
    suspend fun readPeriodTotals(start: LocalDate, end: LocalDate): ListeningTotals = withContext(io) {
        if (!::database.isInitialized) return@withContext ListeningTotals(0L, 0L)
        database.readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(duration_ms), 0), COALESCE(SUM(plays), 0) FROM days WHERE day BETWEEN ? AND ?",
            arrayOf(start.toString(), end.toString()),
        ).use { cursor ->
            if (cursor.moveToFirst()) ListeningTotals(cursor.getLong(0), cursor.getLong(1)) else ListeningTotals(0L, 0L)
        }
    }

    /** Read only the selected day's totals and 24 hour buckets for its footprint sheet. */
    internal suspend fun readDayActivity(date: LocalDate): ListeningDayActivity = withContext(io) {
        if (!::database.isInitialized) return@withContext ListeningDayActivity(ListeningDay(date))
        val db = database.readableDatabase
        val args = arrayOf(date.toString())
        val day = db.rawQuery("SELECT duration_ms, plays FROM days WHERE day = ?", args).use { cursor ->
            if (cursor.moveToFirst()) ListeningDay(date, cursor.getLong(0), cursor.getLong(1)) else ListeningDay(date)
        }
        val hours = MutableList(24) { 0L }
        db.rawQuery("SELECT hour, duration_ms FROM hours WHERE day = ?", args).use { cursor ->
            while (cursor.moveToNext()) {
                val hour = cursor.getInt(0)
                if (hour in hours.indices) hours[hour] = cursor.getLong(1)
            }
        }
        ListeningDayActivity(day, hours)
    }

    suspend fun readDayTracks(day: LocalDate, offset: Int, limit: Int = 40): List<ListeningTrack> = withContext(io) {
        if (!::database.isInitialized) return@withContext emptyList()
        buildList {
            database.readableDatabase.rawQuery(
                "SELECT t.song, d.duration_ms, d.plays FROM track_days d JOIN tracks t ON t.track_key = d.track_key " +
                    "WHERE d.day = ? AND d.plays > 0 ORDER BY d.plays DESC, d.duration_ms DESC, d.track_key LIMIT ? OFFSET ?",
                arrayOf(day.toString(), limit.coerceAtLeast(1).toString(), offset.coerceAtLeast(0).toString()),
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val song = runCatching { songFromJson(JSONObject(cursor.getString(0))) }.getOrNull() ?: continue
                    add(ListeningTrack(song, cursor.getLong(1), cursor.getLong(2)))
                }
            }
        }
    }

    suspend fun readDayTrajectory(day: LocalDate, bucketCount: Int, startSecond: Int = 0,
        endSecond: Int = 86_400): List<ListeningTrajectoryGroup> = withContext(io) {
        if (!::database.isInitialized) return@withContext emptyList()
        val db = database.readableDatabase
        val zone = ZoneId.systemDefault()
        val count = bucketCount.coerceIn(1, 8)
        val first = startSecond.coerceIn(0, 86_399)
        val last = endSecond.coerceIn(first + 1, 86_400)
        val span = (last - first).toLong()
        buildList {
            repeat(count) { index ->
                val start = day.atStartOfDay().plusSeconds(first + span * index / count).atZone(zone).toInstant().toEpochMilli()
                val end = day.atStartOfDay().plusSeconds(first + span * (index + 1) / count).atZone(zone).toInstant().toEpochMilli()
                db.rawQuery("SELECT COUNT(*) FROM listening_events " +
                    "WHERE day = ? AND started_at_ms >= ? AND started_at_ms < ?",
                    arrayOf(day.toString(), start.toString(), end.toString())).use { cursor ->
                    if (cursor.moveToFirst() && cursor.getInt(0) > 0) {
                        add(ListeningTrajectoryGroup(start, end, cursor.getInt(0),
                            readEventPage(db, day, start, end, 0, 3)))
                    }
                }
            }
        }
    }

    private fun readEventPage(db: SQLiteDatabase, day: LocalDate, startMs: Long, endMs: Long,
        offset: Int, limit: Int): List<ListeningEvent> = buildList {
        db.rawQuery("SELECT event_key, song, started_at_ms FROM listening_events " +
            "WHERE day = ? AND started_at_ms >= ? AND started_at_ms < ? " +
            "ORDER BY started_at_ms, event_key LIMIT ? OFFSET ?",
            arrayOf(day.toString(), startMs.toString(), endMs.toString(),
                limit.coerceAtLeast(1).toString(), offset.coerceAtLeast(0).toString())).use { cursor ->
            while (cursor.moveToNext()) {
                val song = runCatching { songFromJson(JSONObject(cursor.getString(1))) }.getOrNull() ?: continue
                add(ListeningEvent(cursor.getString(0), song, cursor.getLong(2)))
            }
        }
    }

    fun updatePlayback(song: Song?, playing: Boolean, newSession: Boolean = false) {
        if (!::database.isInitialized) return
        val now = SystemClock.elapsedRealtime()
        val key = song?.let { "${it.source}\u0000${it.id}" }
        val increments = tracker.update(key, playing, now, System.currentTimeMillis(), newSession)
        val previous = lastSong
        if (previous != null) increments.forEach { increment ->
            val entryKey = PendingKey(increment.trackKey, increment.day, increment.hour)
            val entry = pending.getOrPut(entryKey) { Pending(previous, increment.day, increment.hour) }
            entry.durationMs += increment.durationMs
            entry.plays += increment.plays
            increment.startedAtMs?.let { startedAt ->
                pendingEvents += ListeningEvent("${increment.trackKey}\u0000$startedAt", previous, startedAt)
            }
        }
        val changed = lastSong?.let { "${it.source}\u0000${it.id}" } != key
        lastSong = song
        if (!playing || changed || newSession || pendingEvents.isNotEmpty() || now - lastFlushMs >= 15_000L) flush(now)
    }

    private fun flush(now: Long) {
        if (pending.isEmpty() && pendingEvents.isEmpty()) return
        val batch = pending.values.map { it.copy() }
        val events = pendingEvents.toList()
        pending.clear()
        pendingEvents.clear()
        lastFlushMs = now
        scope.launch {
            var committed = false
            try {
                val db = database.writableDatabase
                db.beginTransaction()
                try {
                    batch.forEach { entry ->
                        val key = "${entry.song.source}\u0000${entry.song.id}"
                        val json = entry.song.toJson().toString()
                        db.execSQL("INSERT OR IGNORE INTO tracks(track_key, song, duration_ms, plays) VALUES (?, ?, 0, 0)",
                            arrayOf(key, json))
                        db.execSQL("UPDATE tracks SET song = ?, duration_ms = duration_ms + ?, plays = plays + ? WHERE track_key = ?",
                            arrayOf<Any>(json, entry.durationMs, entry.plays, key))
                        db.execSQL("INSERT OR IGNORE INTO days(day, duration_ms, plays) VALUES (?, 0, 0)", arrayOf(entry.day))
                        db.execSQL("UPDATE days SET duration_ms = duration_ms + ?, plays = plays + ? WHERE day = ?",
                            arrayOf<Any>(entry.durationMs, entry.plays, entry.day))
                        db.execSQL("INSERT OR IGNORE INTO track_days(day, track_key, duration_ms, plays) VALUES (?, ?, 0, 0)",
                            arrayOf(entry.day, key))
                        db.execSQL("UPDATE track_days SET duration_ms = duration_ms + ?, plays = plays + ? WHERE day = ? AND track_key = ?",
                            arrayOf<Any>(entry.durationMs, entry.plays, entry.day, key))
                        db.execSQL("INSERT OR IGNORE INTO hours(day, hour, duration_ms) VALUES (?, ?, 0)",
                            arrayOf<Any>(entry.day, entry.hour))
                        db.execSQL("UPDATE hours SET duration_ms = duration_ms + ? WHERE day = ? AND hour = ?",
                            arrayOf<Any>(entry.durationMs, entry.day, entry.hour))
                        entry.song.artists.filter { it.isNotBlank() && it != "未知艺术家" }.distinct().forEach { artist ->
                            db.execSQL("INSERT OR IGNORE INTO artists(name, duration_ms) VALUES (?, 0)", arrayOf(artist))
                            db.execSQL("UPDATE artists SET duration_ms = duration_ms + ? WHERE name = ?", arrayOf<Any>(entry.durationMs, artist))
                        }
                    }
                    events.forEach { event ->
                        val day = Instant.ofEpochMilli(event.startedAtMs).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                        db.execSQL("INSERT OR IGNORE INTO listening_events(event_key, day, song, started_at_ms) VALUES (?, ?, ?, ?)",
                            arrayOf<Any>(event.id, day, event.song.toJson().toString(), event.startedAtMs))
                    }
                    db.setTransactionSuccessful()
                } finally { db.endTransaction() }
                committed = true
                publish(db)
            } catch (failure: Exception) {
                Log.e("ListeningStats", "Checkpoint failed", failure)
                if (!committed) withContext(Dispatchers.Main) {
                    pendingEvents.addAll(events)
                    batch.forEach { entry ->
                        val key = PendingKey("${entry.song.source}\u0000${entry.song.id}", entry.day, entry.hour)
                        val restored = pending.getOrPut(key) { entry.copy(durationMs = 0L, plays = 0L) }
                        restored.durationMs += entry.durationMs
                        restored.plays += entry.plays
                    }
                }
            }
        }
    }

    private fun publish(db: SQLiteDatabase) {
        var duration = 0L
        var plays = 0L
        var unique = 0
        db.rawQuery("SELECT COALESCE(SUM(duration_ms), 0), COALESCE(SUM(plays), 0), COALESCE(SUM(CASE WHEN plays > 0 THEN 1 ELSE 0 END), 0) FROM tracks WHERE plays > 0 OR duration_ms > 0", null).use {
            if (it.moveToFirst()) { duration = it.getLong(0); plays = it.getLong(1); unique = it.getInt(2) }
        }
        val today = LocalDate.now()
        val days = (6 downTo 0).associate { offset ->
            val day = today.minusDays(offset.toLong())
            day.toString() to ListeningDay(day)
        }.toMutableMap()
        val allDays = mutableListOf<ListeningDay>()
        db.rawQuery("SELECT day, duration_ms, plays FROM days ORDER BY day", null).use {
            while (it.moveToNext()) {
                val key = it.getString(0)
                val day = ListeningDay(LocalDate.parse(key), it.getLong(1), it.getLong(2))
                allDays += day
                if (key in days) days[key] = day
            }
        }
        val listeningDays = db.rawQuery("SELECT COUNT(*) FROM days WHERE duration_ms > 0", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        val tracks = mutableListOf<ListeningTrack>()
        db.rawQuery("SELECT song, duration_ms, plays FROM tracks WHERE plays > 0 ORDER BY plays DESC, duration_ms DESC, track_key ASC LIMIT $MAX_RANKED_SONGS", null).use {
            while (it.moveToNext()) {
                val song = runCatching { songFromJson(JSONObject(it.getString(0))) }.getOrNull() ?: continue
                tracks += ListeningTrack(song, it.getLong(1), it.getLong(2))
            }
        }
        val artists = mutableListOf<ListeningArtist>()
        db.rawQuery("SELECT name, duration_ms FROM artists ORDER BY duration_ms DESC, name ASC LIMIT $MAX_RANKED_ARTISTS", null).use {
            while (it.moveToNext()) artists += ListeningArtist(it.getString(0), it.getLong(1))
        }
        var uniqueArtists = 0
        var artistDurationMs = 0L
        db.rawQuery("SELECT COUNT(*), COALESCE(SUM(duration_ms), 0) FROM artists WHERE duration_ms > 0", null).use {
            if (it.moveToFirst()) { uniqueArtists = it.getInt(0); artistDurationMs = it.getLong(1) }
        }
        _stats.value = ListeningStats(duration, plays, unique, listeningDays, days.values.toList(), tracks, artists,
            allDays, uniqueArtists, artistDurationMs)
    }

    private data class PendingKey(val trackKey: String, val day: String, val hour: Int)
    private data class Pending(val song: Song, val day: String, val hour: Int,
        var durationMs: Long = 0L, var plays: Long = 0L)

    private class StatsDatabase(context: Context) : SQLiteOpenHelper(context, "listening_stats.db", null, 4) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE tracks(track_key TEXT PRIMARY KEY, song TEXT NOT NULL, duration_ms INTEGER NOT NULL, plays INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE days(day TEXT PRIMARY KEY, duration_ms INTEGER NOT NULL, plays INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE artists(name TEXT PRIMARY KEY, duration_ms INTEGER NOT NULL)")
            createDetails(db)
            createEvents(db)
        }
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) createDetails(db)
            // The record-page redesign starts a fresh, fully detailed listening history.
            // SQLiteOpenHelper runs this once, in its schema-upgrade transaction.
            if (oldVersion < 3) {
                listOf("tracks", "days", "artists", "track_days", "hours").forEach { table ->
                    db.execSQL("DELETE FROM $table")
                }
            }
            if (oldVersion < 4) createEvents(db)
        }

        private fun createDetails(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS track_days(day TEXT NOT NULL, track_key TEXT NOT NULL, duration_ms INTEGER NOT NULL, plays INTEGER NOT NULL, PRIMARY KEY(day, track_key))")
            db.execSQL("CREATE TABLE IF NOT EXISTS hours(day TEXT NOT NULL, hour INTEGER NOT NULL, duration_ms INTEGER NOT NULL, PRIMARY KEY(day, hour))")
        }

        private fun createEvents(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS listening_events(event_key TEXT PRIMARY KEY, day TEXT NOT NULL, song TEXT NOT NULL, started_at_ms INTEGER NOT NULL)")
            db.execSQL("CREATE INDEX IF NOT EXISTS listening_events_day ON listening_events(day, started_at_ms)")
        }
    }
}
