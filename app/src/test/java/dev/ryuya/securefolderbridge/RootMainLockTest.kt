package dev.ryuya.securefolderbridge

import dev.ryuya.securefolderbridge.BridgePolicy.WorkState
import java.io.File
import java.io.RandomAccessFile
import java.nio.channels.OverlappingFileLockException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RootMainLockTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test
    fun workMonitorReportsEveryTransitionOnceAndOnlyMountsWhenNeeded() {
        val events = mutableListOf<String>()
        val monitor = RootMain.WorkMonitor(
            attach = { events += "attach" },
            detach = { events += "detach" },
            report = { events += it },
        )
        for (state in listOf(
            WorkState.MISSING, WorkState.LOCKED, WorkState.MISSING, WorkState.CONNECTED,
            WorkState.LOCKED, WorkState.CONNECTED, WorkState.MISSING,
        )) {
            monitor.update(state)
            monitor.update(state)
        }
        assertEquals(
            listOf(
                "WORK_MISSING", "WORK_LOCKED", "WORK_MISSING", "attach", "WORK_CONNECTED",
                "detach", "WORK_LOCKED", "attach", "WORK_CONNECTED", "detach", "WORK_MISSING",
            ),
            events,
        )
    }

    @Test
    fun failedWorkDetachDoesNotAnnounceACompletedTransition() {
        val events = mutableListOf<String>()
        val monitor = RootMain.WorkMonitor({}, { error("切断失敗") }, { events += it })
        monitor.update(WorkState.CONNECTED)
        assertThrows(IllegalStateException::class.java) { monitor.update(WorkState.LOCKED) }
        assertEquals(listOf("WORK_CONNECTED"), events)
    }

    @Test
    fun keeperReportsNativeDetachErrorAfterControlPipeCloses() {
        val process = ProcessBuilder(
            "sh", "-c", "read command; echo 'ERROR: detach failed' >&2; exit 1",
        ).redirectErrorStream(true).start()
        val error = assertThrows(IllegalStateException::class.java) { RootMain.stopKeeper(process) }
        assertEquals("detach failed", error.message)
        assertFalse(process.isAlive)
    }

    private fun assertLockHeld(lockFile: File) {
        RandomAccessFile(lockFile, "rw").use { other ->
            assertThrows(OverlappingFileLockException::class.java) { other.channel.tryLock() }
        }
    }

    private fun assertLockAvailable(lockFile: File) {
        RandomAccessFile(lockFile, "rw").use { other ->
            other.channel.tryLock().use { lock -> assertNotNull(lock) }
        }
    }

    @Test
    fun releaseRunsUnderLockAfterSuccessfulBlock() {
        val lockFile = temporary.newFile()
        val events = mutableListOf<String>()
        val result = RootMain.withExclusiveLock(lockFile, release = {
            assertLockHeld(lockFile)
            events += "release"
        }) {
            events += "block"
            42
        }

        assertEquals(42, result)
        assertEquals(listOf("block", "release"), events)
        assertLockAvailable(lockFile)
    }

    @Test
    fun earlyReturnStillRunsReleaseUnderLock() {
        val lockFile = temporary.newFile()
        var releases = 0
        RootMain.withExclusiveLock(lockFile, release = {
            assertLockHeld(lockFile)
            releases++
        }) {
            return@withExclusiveLock
        }

        assertEquals(1, releases)
        assertLockAvailable(lockFile)
    }

    @Test
    fun blockFailurePropagatesAfterReleaseAndUnlock() {
        val lockFile = temporary.newFile()
        val failure = IllegalArgumentException("接続失敗")
        var releases = 0
        val thrown = assertThrows(IllegalArgumentException::class.java) {
            RootMain.withExclusiveLock<Unit>(lockFile, release = {
                assertLockHeld(lockFile)
                releases++
            }) {
                throw failure
            }
        }

        assertSame(failure, thrown)
        assertEquals(1, releases)
        assertLockAvailable(lockFile)
    }

    @Test
    fun overlappingLockInSameJvmSkipsBlockAndRelease() {
        val lockFile = temporary.newFile()
        RandomAccessFile(lockFile, "rw").use { owner ->
            owner.channel.lock().use {
                assertThrows(OverlappingFileLockException::class.java) {
                    RootMain.withExclusiveLock(lockFile, release = { fail("ロック取得前に解除処理が呼ばれた") }) {
                        fail("ロック取得前に接続処理が呼ばれた")
                    }
                }
            }
        }
        assertLockAvailable(lockFile)
    }

    @Test
    fun lockHeldByAnotherProcessReportsActiveConnection() {
        val lockFile = temporary.newFile()
        // テスト実行環境のクラスパスに依存せず、子プロセスにはテストコードと標準ライブラリだけを渡す。
        val classPath = listOf(LockHolder::class.java, Unit::class.java).joinToString(File.pathSeparator) {
            File(requireNotNull(it.protectionDomain?.codeSource?.location).toURI()).path
        }
        val holder = ProcessBuilder(
            File(System.getProperty("java.home"), "bin/java").absolutePath,
            "-cp", classPath, LockHolder::class.java.name, lockFile.absolutePath,
        ).redirectError(ProcessBuilder.Redirect.INHERIT).start()
        try {
            val ready = CompletableFuture.supplyAsync {
                holder.inputStream.bufferedReader().use { it.readLine() }
            }
            assertEquals("LOCKED", ready.get(10, TimeUnit.SECONDS))
            val failure = assertThrows(IllegalStateException::class.java) {
                RootMain.withExclusiveLock(lockFile, release = { fail("他プロセスの接続を解除した") }) {
                    fail("他プロセスの接続中にロックを取得した")
                }
            }
            assertEquals("Another connection is active", failure.message)
        } finally {
            holder.outputStream.close()
            if (!holder.waitFor(5, TimeUnit.SECONDS)) holder.destroyForcibly().waitFor(5, TimeUnit.SECONDS)
        }
        assertLockAvailable(lockFile)
    }

    @Test
    fun failedDetachDoesNotSkipRemainingKeepersOrLeaveThemForRetry() {
        val keepers = linkedMapOf(0 to "first", 10 to "second", 11 to "third")
        val stopped = mutableListOf<String>()
        val errors = mutableListOf<Throwable>()
        val failure = IllegalStateException("切り離し失敗")
        val failed = RootMain.detachAllKeepers(keepers, stop = { child ->
            stopped += child
            if (child == "first") throw failure
        }) { errors += it }

        assertTrue(failed)
        assertEquals(listOf("first", "second", "third"), stopped)
        assertEquals(listOf(failure), errors)
        assertTrue(keepers.isEmpty())
        assertFalse(RootMain.detachAllKeepers(keepers, stop = { fail("二重停止") }) { throw it })
    }

    @Test
    fun successfulDetachClearsKeepersWithoutReportingFailure() {
        val keepers = linkedMapOf(0 to "main", 10 to "work")
        val stopped = mutableListOf<String>()
        val failed = RootMain.detachAllKeepers(keepers, stop = { stopped += it }) { throw it }

        assertFalse(failed)
        assertEquals(listOf("main", "work"), stopped)
        assertTrue(keepers.isEmpty())
    }
}

/** 別の JVM でロックを取得し、親が制御パイプを閉じるまで保持する。 */
private object LockHolder {
    @JvmStatic
    fun main(arguments: Array<String>) {
        RandomAccessFile(arguments.single(), "rw").use { file ->
            file.channel.lock().use {
                println("LOCKED")
                System.out.flush()
                System.`in`.read()
            }
        }
    }
}
