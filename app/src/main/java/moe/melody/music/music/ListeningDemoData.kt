package moe.melody.music.music

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random

/** Explicitly requested development data. Contributions are tracked independently of real plays. */
internal object ListeningDemoData {
    const val SOURCE = "listening-demo"
    private const val SEED = "record-page-v1"

    fun seedOnce(context: Context, db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS listening_demo_state(seed TEXT PRIMARY KEY)")
        if (db.rawQuery("SELECT 1 FROM listening_demo_state WHERE seed = ?", arrayOf(SEED)).use { it.moveToFirst() }) return
        db.execSQL("CREATE TABLE IF NOT EXISTS listening_demo_tracks(day TEXT NOT NULL, track_key TEXT NOT NULL, duration_ms INTEGER NOT NULL, plays INTEGER NOT NULL, PRIMARY KEY(day, track_key))")
        db.execSQL("CREATE TABLE IF NOT EXISTS listening_demo_hours(day TEXT NOT NULL, hour INTEGER NOT NULL, duration_ms INTEGER NOT NULL, PRIMARY KEY(day, hour))")
        db.execSQL("CREATE TABLE IF NOT EXISTS listening_demo_artists(name TEXT PRIMARY KEY, duration_ms INTEGER NOT NULL)")
        val library = (MusicLibrary.favorites.value + MusicLibrary.history.value +
            MusicLibrary.playlists.value.flatMap { it.songs } + LocalLibrary.songs.value)
            .distinctBy { "${it.source}\u0000${it.id}" }.filter { !it.isRadio }.take(16)
        val songs = library + sampleSongs(context, 32 - library.size)
        val json = songs.map { it.toJson().toString() }
        val keys = songs.map { "${it.source}\u0000${it.id}" }
        val today = LocalDate.now()
        val now = LocalTime.now().toSecondOfDay()
        val zone = ZoneId.systemDefault()
        val random = Random(20261222)
        data class Total(var duration: Long = 0, var plays: Long = 0)
        val trackTotals = mutableMapOf<Pair<String, Int>, Total>()
        val hourTotals = mutableMapOf<Pair<String, Int>, Long>()
        val artistTotals = mutableMapOf<String, Long>()
        db.beginTransaction()
        try {
            songs.forEachIndexed { index, _ ->
                db.execSQL("INSERT OR IGNORE INTO tracks(track_key, song, duration_ms, plays) VALUES (?, ?, 0, 0)",
                    arrayOf(keys[index], json[index]))
            }
            db.compileStatement("INSERT INTO listening_events(event_key, day, song, started_at_ms) VALUES (?, ?, ?, ?)").use { event ->
                for (offset in 370 downTo 0) {
                    val day = today.minusDays(offset.toLong())
                    val date = day.toString()
                    val begin = if (offset == 0 && now < 7 * 3600) 0 else 7 * 3600
                    val end = if (offset == 0) (now - 15).coerceAtLeast(0) else 23 * 3600
                    val available = (end - begin).coerceAtLeast(0)
                    val count = minOf(if (offset < 45) 45 + random.nextInt(28) else 16 + random.nextInt(22), available / 45)
                    if (count == 0) continue
                    val slot = available / count
                    repeat(count) { index ->
                        val songIndex = if (index < minOf(count, songs.size)) (index + offset * 5) % songs.size
                            else when (random.nextInt(100)) {
                                in 0..29 -> 0
                                in 30..47 -> 1
                                in 48..60 -> 2
                                else -> random.nextInt(songs.size)
                            }
                        val second = begin + slot * index
                        val song = songs[songIndex]
                        val fullDuration = song.durationMs.takeIf { it > 15_000 } ?: 210_000L
                        val duration = minOf(fullDuration * random.nextInt(55, 101) / 100,
                            (slot - 1).coerceAtLeast(15) * 1000L).coerceAtLeast(15_000L)
                        val total = trackTotals.getOrPut(date to songIndex) { Total() }
                        total.duration += duration
                        total.plays++
                        val hourKey = date to (second / 3600)
                        hourTotals[hourKey] = (hourTotals[hourKey] ?: 0L) + duration
                        song.artists.filter { it.isNotBlank() && it != "未知艺术家" }.distinct().forEach { name ->
                            artistTotals[name] = (artistTotals[name] ?: 0L) + duration
                        }
                        event.bindString(1, "demo:$SEED:$date:$index")
                        event.bindString(2, date)
                        event.bindString(3, json[songIndex])
                        event.bindLong(4, day.atStartOfDay().plusSeconds(second.toLong()).atZone(zone).toInstant().toEpochMilli())
                        event.executeInsert()
                    }
                }
            }
            trackTotals.forEach { (entry, total) ->
                val (day, index) = entry
                val key = keys[index]
                db.execSQL("INSERT INTO listening_demo_tracks VALUES (?, ?, ?, ?)", arrayOf<Any>(day, key, total.duration, total.plays))
                db.execSQL("UPDATE tracks SET duration_ms = duration_ms + ?, plays = plays + ? WHERE track_key = ?",
                    arrayOf<Any>(total.duration, total.plays, key))
                db.execSQL("INSERT OR IGNORE INTO track_days VALUES (?, ?, 0, 0)", arrayOf(day, key))
                db.execSQL("UPDATE track_days SET duration_ms = duration_ms + ?, plays = plays + ? WHERE day = ? AND track_key = ?",
                    arrayOf<Any>(total.duration, total.plays, day, key))
                db.execSQL("INSERT OR IGNORE INTO days VALUES (?, 0, 0)", arrayOf(day))
                db.execSQL("UPDATE days SET duration_ms = duration_ms + ?, plays = plays + ? WHERE day = ?",
                    arrayOf<Any>(total.duration, total.plays, day))
            }
            hourTotals.forEach { (entry, duration) ->
                val (day, hour) = entry
                db.execSQL("INSERT INTO listening_demo_hours VALUES (?, ?, ?)", arrayOf<Any>(day, hour, duration))
                db.execSQL("INSERT OR IGNORE INTO hours VALUES (?, ?, 0)", arrayOf<Any>(day, hour))
                db.execSQL("UPDATE hours SET duration_ms = duration_ms + ? WHERE day = ? AND hour = ?", arrayOf<Any>(duration, day, hour))
            }
            artistTotals.forEach { (name, duration) ->
                db.execSQL("INSERT INTO listening_demo_artists VALUES (?, ?)", arrayOf<Any>(name, duration))
                db.execSQL("INSERT OR IGNORE INTO artists VALUES (?, 0)", arrayOf(name))
                db.execSQL("UPDATE artists SET duration_ms = duration_ms + ? WHERE name = ?", arrayOf<Any>(duration, name))
            }
            db.execSQL("INSERT INTO listening_demo_state VALUES (?)", arrayOf(SEED))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun clear(db: SQLiteDatabase) {
        val exists = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'listening_demo_tracks'", null)
            .use { it.moveToFirst() }
        if (!exists) return
        db.beginTransaction()
        try {
            db.execSQL("UPDATE track_days SET duration_ms = MAX(0, duration_ms - COALESCE((SELECT duration_ms FROM listening_demo_tracks x WHERE x.day = track_days.day AND x.track_key = track_days.track_key), 0)), plays = MAX(0, plays - COALESCE((SELECT plays FROM listening_demo_tracks x WHERE x.day = track_days.day AND x.track_key = track_days.track_key), 0))")
            db.execSQL("UPDATE tracks SET duration_ms = MAX(0, duration_ms - COALESCE((SELECT SUM(duration_ms) FROM listening_demo_tracks x WHERE x.track_key = tracks.track_key), 0)), plays = MAX(0, plays - COALESCE((SELECT SUM(plays) FROM listening_demo_tracks x WHERE x.track_key = tracks.track_key), 0))")
            db.execSQL("UPDATE days SET duration_ms = MAX(0, duration_ms - COALESCE((SELECT SUM(duration_ms) FROM listening_demo_tracks x WHERE x.day = days.day), 0)), plays = MAX(0, plays - COALESCE((SELECT SUM(plays) FROM listening_demo_tracks x WHERE x.day = days.day), 0))")
            db.execSQL("UPDATE hours SET duration_ms = MAX(0, duration_ms - COALESCE((SELECT duration_ms FROM listening_demo_hours x WHERE x.day = hours.day AND x.hour = hours.hour), 0))")
            db.execSQL("UPDATE artists SET duration_ms = MAX(0, duration_ms - COALESCE((SELECT duration_ms FROM listening_demo_artists x WHERE x.name = artists.name), 0))")
            db.delete("listening_events", "event_key LIKE ?", arrayOf("demo:$SEED:%"))
            db.execSQL("DELETE FROM tracks WHERE duration_ms = 0 AND plays = 0 AND track_key IN (SELECT track_key FROM listening_demo_tracks)")
            listOf("listening_demo_tracks", "listening_demo_hours", "listening_demo_artists").forEach { db.execSQL("DELETE FROM $it") }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    private fun sampleSongs(context: Context, count: Int): List<Song> {
        val names = listOf("落日来信", "凌晨四点", "月光海岸", "夏日回声", "城市漫游", "慢慢靠近", "沿途的风", "雨后的蓝",
            "橘色天空", "路过人间", "星河入梦", "旧日唱片", "夜色温柔", "岛屿之间", "白日漫步", "昨日重现",
            "春日列车", "风中的答案", "霓虹之下", "在海边", "独白", "晚安电台", "微光", "无声的浪",
            "流动的云", "远山", "失眠花园", "午夜派对", "不期而遇", "晴天以后", "自由落体", "黎明之前")
        val artists = listOf("林屿", "陈漫", "夏野", "蓝色星期天", "白桐", "夜航乐队", "周岸", "南风")
        val albums = listOf("晚风来信", "城市夜色", "海岸线", "夏日漫游", "微光日记", "回声之间", "春日列车", "自由生长")
        val genres = listOf("流行", "嘻哈", "电子", "摇滚", "民谣", "节奏布鲁斯", "爵士", "古典")
        val directory = File(context.filesDir, "listening-demo-artwork").apply { mkdirs() }
        return (0 until count).map { index ->
            val cover = File(directory, "$index.png")
            if (!cover.exists()) createArtwork(cover, index)
            Song("demo-$index", names[index], listOf(artists[index % artists.size]), albums[index % albums.size],
                "", "", durationMs = (165 + index * 13 % 140) * 1000L, source = SOURCE,
                cover = android.net.Uri.fromFile(cover).toString(), genres = listOf(genres[index % genres.size]))
        }
    }

    private fun createArtwork(file: File, index: Int) {
        val palette = intArrayOf(0xFFDA7649.toInt(), 0xFF486B88.toInt(), 0xFF819B82.toInt(), 0xFFB19BBB.toInt(),
            0xFFD4A755.toInt(), 0xFF3C7069.toInt(), 0xFFBC6574.toInt(), 0xFF7276A2.toInt())
        val bitmap = Bitmap.createBitmap(384, 384, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.shader = LinearGradient(0f, 0f, 384f, 384f, palette[index % palette.size],
                palette[(index + 3) % palette.size], Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, 384f, 384f, paint)
            paint.shader = null
            paint.color = Color.argb(80, 255, 244, 226)
            canvas.drawCircle(100f + index * 17 % 210, 112f + index * 23 % 180, 130f, paint)
            paint.color = Color.argb(110, 21, 34, 51)
            canvas.save()
            canvas.rotate((index * 19 % 80 - 40).toFloat(), 192f, 192f)
            canvas.drawRect(0f, 250f, 440f, 330f, paint)
            canvas.restore()
            paint.color = Color.argb(185, 255, 255, 255)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.5f
            repeat(5) { ring -> canvas.drawCircle(260f, 150f, 30f + ring * 16, paint) }
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally { bitmap.recycle() }
    }
}
