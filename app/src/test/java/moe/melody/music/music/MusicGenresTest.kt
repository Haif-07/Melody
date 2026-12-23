package moe.melody.music.music

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class MusicGenresTest {
    @Test fun normalizesAliasesAndPreservesUnrecognizedGenres() {
        assertEquals(listOf("嘻哈", "R&B", "独立音乐"), MusicGenres.normalize(listOf("HIP_HOP;Rap", "Rnb", "独立音乐")))
    }

    @Test fun dropsUnknownValuesAndStandaloneId3Codes() {
        assertEquals(listOf("摇滚"), MusicGenres.normalize(listOf("(17)Rock", "17", "unknown", "null", "未分类")))
    }

    @Test fun readsBothArrayAndNamedObjectMetadata() {
        val json = JSONObject().put("genres", JSONArray().put("Pop").put(JSONObject().put("name", "Jazz")))
            .put("style", JSONObject().put("title", "流行"))
        assertEquals(listOf("流行", "爵士"), MusicGenres.fromJson(json))
    }
}
