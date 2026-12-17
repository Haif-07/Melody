package moe.melody.music

import android.app.Application
import moe.melody.music.music.AudioFocusMonitor
import moe.melody.music.music.CoverOverrideStore
import moe.melody.music.music.FairMemoryGuard
import moe.melody.music.music.HiddenLibrary
import moe.melody.music.music.LiveLyricNotifier
import moe.melody.music.music.LocalLibrary
import moe.melody.music.music.LyricoPlugins
import moe.melody.music.music.MusicFreePluginStore
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.ListeningStatsStore
import moe.melody.music.music.StreamApi
import moe.melody.music.music.SuperIslandNotifier

class MelodyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        MusicLibrary.init(this)
        ListeningStatsStore.init(this)

        MusicFreePluginStore.load()
        StreamApi.restorePreferredSources(this)
        LyricoPlugins.load()

        LocalLibrary.init(this)
        HiddenLibrary.init(this)
        CoverOverrideStore.init(this)
        AudioFocusMonitor.init(this)
        FairMemoryGuard.init(this)
        LiveLyricNotifier.init(this)
        SuperIslandNotifier.init(this)
    }

    companion object {
        lateinit var instance: MelodyApp
            private set
    }
}
