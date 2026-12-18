package moe.melody.music.music

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.SystemClock
import android.util.Log
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
)

/** SQLite work stays off the player thread; checkpoints are batched every 15 seconds. */
object ListeningStatsStore {
    const val MAX_RANKED_SONGS = 10
    const val MAX_RANKED_ARTISTS = 5
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val tracker = ListeningTracker()
    private val pending = mutableMapOf<Pair<String, String>, Pending>()
    private var lastSong: Song? = null
    private var lastFlushMs = 0L
    private lateinit var database: StatsDatabase
    private val _stats = MutableStateFlow(ListeningStats())
    val stats: StateFlow<ListeningStats> = _stats

    fun init(context: Context) {
        database = StatsDatabase(context.applicationContext)
        refresh()
    }

    fun refresh() {
        if (!::database.isInitialized) return
        flush(SystemClock.elapsedRealtime())
        scope.launch { runCatching { publish(database.readableDatabase) }.onFailure { Log.e("ListeningStats", "Read failed", it) } }
    }

    fun updatePlayback(song: Song?, playing: Boolean, newSession: Boolean = false) {
        if (!::database.isInitialized) return
        val now = SystemClock.elapsedRealtime()
        val key = song?.let { "${it.source}\u0000${it.id}" }
        val increments = tracker.update(key, playing, now, System.currentTimeMillis(), newSession)
        val previous = lastSong
        if (previous != null) increments.forEach { increment ->
            val entryKey = increment.trackKey to increment.day
            val entry = pending.getOrPut(entryKey) { Pending(previous, increment.day) }
            entry.durationMs += increment.durationMs
            entry.plays += increment.plays
        }
        val changed = lastSong?.let { "${it.source}\u0000${it.id}" } != key
        lastSong = song
        if (!playing || changed || newSession || now - lastFlushMs >= 15_000L) flush(now)
    }

    private fun flush(now: Long) {
        if (pending.isEmpty()) return
        val batch = pending.values.map { it.copy() }
        pending.clear()
        lastFlushMs = now
        scope.launch {
            var committed = false
            try {
                val db = database.writableDatabase
                db.beginTransaction()
                try {
                    batch.forEach { entry ->
                        val key = "${entry.song.source}\u0000${entry.song.id}"
                        db.execSQL("INSERT OR IGNORE INTO tracks(track_key, song, duration_ms, plays) VALUES (?, ?, 0, 0)",
                            arrayOf(key, entry.song.toJson().toString()))
                        db.execSQL("UPDATE tracks SET song = ?, duration_ms = duration_ms + ?, plays = plays + ? WHERE track_key = ?",
                            arrayOf<Any>(entry.song.toJson().toString(), entry.durationMs, entry.plays, key))
                        db.execSQL("INSERT OR IGNORE INTO days(day, duration_ms, plays) VALUES (?, 0, 0)", arrayOf(entry.day))
                        db.execSQL("UPDATE days SET duration_ms = duration_ms + ?, plays = plays + ? WHERE day = ?",
                            arrayOf<Any>(entry.durationMs, entry.plays, entry.day))
                        entry.song.artists.filter { it.isNotBlank() && it != "未知艺术家" }.distinct().forEach { artist ->
                            db.execSQL("INSERT OR IGNORE INTO artists(name, duration_ms) VALUES (?, 0)", arrayOf(artist))
                            db.execSQL("UPDATE artists SET duration_ms = duration_ms + ? WHERE name = ?", arrayOf<Any>(entry.durationMs, artist))
                        }
                    }
                    db.setTransactionSuccessful()
                } finally { db.endTransaction() }
                committed = true
                publish(db)
            } catch (failure: Exception) {
                Log.e("ListeningStats", "Checkpoint failed", failure)
                if (!committed) withContext(Dispatchers.Main) {
                    batch.forEach { entry ->
                        val key = "${entry.song.source}\u0000${entry.song.id}" to entry.day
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
        db.rawQuery("SELECT COALESCE(SUM(duration_ms), 0), COALESCE(SUM(plays), 0), COUNT(*) FROM tracks WHERE plays > 0 OR duration_ms > 0", null).use {
            if (it.moveToFirst()) { duration = it.getLong(0); plays = it.getLong(1); unique = it.getInt(2) }
        }
        val today = LocalDate.now()
        val days = (6 downTo 0).associate { offset ->
            val day = today.minusDays(offset.toLong())
            day.toString() to ListeningDay(day)
        }.toMutableMap()
        db.rawQuery("SELECT day, duration_ms, plays FROM days WHERE day >= ? ORDER BY day", arrayOf(today.minusDays(6).toString())).use {
            while (it.moveToNext()) {
                val key = it.getString(0)
                if (key in days) days[key] = ListeningDay(LocalDate.parse(key), it.getLong(1), it.getLong(2))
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
        _stats.value = ListeningStats(duration, plays, unique, listeningDays, days.values.toList(), tracks, artists)
    }

    private data class Pending(val song: Song, val day: String, var durationMs: Long = 0L, var plays: Long = 0L)

    private class StatsDatabase(context: Context) : SQLiteOpenHelper(context, "listening_stats.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE tracks(track_key TEXT PRIMARY KEY, song TEXT NOT NULL, duration_ms INTEGER NOT NULL, plays INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE days(day TEXT PRIMARY KEY, duration_ms INTEGER NOT NULL, plays INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE artists(name TEXT PRIMARY KEY, duration_ms INTEGER NOT NULL)")
        }
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }
}
