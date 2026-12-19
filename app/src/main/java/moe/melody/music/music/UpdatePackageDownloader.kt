package moe.melody.music.music

import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException
import java.util.zip.ZipFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Request

/** Validates a staged APK before publishing it to Downloads. Progress runs on IO. */
internal object UpdatePackageDownloader {
    private const val DOWNLOAD_MIRROR = "https://v4.gh-proxy.com/"
    private const val USER_AGENT = "Melody-Android"
    private val downloadClient by lazy { HttpClient.clientFor(readMs = 30_000, writeMs = 30_000) }

    suspend fun download(
        context: Context,
        url: String,
        displayName: String,
        expectedBytes: Long = 0L,
        onProgress: (downloaded: Long, total: Long) -> Unit,
    ): Uri? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var temporary: File? = null
        var target: Uri? = null
        var committed = false
        try {
            val staged = File.createTempFile("melody-update-", ".apk", context.cacheDir)
            temporary = staged
            val request = Request.Builder()
                .url(mirrorUrl(url))
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
                val body = response.body() ?: throw IOException("下载内容为空")
                val contentLength = body.contentLength()
                if (expectedBytes > 0L && contentLength > 0L && contentLength != expectedBytes) {
                    throw InvalidUpdatePackageException("更新包大小不符，请重新下载")
                }
                val total = expectedBytes.takeIf { it > 0L } ?: contentLength.coerceAtLeast(0L)
                val downloadContext = currentCoroutineContext()
                val done = body.byteStream().use { input ->
                    staged.outputStream().use { output ->
                        input.copyDownloadTo(output, { downloadContext.ensureActive() }, total, onProgress)
                    }
                }
                if (done == 0L || staged.length() != done ||
                    (contentLength > 0L && done != contentLength) ||
                    (expectedBytes > 0L && done != expectedBytes)
                ) throw InvalidUpdatePackageException("更新包不完整，请重新下载")
            }
            currentCoroutineContext().ensureActive()
            validatePackage(context, staged)
            currentCoroutineContext().ensureActive()
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null
            target = uri
            val publishContext = currentCoroutineContext()
            val copied = staged.inputStream().use { input ->
                (resolver.openOutputStream(uri) ?: throw IOException("无法保存更新包")).use { output ->
                    input.copyDownloadTo(output, { publishContext.ensureActive() })
                }
            }
            if (copied != staged.length()) throw IOException("无法完整保存更新包")
            currentCoroutineContext().ensureActive()
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            if (resolver.update(uri, values, null, null) <= 0) throw IOException("无法保存更新包")
            committed = true
            uri
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (invalid: InvalidUpdatePackageException) {
            throw invalid
        } catch (_: Exception) {
            null
        } finally {
            if (!committed) target?.let { val _ = runCatching { resolver.delete(it, null, null) } }
            temporary?.let { val _ = runCatching { it.delete() } }
        }
    }

    private fun validatePackage(context: Context, file: File) {
        try {
            ZipFile(file).use { archive ->
                if (archive.getEntry("AndroidManifest.xml") == null) throw IOException("Missing manifest")
            }
            val info = context.packageManager.getPackageArchiveInfo(
                file.absolutePath,
                PackageManager.PackageInfoFlags.of(0L),
            ) ?: throw IOException("Invalid APK")
            if (info.packageName != context.packageName) {
                throw InvalidUpdatePackageException("下载的文件不是 Melody 安装包，请重新下载")
            }
        } catch (invalid: InvalidUpdatePackageException) {
            throw invalid
        } catch (_: Exception) {
            throw InvalidUpdatePackageException("更新包损坏或格式错误，请重新下载")
        }
    }

    private fun mirrorUrl(url: String): String =
        if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
            DOWNLOAD_MIRROR + url
        } else {
            url
        }
}

internal class InvalidUpdatePackageException(message: String) : IOException(message)
