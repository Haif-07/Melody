package moe.melody.music.music

import android.database.sqlite.SQLiteDatabase
import java.time.LocalDate
import java.util.Locale
import org.json.JSONObject

data class ListeningAlbum(val song: Song, val durationMs: Long)

/** Group statistics by album metadata; artwork sampling never uses these aliases. */
internal fun groupListeningAlbums(tracks: List<ListeningTrack>): List<ListeningAlbum> {
    val parent = IntArray(tracks.size) { it }
    fun root(index: Int): Int {
        var result = index
        while (parent[result] != result) result = parent[result]
        var current = index
        while (parent[current] != current) {
            val next = parent[current]
            parent[current] = result
            current = next
        }
        return result
    }
    val aliases = mutableMapOf<String, Int>()
    tracks.forEachIndexed { index, track ->
        val song = track.song
        val keys = buildList {
            val id = song.albumId.ifBlank { song.albumMid }
            if (id.isNotBlank()) add("id:${song.source}\u0000$id")
            val title = song.album.trim()
            if (title.isNotEmpty() && title != "未知专辑") {
                val artist = song.albumArtist.ifBlank { song.artists.firstOrNull().orEmpty() }.trim()
                add("name:${title.lowercase(Locale.ROOT)}\u0000${artist.lowercase(Locale.ROOT)}")
            }
            if (isEmpty()) add("song:${song.source}\u0000${song.id}")
        }
        keys.forEach { key ->
            aliases.putIfAbsent(key, index)?.let { previous -> parent[root(index)] = root(previous) }
        }
    }
    return tracks.indices.groupBy(::root).values.map { indices ->
        val group = indices.map(tracks::get)
        ListeningAlbum(group.maxWith(compareBy<ListeningTrack> { it.durationMs }.thenBy { it.plays }).song,
            group.sumOf { it.durationMs })
    }
}

data class ListeningEvent(val id: String, val song: Song, val startedAtMs: Long)
data class ListeningTrajectoryGroup(val startMs: Long, val endMs: Long,
    val count: Int, val preview: List<ListeningEvent>)
data class ListeningGenre(val name: String, val durationMs: Long, val songs: Int)
data class ListeningTotals(val durationMs: Long, val plays: Long)

/** Daily sheet data; loading it never decodes or ranks the day's complete song list. */
internal data class ListeningDayActivity(val day: ListeningDay, val hours: List<Long> = List(24) { 0L }) {
    val peakHour: Int? get() = hours.indices.maxByOrNull { hours[it] }?.takeIf { hours[it] > 0L }
}

data class ListeningPeriod(
    val start: LocalDate,
    val end: LocalDate,
    val days: List<ListeningDay> = emptyList(),
    val durationMs: Long = 0L,
    val plays: Long = 0L,
    val songs: Int = 0,
    val artistCount: Int = 0,
    val topTracks: List<ListeningTrack> = emptyList(),
    val topArtists: List<ListeningArtist> = emptyList(),
    val artistSongs: Map<String, Song> = emptyMap(),
    val covers: Map<LocalDate, Song> = emptyMap(),
    val hours: List<Long> = List(24) { 0L },
    val completeDetails: Boolean = true,
    val artistDurationMs: Long = 0L,
    val topAlbums: List<ListeningAlbum> = emptyList(),
    val genres: List<ListeningGenre> = emptyList(),
    val genreSongs: Int = 0,
    val latestNightEvent: ListeningEvent? = null,
) {
    val listeningDays: Int get() = days.count { it.durationMs > 0L }
}

