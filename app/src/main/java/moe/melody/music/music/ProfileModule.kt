package moe.melody.music.music

enum class ProfileModule(val key: String, val title: String, val summary: String) {
    OVERVIEW("overview", "听歌统计", "累计时长、播放次数与听歌天数"),
    WEEK("week", "最近七天", "每天的听歌时长"),
    COLLECTION("collection", "我的收藏", "歌曲、专辑和艺人的收藏数量"),
    ARTISTS("artists", "艺人排行", "按听歌时长排列"),
    SONGS("songs", "歌曲排行", "按播放次数排列");

    companion object {
        val DEFAULTS: List<ProfileModule> = entries.toList()

        fun ordered(modules: List<ProfileModule>): List<ProfileModule> =
            modules.distinct() + entries.filterNot { it in modules }

        fun decodeOrder(saved: String?): List<ProfileModule> = ordered(decodeKeys(saved))

        fun decodeKeys(saved: String?): List<ProfileModule> =
            saved.orEmpty().split(',').mapNotNull { key -> entries.firstOrNull { it.key == key } }.distinct()
    }
}
