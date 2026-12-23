package moe.melody.music.music

import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/** Only normalize genre/style metadata supplied by the file or music source. */
internal object MusicGenres {
    private val separator = Regex("[\\u0000;,；，/|]+")
    private val id3Code = Regex("\\(\\d+\\)")

    private val whitespace = Regex("\\s+")
    private val unknownNames = setOf("unknown", "<unknown>", "null", "none", "未知", "未分类")
    private val canonicalNames = buildMap {
        fun aliases(name: String, vararg values: String) { values.forEach { put(it, name) } }
        aliases("嘻哈", "hip hop", "hiphop", "rap", "嘻哈", "说唱")
        aliases("流行", "pop", "pop music", "c pop", "j pop", "k pop", "mandopop", "cantopop", "流行")
        aliases("摇滚", "rock", "rock music", "摇滚")
        aliases("R&B", "r&b", "rnb", "rhythm and blues", "节奏布鲁斯")
        aliases("电子", "electronic", "electronica", "edm", "电子")
        aliases("民谣", "folk", "民谣")
        aliases("爵士", "jazz", "爵士")
        aliases("古典", "classical", "古典")
        aliases("乡村", "country", "乡村")
        aliases("布鲁斯", "blues", "布鲁斯")
        aliases("金属", "metal", "重金属", "金属")
        aliases("原声", "soundtrack", "ost", "原声")
        aliases("雷鬼", "reggae", "雷鬼")
        aliases("灵魂乐", "soul", "灵魂乐")
    }

    fun normalize(values: Iterable<String>): List<String> = values.flatMap { raw ->
        separator.split(id3Code.replace(raw, " ")).mapNotNull { value ->
            val name = value.trim()
            val key = whitespace.replace(name.lowercase(Locale.ROOT).replace('_', ' ').replace('-', ' '), " ")
            if (key.isBlank() || key in unknownNames || key.toIntOrNull() != null) null
            else canonicalNames[key] ?: name
        }
    }.distinct()

    fun fromJson(json: JSONObject): List<String> {
        fun strings(value: Any?): List<String> = when (value) {
            is String -> listOf(value)
            is JSONArray -> (0 until value.length()).flatMap { strings(value.opt(it)) }
            is JSONObject -> listOf("name", "title").firstNotNullOfOrNull { field ->
                value.optString(field).takeIf { it.isNotBlank() }
            }?.let(::listOf).orEmpty()
            else -> emptyList()
        }
        return normalize(listOf("genres", "genre", "styles", "style", "musicGenre")
            .flatMap { strings(json.opt(it)) })
    }
}