internal fun readListeningPeriod(db: SQLiteDatabase, start: LocalDate, end: LocalDate,
    includeCovers: Boolean, trackLimit: Int, includeGenres: Boolean, includeAlbums: Boolean,
    includeNightEvent: Boolean): ListeningPeriod {
    val args = arrayOf(start.toString(), end.toString())
    val localGenres by lazy { LocalLibrary.songs.value.associate { it.id to it.genres } }
    val days = mutableListOf<ListeningDay>()
    db.rawQuery("SELECT day, duration_ms, plays FROM days WHERE day BETWEEN ? AND ? ORDER BY day", args).use {
        while (it.moveToNext()) days += ListeningDay(LocalDate.parse(it.getString(0)), it.getLong(1), it.getLong(2))
    }
    val tracks = mutableListOf<ListeningTrack>()
    val songsByKey = mutableMapOf<String, Song>()
    db.rawQuery("SELECT d.track_key, t.song, SUM(d.duration_ms), SUM(d.plays) FROM track_days d JOIN tracks t ON t.track_key = d.track_key WHERE d.day BETWEEN ? AND ? GROUP BY d.track_key ORDER BY SUM(d.plays) DESC, SUM(d.duration_ms) DESC, d.track_key", args).use {
        while (it.moveToNext()) {
            val song = runCatching { songFromJson(JSONObject(it.getString(1))) }.getOrNull() ?: continue
            val genres = if (!includeGenres) song.genres else song.genres.ifEmpty {
                if (song.isLocal) localGenres[song.id].orEmpty()
                else MusicFreeRuntime.parseSource(song.source)?.second
                    ?.let { plugin -> SourceApi.cachedItem(plugin, song.id)?.let(MusicGenres::fromJson) }.orEmpty()
            }
            val resolved = if (genres == song.genres) song else song.copy(genres = genres)
            songsByKey[it.getString(0)] = resolved
            tracks += ListeningTrack(resolved, it.getLong(2), it.getLong(3))
        }
    }
    val artistDurations = mutableMapOf<String, Long>()
    val artistSongs = mutableMapOf<String, Song>()
    val artistBestDuration = mutableMapOf<String, Long>()
    val heardTracks = tracks.filter { it.plays > 0 }
    heardTracks.forEach { track ->
        track.song.artists.filter { it.isNotBlank() && it != "未知艺术家" }.distinct().forEach { name ->
            artistDurations[name] = (artistDurations[name] ?: 0L) + track.durationMs
            if (track.durationMs > (artistBestDuration[name] ?: -1L)) {
                artistBestDuration[name] = track.durationMs
                artistSongs[name] = track.song
            }
        }
    }
    var genreSongs = 0
    val genreGroups = mutableMapOf<String, ListeningGenre>()
    if (includeGenres) heardTracks.forEach { track ->
        val names = MusicGenres.normalize(track.song.genres)
        if (names.isNotEmpty()) genreSongs++
        names.forEach { name ->
            val previous = genreGroups[name]
            genreGroups[name] = ListeningGenre(name, (previous?.durationMs ?: 0L) + track.durationMs,
                (previous?.songs ?: 0) + 1)
        }
    }
    val genres = genreGroups.values
        .sortedWith(compareByDescending<ListeningGenre> { it.durationMs }.thenByDescending { it.songs }.thenBy { it.name })
    val hours = MutableList(24) { 0L }
    db.rawQuery("SELECT hour, SUM(duration_ms) FROM hours WHERE day BETWEEN ? AND ? GROUP BY hour", args).use {
        while (it.moveToNext()) it.getInt(0).takeIf { hour -> hour in hours.indices }?.let { hour ->
            hours[hour] = it.getLong(1)
        }
    }
    val covers = mutableMapOf<LocalDate, Song>()
    if (includeCovers) {
        val dailyTracks = mutableMapOf<LocalDate, MutableList<ListeningTrack>>()
        // Reuse the decoded songs and the report's album grouping, so the
        // calendar also counts local/cloud copies of one album together.
        db.rawQuery("SELECT day, track_key, duration_ms, plays FROM track_days WHERE day BETWEEN ? AND ? AND duration_ms > 0 AND plays > 0 ORDER BY day, track_key", args).use {
            while (it.moveToNext()) {
                val song = songsByKey[it.getString(1)] ?: continue
                val date = LocalDate.parse(it.getString(0))
                dailyTracks.getOrPut(date) { mutableListOf() } += ListeningTrack(song, it.getLong(2), it.getLong(3))
            }
        }
        dailyTracks.forEach { (date, values) ->
            groupListeningAlbums(values).maxByOrNull { it.durationMs }?.let { covers[date] = it.song }
        }
    }
    val albums = if (includeAlbums) groupListeningAlbums(heardTracks.filter { it.durationMs > 0 })
        .sortedWith(compareByDescending<ListeningAlbum> { it.durationMs }.thenBy { it.song.albumText }) else emptyList()
    val duration = days.sumOf { it.durationMs }
    // Keep the report bounded: retrieve one late-night record, not every monthly event.
    // A 06:00 boundary places early-morning listening after the preceding evening.
    val nightEvent = if (includeNightEvent) db.rawQuery(
        "SELECT event_key, song, started_at_ms FROM listening_events WHERE day BETWEEN ? AND ? " +
            "ORDER BY ((CAST(strftime('%H', started_at_ms / 1000, 'unixepoch', 'localtime') AS INTEGER) * 3600 + " +
            "CAST(strftime('%M', started_at_ms / 1000, 'unixepoch', 'localtime') AS INTEGER) * 60 + " +
            "CAST(strftime('%S', started_at_ms / 1000, 'unixepoch', 'localtime') AS INTEGER) + 64800) % 86400) DESC, " +
            "started_at_ms DESC, event_key DESC LIMIT 1", args,
    ).use { cursor ->
        if (!cursor.moveToFirst()) null else runCatching {
            ListeningEvent(cursor.getString(0), songFromJson(JSONObject(cursor.getString(1))), cursor.getLong(2))
        }.getOrNull()
    } else null
    return ListeningPeriod(start, end, days, duration, days.sumOf { it.plays }, heardTracks.size,
        artistDurations.size, heardTracks.take(trackLimit.coerceAtLeast(0)),
        artistDurations.entries.sortedWith(compareByDescending<Map.Entry<String, Long>> { it.value }.thenBy { it.key })
            .take(10).map { ListeningArtist(it.key, it.value) },
        artistSongs, covers, hours, completeDetails = kotlin.math.abs(duration - tracks.sumOf { it.durationMs }) < 1_000L,
        artistDurationMs = artistDurations.values.sum(), topAlbums = albums,
        genres = genres, genreSongs = genreSongs, latestNightEvent = nightEvent)
}
