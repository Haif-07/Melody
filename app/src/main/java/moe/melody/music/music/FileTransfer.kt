package moe.melody.music.music

import android.os.SystemClock
import java.io.InputStream
import java.io.OutputStream

/** One bounded buffer; cancellation is checked even when progress is throttled. */
internal fun InputStream.copyDownloadTo(
    output: OutputStream,
    checkActive: () -> Unit = {},
    totalBytes: Long = 0L,
    onProgress: ((downloaded: Long, total: Long) -> Unit)? = null,
): Long {
    val buffer = ByteArray(64 * 1024)
    var downloaded = 0L
    var lastPublishedBytes = 0L
    var lastPublishedAt = SystemClock.elapsedRealtime()
    checkActive()
    onProgress?.invoke(0L, totalBytes)
    while (true) {
        checkActive()
        val count = read(buffer)
        if (count < 0) break
        output.write(buffer, 0, count)
        downloaded += count
        if (onProgress != null) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastPublishedAt >= 500L) {
                lastPublishedAt = now
                lastPublishedBytes = downloaded
                onProgress(downloaded, totalBytes)
            }
        }
    }
    checkActive()
    if (downloaded != lastPublishedBytes) onProgress?.invoke(downloaded, totalBytes)
    return downloaded
}
