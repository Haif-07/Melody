package moe.melody.music.music

import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

enum class SourceCheckState { NOT_TESTED, PASSED, FAILED, UNSUPPORTED, INCONCLUSIVE }
enum class SourceHealth { AVAILABLE, ISSUE, UNTESTED }

data class SourceTestResult(
    val search: SourceCheckState,
    val playback: SourceCheckState,
    val checkedAt: Long,
    val durationMs: Long,
    val summary: String,
) {
    val health: SourceHealth
        get() = when {
            search == SourceCheckState.FAILED || playback == SourceCheckState.FAILED -> SourceHealth.ISSUE
            search == SourceCheckState.PASSED && playback == SourceCheckState.PASSED -> SourceHealth.AVAILABLE
            else -> SourceHealth.UNTESTED
        }

    internal fun toJson(): JSONObject = JSONObject()
        .put("search", search.name).put("playback", playback.name)
        .put("checkedAt", checkedAt).put("durationMs", durationMs).put("summary", summary)

    companion object {
        internal fun fromJson(json: JSONObject?): SourceTestResult? {
            if (json == null) return null
            return runCatching {
                SourceTestResult(
                    search = SourceCheckState.valueOf(json.getString("search")),
                    playback = SourceCheckState.valueOf(json.getString("playback")),
                    checkedAt = json.getLong("checkedAt"),
                    durationMs = json.getLong("durationMs"),
                    summary = json.getString("summary"),
                )
            }.getOrNull()
        }
    }
}

data class SourceTestProgress(
    val total: Int,
    val completed: Int = 0,
    val available: Int = 0,
    val issues: Int = 0,
    val incomplete: Int = 0,
    val activeNames: List<String> = emptyList(),
    val running: Boolean = true,
    val stopped: Boolean = false,
    val saveFailures: Int = 0,
)

/** Tests a snapshot without enabling disabled sources or resetting the playback runtime. */
internal object MusicFreeSourceTester {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _progress = MutableStateFlow<SourceTestProgress?>(null)
    val progress: StateFlow<SourceTestProgress?> = _progress
    private var job: Job? = null

    fun start(plugins: List<MusicFreePlugin>, keyword: String, searchOnly: Boolean): Boolean {
        if (job?.isActive == true || plugins.isEmpty() || keyword.isBlank()) return false
        val targets = plugins.distinctBy { it.id }
        _progress.value = SourceTestProgress(total = targets.size)
        job = scope.launch {
            val permits = Semaphore(3)
            try {
                targets.map { plugin ->
                    async {
                        permits.withPermit {
                            update { it.copy(activeNames = it.activeNames + plugin.displayName) }
                            val result = test(plugin, keyword.trim(), searchOnly)
                            val saved = MusicFreePluginStore.recordTest(plugin, result)
                            update {
                                it.copy(
                                    completed = it.completed + 1,
                                    available = it.available + if (result.health == SourceHealth.AVAILABLE) 1 else 0,
                                    issues = it.issues + if (result.health == SourceHealth.ISSUE) 1 else 0,
                                    incomplete = it.incomplete + if (result.health == SourceHealth.UNTESTED) 1 else 0,
                                    activeNames = it.activeNames - plugin.displayName,
                                    saveFailures = it.saveFailures + if (saved) 0 else 1,
                                )
                            }
                        }
                    }
                }.awaitAll()
            } finally {
                update { it.copy(running = false, activeNames = emptyList(), stopped = it.completed < it.total) }
            }
        }
        return true
    }

    fun stop() { job?.cancel() }

    private fun update(transform: (SourceTestProgress) -> SourceTestProgress) {
        _progress.value = _progress.value?.let(transform)
    }

    private suspend fun test(plugin: MusicFreePlugin, keyword: String, searchOnly: Boolean): SourceTestResult {
        val startedAt = SystemClock.elapsedRealtime()
        var search = SourceCheckState.NOT_TESTED
        var playback = SourceCheckState.NOT_TESTED
        var summary = "请求超时，请重测"
        try {
            val completed = withTimeoutOrNull(25_000L) {
                if (!MusicFreeRuntime.loadPlugin(plugin)) {
                    search = SourceCheckState.FAILED
                    summary = "音源脚本加载失败"
                    return@withTimeoutOrNull true
                }
                val supportsSearch = MusicFreeRuntime.supportsMethod(plugin.id, "search")
                if (supportsSearch == null) {
                    search = SourceCheckState.FAILED
                    summary = "读取音源能力失败，请重测"
                    return@withTimeoutOrNull true
                }
                if (!supportsSearch ||
                    (plugin.searchTypes.isNotEmpty() && "music" !in plugin.searchTypes)) {
                    search = SourceCheckState.UNSUPPORTED
                    summary = "不支持歌曲搜索"
                    return@withTimeoutOrNull true
                }
                val response = SourceApi.call(plugin, "search", keyword, 1, "music")
                if (response == null) {
                    search = SourceCheckState.FAILED
                    summary = "搜索请求失败或超时，请重测"
                    return@withTimeoutOrNull true
                }
                val songs = response.optJSONArray("data")
                if (songs == null) {
                    search = SourceCheckState.FAILED
                    summary = "搜索返回格式异常"
                    return@withTimeoutOrNull true
                }
                val candidates = (0 until songs.length()).mapNotNull { songs.optJSONObject(it) }.take(3)
                if (candidates.isEmpty()) {
                    search = SourceCheckState.INCONCLUSIVE
                    summary = "搜索无结果，换个关键词重测"
                    return@withTimeoutOrNull true
                }
                search = SourceCheckState.PASSED
                if (searchOnly) {
                    summary = "搜索可用 · 播放未测"
                    return@withTimeoutOrNull true
                }
                val supportsPlayback = MusicFreeRuntime.supportsMethod(plugin.id, "getMediaSource")
                if (supportsPlayback == null) {
                    playback = SourceCheckState.FAILED
                    summary = "搜索可用 · 读取播放能力失败"
                    return@withTimeoutOrNull true
                }
                if (!supportsPlayback) {
                    playback = SourceCheckState.UNSUPPORTED
                    summary = "搜索可用 · 不支持播放地址解析"
                    return@withTimeoutOrNull true
                }
                var resolved = false
                for (song in candidates) {
                    val media = SourceApi.media(plugin, song, 320) ?: continue
                    resolved = true
                    if (withContext(Dispatchers.IO) { HttpClient.probeMedia(media.url, media.headers, 3_000) }) {
                        playback = SourceCheckState.PASSED
                        summary = "搜索、播放地址可用"
                        return@withTimeoutOrNull true
                    }
                }
                playback = SourceCheckState.FAILED
                summary = if (resolved) "搜索可用 · 音频请求失败" else "搜索可用 · 播放地址解析失败"
                true
            }
            if (completed == null) {
                if (search == SourceCheckState.PASSED) playback = SourceCheckState.FAILED
                else search = SourceCheckState.FAILED
                summary = if (search == SourceCheckState.PASSED) "搜索可用 · 播放检测超时" else "搜索检测超时，请重测"
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            if (search == SourceCheckState.PASSED) playback = SourceCheckState.FAILED
            else search = SourceCheckState.FAILED
            summary = if (search == SourceCheckState.PASSED) "搜索可用 · 播放检测失败" else "音源检测失败，请重测"
        }
        return SourceTestResult(search, playback, System.currentTimeMillis(), SystemClock.elapsedRealtime() - startedAt, summary)
    }
}
