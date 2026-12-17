package moe.melody.music.ui.utils

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.PerformanceHintManager
import android.os.Process
import android.view.Choreographer
import android.view.Display
import android.view.Window

object AnimationBooster {
    private const val STANDARD = 0
    private const val ELEVATED = 1
    private const val CRITICAL = 2

    private var manager: PerformanceHintManager? = null
    private var session: PerformanceHintManager.Session? = null
    private var targetNanos = 16_666_666L
    private var boostUntil = 0L
    private var level = STANDARD
    private var active = false

    private var window: Window? = null
    private var maxRefreshRate = 60f
    private var originalRefreshRate = 0f
    private var originalDisplayModeId = 0

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!active) return
            val current = session
            if (current != null) {
                val factor = when (level) {
                    CRITICAL -> 1.75f
                    ELEVATED -> 1.5f
                    else -> 1.25f
                }
                current.reportActualWorkDuration((targetNanos * factor).toLong())
            }
            if (System.nanoTime() < boostUntil) {
                Choreographer.getInstance().postFrameCallback(this)
            } else {
                current?.close()
                session = null
                active = false
                resetFrameRate()
            }
        }
    }

    fun initialize(context: Context, window: Window? = null) {
        this.window = window
        manager = context.getSystemService(PerformanceHintManager::class.java)
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = window?.decorView?.display ?: dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val currentMode = display?.mode
        maxRefreshRate = display?.supportedModes
            ?.filter { mode ->
                currentMode == null ||
                    (mode.physicalWidth == currentMode.physicalWidth &&
                        mode.physicalHeight == currentMode.physicalHeight)
            }
            ?.maxOfOrNull { it.refreshRate }
            ?.takeIf { it > 0f } ?: 60f
        targetNanos = (1_000_000_000.0 / maxRefreshRate).toLong()
        originalRefreshRate = window?.attributes?.preferredRefreshRate ?: 0f
        originalDisplayModeId = window?.attributes?.preferredDisplayModeId ?: 0
    }

    fun standard(durationMs: Long = 450L) = boost(STANDARD, durationMs)

    fun elevated(durationMs: Long = 600L) = boost(ELEVATED, durationMs)

    fun critical(durationMs: Long = 900L) = boost(CRITICAL, durationMs)

    private fun boost(requestedLevel: Int, durationMs: Long) {
        val mgr = manager
        val now = System.nanoTime()
        val until = now + durationMs * 1_000_000L
        if (active) {
            if (requestedLevel >= level) {
                level = requestedLevel
                boostUntil = maxOf(boostUntil, until)
            }
            return
        }
        level = requestedLevel
        boostUntil = until
        applyFrameRate()
        if (mgr != null) {
            session = runCatching {
                mgr.createHintSession(intArrayOf(Process.myTid()), targetNanos)
            }.getOrNull()
        }
        active = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun applyFrameRate() {
        val w = window ?: return
        try {
            val params = w.attributes
            params.preferredDisplayModeId = 0
            params.preferredRefreshRate = maxRefreshRate
            w.attributes = params
        } catch (_: Throwable) {
        }
    }

    private fun resetFrameRate() {
        val w = window ?: return
        try {
            val params = w.attributes
            params.preferredDisplayModeId = originalDisplayModeId
            params.preferredRefreshRate = originalRefreshRate
            w.attributes = params
        } catch (_: Throwable) {
        }
    }
}
