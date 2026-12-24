package moe.melody.music.music

data class Song(
    val id: String,
    val name: String,
    val artists: List<String>,
    val album: String,
    val picId: String,
    val lyricId: String,
    val durationMs: Long = 0L,
    val source: String = "netease",
    val cover: String = "",
    val artistIds: List<String> = emptyList(),
    val popularity: Int = 0,

    val albumId: String = "",

    val albumMid: String = "",

    val songMid: String = "",

    val localUri: String = "",
    val remotePath: String = "",

    val folderPath: String = "",

    val fileSizeBytes: Long = 0L,

    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val bitDepth: Int = 0,
    val qualityLabel: String = "",

    val addedAtMs: Long = 0L,
    val albumArtist: String = "",
    val trackNumber: Int = 0,
    val discNumber: Int = 0,
    val genres: List<String> = emptyList(),
) {
    val isLocal: Boolean get() = localUri.isNotBlank()
    val isCloud: Boolean get() = source == WebDavApi.SOURCE
    val isRadio: Boolean get() = source == ListenMoeSong.SOURCE
    val isMusicFree: Boolean get() = source.startsWith("mf@")
    val isAutoSource: Boolean get() = source == StreamApi.AUTO_SOURCE

    val isOnline: Boolean
        get() = !isLocal && !isCloud && !isRadio && id.isNotBlank()

    val platformKey: String get() = when {
        isMusicFree -> MusicFreePlatforms.normalize(
            StreamApi.overridePlatform(id).ifBlank {
                source.removePrefix("mf@").split("@").firstOrNull().orEmpty()
            },
        )
        isAutoSource -> MusicFreePlatforms.normalize(StreamApi.actualPlatform(id))
        else -> ""
    }
    val platformLabel: String get() = when {
        isMusicFree -> MusicFreePlatforms.label(
            platformKey,
            MusicFreeRuntime.parseSource(source)?.second
                ?.let { id -> MusicFreePluginStore.pluginById(id)?.name?.let { MusicFreePlatforms.label(it) } }
                .orEmpty(),
        )
        isAutoSource -> MusicFreePlatforms.label(platformKey)
        else -> ""
    }

    val isNonPrimarySource: Boolean
        get() = (isMusicFree || isAutoSource) && !MusicFreePlatforms.isPrimary(platformKey)
    val artistText: String get() = artists.joinToString(" / ").ifBlank { "未知艺术家" }
    val albumText: String get() = album.ifBlank { "未知专辑" }
    val subtitle: String get() = "$artistText - $albumText"
}

/** Source IDs occupy separate namespaces, including local and online copies. */
internal val Song.trackKey: String get() = "$source\u0000$id"

data class SongComment(
    val userName: String,
    val content: String,
    val timeMs: Long,
    val dateText: String,
    val likedCount: Int,
    val commentId: Long = 0L,
    val isHot: Boolean = false,
    val location: String = "",
)

data class CommentPage(
    val comments: List<SongComment> = emptyList(),
    val cursor: Long = 0L,
    val endReached: Boolean = false,
)

data class StreamInfo(
    val url: String,
    val durationMs: Long = 0L,
)

data class Playlist(
    val id: String,
    val name: String,
    val songs: List<Song> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val cover: String = "",
    val imported: Boolean = false,
)

data class FollowedArtist(
    val name: String,
    val id: String = "",
    val pluginId: String = "",
    val avatar: String = "",
)

data class SavedAlbum(
    val key: String,
    val name: String,
    val artist: String,
    val cover: String = "",
    val albumId: String = "",
    val albumMid: String = "",
    val pluginId: String = "",
    val songs: List<Song> = emptyList(),
    val publishDate: String = "",
    val description: String = "",
)

fun savedAlbumKey(albumId: String, albumMid: String, name: String, artist: String, pluginId: String): String =
    "$pluginId\u0000" + when {
        albumId.isNotBlank() -> "id:$albumId"
        albumMid.isNotBlank() -> "mid:$albumMid"
        else -> "name:${name.trim().lowercase(java.util.Locale.ROOT)}\u0000${artist.trim().lowercase(java.util.Locale.ROOT)}"
    }

enum class AudioQuality(val br: Int, val label: String, val bitrateText: String) {
    STANDARD(128, "标准", "128Kbps"),
    HIGH(192, "高品", "192Kbps"),
    HIGHER(320, "极高", "320Kbps"),
    LOSSLESS(999, "无损", "FLAC"),
}

enum class HomeModule(val key: String, val title: String) {
    RECOMMENDATIONS("recommend", "猜你想听"),
    PLAYLISTS("playlists", "推荐歌单"),
    RANKINGS("rankings", "排行榜");

