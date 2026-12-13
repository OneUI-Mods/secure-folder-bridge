package dev.ryuya.securefolderbridge

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseCatalogTest {

    @Test
    fun preservesProjectLinksAndExactAssetText() {
        val entries = parseLicenses("App") { File("src/main/assets", it).readText() }
        assertEquals(4, entries.size)
        assertEquals(File("src/main/assets/MIT.txt").readText(), entries.single { it.isApp }.body)
        val apache = File("src/main/assets/APACHE-2.0.txt").readText()
        assertTrue(entries.drop(1).all { it.body == apache && it.license == "Apache-2.0" })
        assertEquals(4, entries.mapNotNull { it.projectUrl }.distinct().size)
    }

    @Test
    fun searchIncludesNameIdentifierAndLicense() {
        val item = LicenseEntry("org.example:service", "Client", "Apache-2.0", "text")
        assertTrue(item.matches(" client "))
        assertTrue(item.matches("EXAMPLE"))
        assertTrue(item.matches("apache"))
        assertTrue(!item.matches("text"))
    }
}
