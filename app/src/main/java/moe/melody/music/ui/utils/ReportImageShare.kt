package moe.melody.music.ui.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import java.io.File
import moe.melody.music.ui.screens.ProfileReportPeriod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Writes an opaque report image to private cache; only the chosen recipient gets read access. */
internal object ReportImageShare {
    suspend fun share(context: Context, image: ImageBitmap, report: ProfileReportPeriod,
        background: Int, foreground: Int) {
        val captured = image.asAndroidBitmap()
        try {
            val uri = withContext(Dispatchers.IO) {
                var softwareCopy: Bitmap? = null
                var output: Bitmap? = null
                try {
                    val source = if (captured.config == Bitmap.Config.HARDWARE) {
                        checkNotNull(captured.copy(Bitmap.Config.ARGB_8888, false)).also { softwareCopy = it }
                    } else captured
                    // Limit the output width while preserving every line of the long report.
                    val width = minOf(1080, (source.width / 0.88f).roundToInt())
                    val margin = width * 0.06f
                    val bodyWidth = width - margin * 2
                    val bodyHeight = source.height * bodyWidth / source.width
                    // Keep the opening line below status-bar overlays in full-screen image viewers.
                    val topPadding = width * 0.14f
                    val footerHeight = width * 0.10f
                    val rendered = Bitmap.createBitmap(width, (topPadding + bodyHeight + footerHeight).roundToInt(),
                        Bitmap.Config.ARGB_8888)
                    output = rendered
                    val canvas = Canvas(rendered)
                    canvas.drawColor(background)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        color = foreground
                    }
                    canvas.drawBitmap(source, null, RectF(margin, topPadding,
                        margin + bodyWidth, topPadding + bodyHeight), paint)
                    paint.textSize = width * 0.026f
                    paint.alpha = 150
                    paint.textAlign = Paint.Align.CENTER
                    canvas.drawText("Melody · 我的音乐记忆", width / 2f,
                        topPadding + bodyHeight + footerHeight * 0.58f, paint)
                    val directory = File(context.cacheDir, "report_share")
                    check(directory.isDirectory || directory.mkdirs()) { "Cannot create report cache" }
                    val now = System.currentTimeMillis()
                    directory.listFiles()?.filter { it.lastModified() < now - 48 * 60 * 60 * 1000L }
                        ?.forEach { it.delete() }
                    val file = File.createTempFile("melody-report-${report.fileKey}-", ".png", directory)
                    try {
                        file.outputStream().use { check(rendered.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                        ensureActive()
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    } catch (failure: Exception) {
                        file.delete()
                        throw failure
                    }
                } finally {
                    output?.recycle()
                    softwareCopy?.recycle()
                }
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, report.subject)
                clipData = ClipData.newRawUri(report.subject, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, report.shareTitle))
        } finally {
            // This bitmap belongs to the one-shot capture, never to CoverLoader's cache.
            captured.recycle()
        }
    }
}
