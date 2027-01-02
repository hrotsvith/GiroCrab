package de.girocrab.app

import org.junit.Assert.assertEquals
import org.junit.Test

/** Der kopierte Tresor-Schlüssel verschwindet auf jeder unterstützten Android-Version (ab 8.0). */
class EmptyClipboardTest {
    private fun way(sdk: Int): String {
        val called = mutableListOf<String>()
        emptyClipboard(sdk, clear = { called += "löschen" }, overwrite = { called += "überschreiben" })
        return called.single()
    }

    @Test
    fun theKeyLeavesTheClipboardOnEveryVersion() {
        assertEquals("überschreiben", way(26))
        assertEquals("überschreiben", way(27))
        assertEquals("löschen", way(28))
        assertEquals("löschen", way(35))
    }
}
