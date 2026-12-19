package moe.melody.music.ui.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import moe.melody.music.music.UpdateCheckResult
import moe.melody.music.music.UpdateChecker
import moe.melody.music.music.UpdateDownload
import moe.melody.music.music.UpdateInfo

internal data class StartupUpdateState(val info: UpdateInfo? = null, val visible: Boolean = false)

/** One check per Activity session, retained across rotation and page navigation. */
internal class StartupUpdateViewModel : ViewModel() {
    private var checked = false
    var pendingDownload: UpdateInfo? = null
    private val mutableState = MutableStateFlow(StartupUpdateState())
    val state: StateFlow<StartupUpdateState> = mutableState

    fun checkOnce(context: Context) {
        if (checked) return
        checked = true
        val app = context.applicationContext
        if (!UpdateChecker.startupPromptEnabled(app)) return
        viewModelScope.launch {
            val result = try {
                UpdateChecker.check(
                    UpdateChecker.currentVersion(app),
                    UpdateChecker.includePrerelease(app),
                    UpdateChecker.simulateUpdate(app),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return@launch
            }
            if (result is UpdateCheckResult.Available && UpdateChecker.startupPromptEnabled(app) &&
                !UpdateDownload.state.value.downloading
            ) mutableState.value = StartupUpdateState(result.info, visible = true)
        }
    }

    fun dismiss() {
        mutableState.value = mutableState.value.copy(visible = false)
    }
}

