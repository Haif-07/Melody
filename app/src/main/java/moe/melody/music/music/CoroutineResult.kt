package moe.melody.music.music

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Recover ordinary request failures while preserving the caller's cancellation. */
internal suspend inline fun <T> runCatchingCancellable(block: () -> T): Result<T> {
    val result = try {
        Result.success(block())
    } catch (cancelled: CancellationException) { throw cancelled }
    catch (failure: Exception) { Result.failure(failure) }
    // Source plugins may swallow cancellation themselves. Check before the UI
    // assigns the returned data to a newer request's shared state.
    currentCoroutineContext().ensureActive()
    return result
}
