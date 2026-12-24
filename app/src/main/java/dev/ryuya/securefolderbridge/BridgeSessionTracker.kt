package dev.ryuya.securefolderbridge

/** セッションの切り替えと開始要求の管理はメインスレッドで行う。 */
internal class BridgeSessionTracker {
    class Session(val id: Long, val automatic: Boolean) {
        // 停止要求と子プロセスだけを、このセッションのワーカーと共有する。
        @Volatile var stopRequested = false
        @Volatile var process: java.lang.Process? = null
    }

    sealed interface StartDecision {
        data class StartNew(val session: Session) : StartDecision
        data object AlreadyRunning : StartDecision
        data class StopActive(val session: Session) : StartDecision
        data class StopIdle(val startId: Int) : StartDecision
    }

    sealed interface FinishDecision {
        data class StopService(val startId: Int) : FinishDecision
        data object Ignored : FinishDecision
    }

    private var nextId = 0L
    private var latestStartId = 0
    private var activeSession: Session? = null

    fun onStartCommand(startId: Int, isStop: Boolean, automatic: Boolean): StartDecision {
        latestStartId = startId
        if (isStop) {
            val session = requestDisconnect() ?: return StartDecision.StopIdle(latestStartId)
            return StartDecision.StopActive(session)
        }
        if (activeSession?.stopRequested == false) return StartDecision.AlreadyRunning

        val session = Session(id = ++nextId, automatic = automatic)
        activeSession = session
        return StartDecision.StartNew(session)
    }

    fun onSessionFinished(session: Session): FinishDecision {
        if (!isActiveSession(session)) return FinishDecision.Ignored
        activeSession = null
        return FinishDecision.StopService(latestStartId)
    }

    fun isActiveSession(session: Session): Boolean = activeSession === session

    fun requestDisconnect(): Session? = activeSession?.also { it.stopRequested = true }

    fun currentLatestStartId(): Int = latestStartId

    fun hasActiveSession(): Boolean = activeSession != null
}
