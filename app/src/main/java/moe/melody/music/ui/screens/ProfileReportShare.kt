package moe.melody.music.ui.screens

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import moe.melody.music.ui.utils.ReportImageShare
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Keeps capture requests separate from report layout and ordinary scrolling. */
internal class ProfileReportShareState(private val layer: GraphicsLayer, background: Color) {
    var sharing by mutableStateOf(false)
        private set
    private var captureReady by mutableStateOf<CompletableDeferred<Unit>?>(null)

    // Observe the pending capture in Draw, so requesting a frame never rebuilds the report body.
    val captureModifier = Modifier.drawWithContent {
        val ready = captureReady
        if (ready == null) drawContent()
        else {
            layer.record {
                drawRect(background)
                this@drawWithContent.drawContent()
            }
            drawLayer(layer)
            ready.complete(Unit)
        }
    }

    fun request() { sharing = true }

    suspend fun capture(): ImageBitmap {
        val drawn = CompletableDeferred<Unit>()
        captureReady = drawn
        try {
            check(withTimeoutOrNull(3_000) { drawn.await(); true } == true) { "Report was not drawn" }
            return layer.toImageBitmap()
        } finally { captureReady = null }
    }

    fun finish() {
        captureReady = null
        sharing = false
    }
}

@Composable
internal fun rememberProfileReportShare(month: YearMonth, active: Boolean,
    warmArtwork: suspend () -> Unit): ProfileReportShareState {
    val context = LocalContext.current
    val layer = rememberGraphicsLayer()
    val background = MiuixTheme.colorScheme.surface
    val foreground = MiuixTheme.colorScheme.onSurface
    val state = remember(month, layer, background) { ProfileReportShareState(layer, background) }
    val currentWarmArtwork by rememberUpdatedState(warmArtwork)
    if (state.sharing) LaunchedEffect(state, active) {
        try {
            if (!active) return@LaunchedEffect
            // Preload on demand and wait for cover fades before recording the complete body.
            currentWarmArtwork()
            delay(400)
            ReportImageShare.share(context, state.capture(), month, background.toArgb(), foreground.toArgb())
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) {
            Toast.makeText(context, "报告图片生成失败，请重试", Toast.LENGTH_SHORT).show()
        } finally { state.finish() }
    }
    return state
}
