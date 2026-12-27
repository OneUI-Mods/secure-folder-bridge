package dev.ryuya.securefolderbridge

import dev.ryuya.securefolderbridge.BridgePolicy.UnlockAction
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BridgePolicyTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test
    fun bootIsHandledOnceAndUnknownCountsNeverStartAConnection() {
        assertTrue(BridgePolicy.shouldHandleBoot(0, -1))
        assertTrue(BridgePolicy.shouldHandleBoot(24, -1))
        assertFalse(BridgePolicy.shouldHandleBoot(24, 24))
        assertTrue(BridgePolicy.shouldHandleBoot(25, 24))
        assertFalse(BridgePolicy.shouldHandleBoot(-1, 24))
        assertFalse(BridgePolicy.shouldHandleBoot(-1, -1))
    }

    @Test
    fun unlockBackoffCapsAtFiveSecondsAndResetsForEachWait() {
        repeat(2) {
            val backoff = BridgePolicy.UnlockBackoff()
            assertEquals(listOf(1L, 2L, 5L, 5L, 5L), List(5) { backoff.nextSeconds() })
        }
    }

    @Test
    fun connectedPollingSlowsOnlyWhenKeepingConnectionOnScreenOff() {
        assertEquals(750L, BridgePolicy.connectedPollMillis(keepOnScreenOff = false, deviceInteractive = false))
        assertEquals(750L, BridgePolicy.connectedPollMillis(keepOnScreenOff = false, deviceInteractive = true))
        assertEquals(5_000L, BridgePolicy.connectedPollMillis(keepOnScreenOff = true, deviceInteractive = true))
        assertEquals(15_000L, BridgePolicy.connectedPollMillis(keepOnScreenOff = true, deviceInteractive = false))
    }

    @Test
    fun emptyRootIsRejectedButReadableStandardDirectoryCanBeEmptyOrPopulated() {
        val root = temporary.newFolder()
        assertEquals(false, BridgePolicy.hasDirectoryEntries(root.toPath()))
        assertFalse(BridgePolicy.isStorageDecrypted(root))
        val pictures = File(root, "Pictures")
        assertTrue(pictures.mkdir())
        assertEquals(true, BridgePolicy.hasDirectoryEntries(root.toPath()))
        assertEquals(false, BridgePolicy.hasDirectoryEntries(pictures.toPath()))
        assertTrue(BridgePolicy.isStorageDecrypted(root))
        assertTrue(File(pictures, "photo.jpg").createNewFile())
        assertEquals(true, BridgePolicy.hasDirectoryEntries(pictures.toPath()))
        assertTrue(BridgePolicy.isStorageDecrypted(root))
        val link = File(temporary.newFolder(), "storage")
        Files.createSymbolicLink(link.toPath(), root.toPath())
        assertEquals(null, BridgePolicy.hasDirectoryEntries(link.toPath()))
        assertFalse(BridgePolicy.isStorageDecrypted(link))
    }

    @Test
    fun disabledOrAutomaticConnectionsOnlyShowNotification() {
        for (fromTile in listOf(false, true)) {
            assertEquals(UnlockAction.NOTIFICATION_ONLY, BridgePolicy.unlockAction(false, false, fromTile))
            assertEquals(UnlockAction.NOTIFICATION_ONLY, BridgePolicy.unlockAction(false, true, fromTile))
            assertEquals(UnlockAction.NOTIFICATION_ONLY, BridgePolicy.unlockAction(true, true, fromTile))
        }
    }

    @Test
    fun enabledManualConnectionsOpenUnlockFromTheirSource() {
        assertEquals(UnlockAction.OPEN_FROM_APP, BridgePolicy.unlockAction(true, false, fromTile = false))
        assertEquals(UnlockAction.OPEN_FROM_TILE, BridgePolicy.unlockAction(true, false, fromTile = true))
    }

    @Test
    fun optionsRoundTripAndLegacyCallsRemainStrict() {
        assertEquals(BridgePolicy.Options(false, false), BridgePolicy.decode(null))
        assertEquals("quick=1,keep=0", BridgePolicy.encode(BridgePolicy.Options(true, false)))
        assertEquals(BridgePolicy.Options(false, true), BridgePolicy.decode("keep=1,quick=0"))
        for (quick in listOf(false, true)) {
            for (keep in listOf(false, true)) {
                val options = BridgePolicy.Options(quick, keep)
                assertEquals(options, BridgePolicy.decode(BridgePolicy.encode(options)))
            }
        }
        for (invalid in listOf("", "quick=1", "quick=2,keep=0", "quick=1,quick=0", "quick=1,keep=1,x=1")) {
            assertThrows(IllegalArgumentException::class.java) { BridgePolicy.decode(invalid) }
        }
    }

    @Test
    fun eachStandardDirectoryCanConfirmDecryption() {
        for (name in listOf("Android", "DCIM", "Download", "Documents", "Pictures", "Music", "Movies", "Alarms", "Notifications")) {
            val root = temporary.newFolder()
            assertTrue(File(root, name).mkdir())
            assertTrue(name, BridgePolicy.isStorageDecrypted(root))
        }
    }

    @Test
    fun missingEmptyEncryptedOrMisleadingEntriesAreRejected() {
        val root = temporary.newFolder()
        assertFalse(BridgePolicy.isStorageDecrypted(File(root, "missing")))
        assertFalse(BridgePolicy.isStorageDecrypted(root))
        assertTrue(File(root, "x3u0HBcQfw81e8xDq4md5w").mkdir())
        assertFalse(BridgePolicy.isStorageDecrypted(root))
        val file = File(root, "Android")
        assertTrue(file.createNewFile())
        assertFalse(BridgePolicy.isStorageDecrypted(file))
        assertFalse(BridgePolicy.isStorageDecrypted(root))
        Files.createSymbolicLink(File(root, "Pictures").toPath(), temporary.newFolder().toPath())
        assertFalse(BridgePolicy.isStorageDecrypted(root))
        assertTrue(File(root, "Download").mkdir())
        assertTrue(BridgePolicy.isStorageDecrypted(root))
    }

    @Test
    fun allDeviceProfileStorageAndOptionCombinations() {
        for (mask in 0 until 128) {
            fun bit(index: Int) = mask and (1 shl index) != 0
            val interactive = bit(0)
            val unlocked = bit(1)
            val locked = bit(2)
            val available = bit(3)
            val decrypted = bit(4)
            val quick = bit(5)
            val keep = bit(6)
            val allowed = unlocked && (keep || (interactive && !locked)) && (available || (quick && decrypted))
            val stay = when {
                !keep -> allowed
                quick -> unlocked && (available || decrypted)
                else -> unlocked && available
            }
            val access = when {
                !allowed -> BridgePolicy.Access.LOCKED
                available -> BridgePolicy.Access.AVAILABLE
                else -> BridgePolicy.Access.AVAILABLE_QUICK
            }
            val label = "mask=$mask"
            assertEquals(label, allowed, BridgePolicy.canConnect(interactive, unlocked, locked, available, decrypted, quick, keep))
            assertEquals(label, stay, BridgePolicy.canStayConnected(interactive, unlocked, locked, available, decrypted, quick, keep))
            assertEquals(label, access, BridgePolicy.classifyAccess(interactive, unlocked, locked, available, decrypted, quick, keep))
        }
    }
}