    companion object {
        val DEFAULTS = entries.toList()
        fun ordered(modules: List<HomeModule>): List<HomeModule> {
            val required = if (RECOMMENDATIONS in modules) modules else listOf(RECOMMENDATIONS) + modules
            return required.distinct() + entries.filterNot { it in required }
        }
        fun decodeKeys(saved: String?): List<HomeModule> = saved.orEmpty().split(',')
            .mapNotNull { key -> entries.firstOrNull { it.key == key } }.distinct()
    }
}

enum class LibraryModule(val key: String, val title: String) {
    ALBUM_SHELF("album_shelf", "专辑架"),
    RECENT("recent", "最近播放"),
    PLAYLISTS("playlists", "歌单"),
    FOLLOWED_ARTISTS("followed_artists", "关注艺人"),
    LOCAL_SONGS("local_songs", "本地歌曲"),
    CLOUD_SONGS("cloud_songs", "云端歌曲");

    companion object {
        val DEFAULTS = listOf(ALBUM_SHELF, PLAYLISTS, FOLLOWED_ARTISTS, LOCAL_SONGS)

        fun ordered(modules: List<LibraryModule>): List<LibraryModule> =
            modules.distinct() + entries.filterNot { it in modules }

        fun decodeKeys(saved: String?): List<LibraryModule> = saved.orEmpty().split(',')
            .mapNotNull { key -> entries.firstOrNull { it.key == key } }.distinct()

        fun decodeOrder(saved: String?): List<LibraryModule> = ordered(decodeKeys(saved))
    }
}

