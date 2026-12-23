package moe.melody.music.music

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CoroutineResultTest {
    @Test fun returnsSuccessfulRequests() = runBlocking {
        assertEquals(42, runCatchingCancellable { 42 }.getOrThrow())
    }

    @Test fun ordinaryFailuresCanUseTheExistingFallback() = runBlocking {
        assertEquals(0, runCatchingCancellable { throw IllegalStateException("offline") }.getOrDefault(0))
    }

    @Test fun cancellationDoesNotBecomeAnEmptyResult() {
        assertThrows(CancellationException::class.java) {
            runBlocking { runCatchingCancellable { throw CancellationException("leaving page") } }
        }
    }

    @Test fun aSourceSwallowingCancellationCannotContinueUpdatingThePage() = runBlocking {
        var continued = false
        var caught = false
        val worker = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                runCatchingCancellable { currentCoroutineContext().cancel(); "stale response" }
                continued = true
            } catch (_: CancellationException) { caught = true }
        }
        worker.join()
        assertFalse(continued)
        assertTrue(caught)
    }
}
