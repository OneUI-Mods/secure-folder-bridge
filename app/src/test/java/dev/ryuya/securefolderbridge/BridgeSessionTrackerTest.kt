package dev.ryuya.securefolderbridge

import dev.ryuya.securefolderbridge.BridgeSessionTracker.FinishDecision
import dev.ryuya.securefolderbridge.BridgeSessionTracker.Session
import dev.ryuya.securefolderbridge.BridgeSessionTracker.StartDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class BridgeSessionTrackerTest {
    private val sessions = BridgeSessionTracker()

    private fun startNew(startId: Int, automatic: Boolean = false): Session {
        val decision = sessions.onStartCommand(startId, isStop = false, automatic = automatic)
        assertTrue(decision is StartDecision.StartNew)
        return (decision as StartDecision.StartNew).session
    }

    @Test
    fun finishedSessionAllowsImmediateRestartOnSameTracker() {
        val first = startNew(1)
        assertTrue(sessions.isActiveSession(first))
        assertEquals(FinishDecision.StopService(1), sessions.onSessionFinished(first))
        assertFalse(sessions.hasActiveSession())
        assertFalse(sessions.isActiveSession(first))

        val next = startNew(2)
        assertNotSame(first, next)
        assertEquals(first.id + 1, next.id)
        assertTrue(sessions.isActiveSession(next))
        assertFalse(next.stopRequested)
    }

    @Test
    fun duplicateStartKeepsOriginalSessionAndUpdatesStopId() {
        val first = startNew(7, automatic = true)
        val duplicate = sessions.onStartCommand(8, isStop = false, automatic = false)

        assertSame(StartDecision.AlreadyRunning, duplicate)
        assertTrue(sessions.isActiveSession(first))
        assertTrue(first.automatic)
        assertFalse(first.stopRequested)
        assertEquals(8, sessions.currentLatestStartId())
        assertEquals(FinishDecision.StopService(8), sessions.onSessionFinished(first))
    }

    @Test
    fun reconnectDuringStopIgnoresLateFinishOfOldSession() {
        val first = startNew(1, automatic = true)
        val stop = sessions.onStartCommand(2, isStop = true, automatic = false)
        assertEquals(StartDecision.StopActive(first), stop)
        assertTrue(first.stopRequested)

        val next = startNew(3)
        assertFalse(next.stopRequested)
        assertFalse(next.automatic)
        assertTrue(first.stopRequested)
        assertFalse(sessions.isActiveSession(first))
        assertSame(FinishDecision.Ignored, sessions.onSessionFinished(first))
        assertTrue(sessions.isActiveSession(next))
        assertEquals(FinishDecision.StopService(3), sessions.onSessionFinished(next))
        assertFalse(sessions.hasActiveSession())
    }

    @Test
    fun stopWithoutReconnectUsesStopCommandIdWhenWorkerFinishes() {
        val session = startNew(1)
        assertEquals(StartDecision.StopActive(session), sessions.onStartCommand(2, isStop = true, automatic = false))
        assertTrue(sessions.isActiveSession(session))
        assertEquals(FinishDecision.StopService(2), sessions.onSessionFinished(session))
        assertSame(FinishDecision.Ignored, sessions.onSessionFinished(session))
    }

    @Test
    fun idleStopUsesItsOwnStartIdWithoutCreatingSession() {
        val stop = sessions.onStartCommand(4, isStop = true, automatic = false)
        assertEquals(StartDecision.StopIdle(4), stop)
        assertEquals(4, sessions.currentLatestStartId())
        assertFalse(sessions.hasActiveSession())
        assertNull(sessions.requestDisconnect())
    }

    @Test
    fun disconnectWithoutStartCommandAllowsRestartBeforeWorkerFinishes() {
        val first = startNew(5)
        assertSame(first, sessions.requestDisconnect())
        assertTrue(first.stopRequested)
        assertEquals(5, sessions.currentLatestStartId())

        val next = startNew(6, automatic = true)
        assertSame(FinishDecision.Ignored, sessions.onSessionFinished(first))
        assertTrue(sessions.isActiveSession(next))
        assertTrue(next.automatic)
        assertFalse(next.stopRequested)
        assertEquals(FinishDecision.StopService(6), sessions.onSessionFinished(next))
    }
}
