package dev.ryuya.securefolderbridge

import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BridgeProcessTest {
    private fun child(script: String) = ProcessBuilder("sh", "-c", script).redirectErrorStream(true).start()

    /** 実際のパイプで STOP を確認してから、指定した切断結果を返す。 */
    private fun stopAfterConnect(result: String): String? {
        val tracker = BridgeSessionTracker()
        val session = (tracker.onStartCommand(1, false, false) as BridgeSessionTracker.StartDecision.StartNew).session
        val updates = mutableListOf<String>()
        val state = session.controller.run({
            child("echo CONNECTED; read command; [ \"\$command\" = STOP ] || exit 99; $result")
        }) { line ->
            updates += line
            tracker.requestDisconnect()
        }
        assertTrue(session.stopRequested)
        assertEquals(listOf("CONNECTED"), updates)
        return state
    }

    @Test
    fun errorAndNonzeroExitSurviveStopAndSubsequentOff() {
        val state = stopAfterConnect("echo 'ERROR: detach failed' >&2; echo WORK_LOCKED; echo OFF; exit 1")
        assertEquals("DISCONNECT_ERROR: detach failed (exit 1)", state)
    }

    @Test
    fun errorAloneSurvivesSuccessfulExitAfterStop() {
        assertEquals("DISCONNECT_ERROR: still mounted", stopAfterConnect("echo 'ERROR: still mounted'"))
    }

    @Test
    fun nonzeroExitWithoutErrorStillFailsDisconnect() {
        assertEquals("DISCONNECT_ERROR: Root process ended with exit 7", stopAfterConnect("exit 7"))
    }

    @Test
    fun normalStopDoesNotProduceAnError() {
        assertNull(stopAfterConnect("echo OFF"))
    }

    @Test
    fun detachFailureAfterLockTakesPrecedenceOverLockedAndLaterErrors() {
        val state = BridgeProcess().run({
            child("echo LOCKED; echo 'ERROR: DISCONNECT_ERROR: detach failed'; echo 'ERROR: other'; exit 1")
        }) {}
        assertTrue(state.orEmpty().startsWith("DISCONNECT_ERROR: detach failed"))
        assertEquals("LOCKED", BridgeProcess().run({ child("echo LOCKED; echo OFF") }) {})
    }

    @Test
    fun startupErrorIsNotADisconnectFailure() {
        val state = BridgeProcess().run({ child("echo 'ERROR: unavailable'; exit 1") }) {}
        assertTrue(state.orEmpty().startsWith("ERROR: unavailable"))
    }

    @Test(timeout = 5000)
    fun noiseDoesNotCountAsFirstResponseAndHungChildIsKilled() {
        val process = child("echo WORK_LOCKED; echo log; exec sleep 30")
        try {
            val state = BridgeProcess(startupMillis = 150).run({ process }) {}
            assertEquals("ERROR: Root process startup timed out", state)
            assertTrue(process.waitFor(2, TimeUnit.SECONDS))
        } finally {
            process.destroyForcibly()
        }
    }

    @Test(timeout = 5000)
    fun stopDeadlineAlsoBoundsBlockedOutputAndExitAfterEof() {
        for (closeOutput in listOf("", "exec 1>&- 2>&-;")) {
            val process = child("echo CONNECTED; read command; $closeOutput exec sleep 30")
            try {
                val controller = BridgeProcess(shutdownMillis = 150)
                val state = controller.run({ process }) { controller.requestStop() }
                assertTrue(state.orEmpty().startsWith("DISCONNECT_ERROR:"))
                assertTrue(state.orEmpty().contains("timed out"))
                assertTrue(process.waitFor(2, TimeUnit.SECONDS))
            } finally {
                process.destroyForcibly()
            }
        }
    }

    @Test(timeout = 5000)
    fun stopDuringStartupIsDeliveredOnceTheChildAppears() {
        val controller = BridgeProcess(shutdownMillis = 1000)
        val state = controller.run({
            controller.requestStop()
            child("read command; [ \"\$command\" = STOP ] || exit 99; echo OFF")
        }) {}
        assertNull(state)
    }

    @Test(timeout = 5000)
    fun delayedLaunchCannotLeaveAChildRunningAfterStartupTimeout() {
        val controller = BridgeProcess(startupMillis = 150)
        val release = CountDownLatch(1)
        val launched = CompletableFuture<Process>()
        val state = controller.run({
            try {
                release.await()
            } catch (_: InterruptedException) {
                // 割り込みでは中止できない起動を再現する。
                release.await()
            }
            child("exec sleep 30").also { launched.complete(it) }
        }) {}
        release.countDown()
        val process = launched.get(1, TimeUnit.SECONDS)
        try {
            assertEquals("ERROR: Root process startup timed out", state)
            assertTrue(process.waitFor(2, TimeUnit.SECONDS))
        } finally {
            process.destroyForcibly()
        }
    }

    @Test(timeout = 5000)
    fun neitherWaitingNorConnectedHasAnIdleDeadline() {
        for (response in listOf("WAITING", "CONNECTED")) {
            val controller = BridgeProcess(startupMillis = 300, shutdownMillis = 300)
            val ready = CountDownLatch(1)
            val result = CompletableFuture.supplyAsync {
                controller.run({ child("echo $response; read command; echo OFF") }) { ready.countDown() }
            }
            try {
                assertTrue(ready.await(1, TimeUnit.SECONDS))
                Thread.sleep(400)
                assertFalse(result.isDone)
            } finally {
                controller.requestStop()
            }
            assertNull(result.get(1, TimeUnit.SECONDS))
        }
    }
}
