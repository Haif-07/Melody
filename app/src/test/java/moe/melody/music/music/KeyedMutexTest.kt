package moe.melody.music.music

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyedMutexTest {
    @Test fun thirdCallerWaitsForTheExistingWaiter() = runBlocking {
        withTimeout(3_000) {
            val locks = KeyedMutex<String>()
            val releaseFirst = CompletableDeferred<Unit>()
            val releaseSecond = CompletableDeferred<Unit>()
            val secondEntered = CompletableDeferred<Unit>()
            var thirdEntered = false
            val first = launch(start = CoroutineStart.UNDISPATCHED) {
                locks.withLock("cover") { releaseFirst.await() }
            }
            val second = launch(start = CoroutineStart.UNDISPATCHED) {
                locks.withLock("cover") { secondEntered.complete(Unit); releaseSecond.await() }
            }
            releaseFirst.complete(Unit)
            first.join()
            secondEntered.await()
            val third = launch(start = CoroutineStart.UNDISPATCHED) {
                locks.withLock("cover") { thirdEntered = true }
            }
            assertFalse(thirdEntered)
            releaseSecond.complete(Unit)
            second.join(); third.join()
            assertTrue(thirdEntered)
        }
    }

    @Test fun cancellationOfAWaiterDoesNotBreakSerialization() = runBlocking {
        withTimeout(3_000) {
            val locks = KeyedMutex<String>()
            val release = CompletableDeferred<Unit>()
            val owner = launch(start = CoroutineStart.UNDISPATCHED) { locks.withLock("a") { release.await() } }
            val cancelled = launch(start = CoroutineStart.UNDISPATCHED) { locks.withLock("a") { error("cancelled waiter entered") } }
            cancelled.cancelAndJoin()
            var entered = false
            val next = launch(start = CoroutineStart.UNDISPATCHED) { locks.withLock("a") { entered = true } }
            assertFalse(entered)
            release.complete(Unit)
            owner.join(); next.join()
            assertTrue(entered)
        }
    }

    @Test fun differentKeysCanRunWhileAnotherKeyIsHeld() = runBlocking {
        withTimeout(3_000) {
            val locks = KeyedMutex<String>()
            val release = CompletableDeferred<Unit>()
            val owner = launch(start = CoroutineStart.UNDISPATCHED) { locks.withLock("a") { release.await() } }
            var entered = false
            locks.withLock("b") { entered = true }
            assertTrue(entered)
            owner.cancelAndJoin()
            locks.withLock("a") { /* Owner cancellation must also release the key. */ }
        }
    }
}