data class MusicSettings(
    val quality: AudioQuality = AudioQuality.HIGH,
    val volume: Float = 1f,
    val playbackSpeed: Float = 1f,
    val bufferWaitSeconds: Int = DEFAULT_BUFFER_WAIT_SECONDS,
    val autoResume: Boolean = false,
    val radioModeEnabled: Boolean = false,
    val homeModuleOrder: List<HomeModule> = HomeModule.DEFAULTS,
    val hiddenHomeModules: Set<HomeModule> = emptySet(),
    val libraryModules: List<LibraryModule> = LibraryModule.DEFAULTS,
    val libraryModuleOrder: List<LibraryModule> = LibraryModule.entries.toList(),
    val audioFade: Boolean = true,

    val nativePreviousSwitch: Boolean = false,
    val coverCornerRadius: Float = 12f,

    val coverCircular: Boolean = false,
    val coverRotate: Boolean = false,
    val lyricCentered: Boolean = true,
    val immersiveCover: Boolean = false,
    val coverFlipAnimation: Boolean = false,

    val playerBackground: String = "texture",
    val flowStyle: String = "system",
    val lyricFontSize: Float = 24f,

    val lyricFontWeight: Int = 500,

    val dropEmptyLyricLines: Boolean = true,
    val estimatePlainLyricHighlight: Boolean = false,
    val titleCentered: Boolean = true,
    val showLyricsTranslation: Boolean = true,
    val showLyricRoman: Boolean = false,
    val lyricRomanMode: String = "replace",

    val playBarLyrics: Boolean = false,
    val playBarLyricsTranslation: Boolean = false,
    val advancedMaterial: Boolean = true,

    val dynamicColor: Boolean = false,

    val dynamicColorSource: String = DYNAMIC_COLOR_SOURCE_ARTWORK,

    val predictiveBack: Boolean = false,

    val keepScreenOn: Boolean = false,

    val equalizerGains: List<Float> = List(EQUALIZER_BAND_COUNT) { 0f },

    val equalizerPreset: Int = 0,

    val karaokeEnabled: Boolean = false,
    val karaokeStrength: Float = KARAOKE_STRENGTH_DEFAULT,

    val advancedEffectsEnabled: Boolean = false,
    val advancedEffect: Int = 0,

    val allowPlayWithOthers: Boolean = false,
    val highPrecisionOutput: Boolean = false,
    val liveLyric: Boolean = false,
    val liveLyricNotification: Boolean = false,
    val liveLyricNotificationTranslation: Boolean = false,
    val xiaomiSuperIslandEnabled: Boolean = false,
    val xiaomiSuperIslandMode: Int = 0,
    val xiaomiSuperIslandCover: Boolean = false,
    val xiaomiSuperIslandThemeColor: Boolean = false,
    val searchPluginId: String = "",
    val showSourceTags: Boolean = true,

    val fallbackSourceOnFailure: Boolean = true,
    val skipShortPreview: Boolean = false,
    val playlistPreferenceEnabled: Boolean = false,
    val playlistPreferences: List<String> = emptyList(),
    val downloadQuality: AudioQuality = AudioQuality.STANDARD,
    val downloadMetadata: Boolean = true,
    val downloadNamePattern: String = DOWNLOAD_NAME_SONG_ARTIST,
    val downloadPath: String = DEFAULT_DOWNLOAD_PATH,
    val downloadTreeUri: String = "",
    val hideSongDuration: Boolean = false,
    val hideControllerIcons: Boolean = false,
    val controllerRightIcon: String = CONTROLLER_ICON_FAVORITE,
    val webdavUrl: String = "",
    val webdavUsername: String = "",
    val webdavPassword: String = "",
    val webdavCacheWhileListening: Boolean = false,
    val webdavFullScan: Boolean = false,

    val skipShortAudio: Boolean = true,

    val shortAudioMinSeconds: Int = 30,

    val scanFolders: List<String> = emptyList(),
) {
    companion object {
        const val DEFAULT_DOWNLOAD_PATH = "/storage/emulated/0/Music/"
        const val DOWNLOAD_NAME_SONG_ARTIST = "song_artist"
        const val DOWNLOAD_NAME_ARTIST_SONG = "artist_song"
        const val DOWNLOAD_NAME_SONG = "song"
        const val CONTROLLER_ICON_FAVORITE = "favorite"
        const val CONTROLLER_ICON_CLOSE = "close"
        const val DYNAMIC_COLOR_SOURCE_ARTWORK = "artwork"
        const val DYNAMIC_COLOR_SOURCE_DESKTOP = "desktop"
        val DYNAMIC_COLOR_SOURCES = listOf(
            DYNAMIC_COLOR_SOURCE_ARTWORK,
            DYNAMIC_COLOR_SOURCE_DESKTOP,
        )
        val DYNAMIC_COLOR_SOURCE_LABELS = listOf("歌曲封面", "桌面壁纸")
        const val DEFAULT_BUFFER_WAIT_SECONDS = 15

        val PLAYLIST_PREFERENCES = listOf(
            "华语",
            "粤语",
            "欧美",
            "日语",
            "韩语",
            "流行",
            "ACG",
            "网络",
            "影视",
            "民谣",
            "电音",
            "摇滚",
            "说唱",
            "校园",
            "怀旧",
        )

        const val EQUALIZER_BAND_COUNT = 10
        const val EQUALIZER_GAIN_LIMIT = 6f
        const val EQUALIZER_GAIN_STEP = 0.5f
        const val EQUALIZER_PRESET_CUSTOM = 0
        const val KARAOKE_STRENGTH_DEFAULT = 0.85f
        val ADVANCED_EFFECT_TITLES = listOf(
            "超重低音",
            "弹性低频",
            "悦耳人声",
            "深夜轻听",
            "LiveHouse",
            "大会堂演奏厅",
        )
        val EQUALIZER_PRESET_TABS = listOf(
            "自定义",
            "摇滚",
            "爵士",
            "流行",
            "古典",
            "嘻哈",
            "布鲁斯",
            "电子音乐",
            "金属",
        )
        val EQUALIZER_PRESETS: Map<String, List<Float>> = mapOf(
            "摇滚" to listOf(4f, 1f, -2f, 0f, 0f, -2f, 0f, -2f, 1f, 4f),
            "爵士" to listOf(0f, 0f, 0f, -1f, -1f, -3f, 0f, 0f, 0f, 0f),
            "流行" to listOf(-2f, 0f, -5f, -1f, 0f, 0f, 0f, -3f, 0f, 0f),
            "古典" to listOf(0f, 0f, 0f, 0f, 1f, 3f, 1f, 6f, 2f, 6f),
            "嘻哈" to listOf(3f, 0f, -3f, 0f, 0f, -3f, 0f, 0f, 0f, 2f),
            "布鲁斯" to listOf(2f, 2f, -6f, -2f, 3f, 1f, 0f, 1f, 0f, 2f),
            "电子音乐" to listOf(3f, 1f, -1f, 0f, 0f, -3f, 0f, 0f, 0f, 0f),
            "金属" to listOf(2f, 0f, 0f, -1f, -1f, -4f, 0f, 0f, 0f, 0f),
        )

        val BUFFER_WAIT_OPTIONS = listOf(5, 10, 15, 20, 25, 30)
        val PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1f, 1.5f, 2f)
        val PLAYBACK_SPEED_LABELS = listOf("0.5×", "0.75×", "1×", "1.5×", "2×")
        val DOWNLOAD_NAME_PATTERNS = listOf(
            DOWNLOAD_NAME_SONG_ARTIST,
            DOWNLOAD_NAME_ARTIST_SONG,
            DOWNLOAD_NAME_SONG,
        )
        val DOWNLOAD_NAME_PATTERN_LABELS = listOf("歌曲名 - 歌手", "歌手 - 歌曲名", "歌曲名")
    }
}
