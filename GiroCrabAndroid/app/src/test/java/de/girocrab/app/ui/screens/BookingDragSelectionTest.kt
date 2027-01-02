package de.girocrab.app.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ziehen nach langem Drücken: welche Zeilen markiert sind, auch beim Zurückziehen. */
class BookingDragSelectionTest {
    private val ids = (0..9).map { "b$it" }

    private fun drag(from: String, to: String, before: Set<String> = emptySet()) =
        dragSelection(ids, DragSelectionStart(from, before), to)

    @Test
    fun selectsEverythingBetweenStartAndFingerInBothDirections() {
        assertEquals(setOf("b3", "b4", "b5"), drag("b3", "b5"))
        assertEquals(setOf("b1", "b2", "b3"), drag("b3", "b1"))
        assertEquals(setOf("b3"), drag("b3", "b3"))
    }

    @Test
    fun pullingBackReleasesOnlyTheRowsOfThisDrag() {
        val before = setOf("b0", "b6")
        assertEquals(setOf("b0", "b3", "b4", "b5", "b6", "b7"), drag("b3", "b7", before))
        // Zurück über die schon vorher markierte b6: b7 und b5 fallen weg, b6 und b0 bleiben.
        assertEquals(setOf("b0", "b3", "b4", "b6"), drag("b3", "b4", before))
        // Über den Start hinaus in die andere Richtung.
        assertEquals(setOf("b0", "b2", "b3", "b6"), drag("b3", "b2", before))
    }

    @Test
    fun anAlreadySelectedStartRowStaysSelected() {
        assertEquals(setOf("b3", "b4"), drag("b3", "b4", before = setOf("b3")))
    }

    @Test
    fun aRowThatLeftTheListChangesNothing() {
        assertNull(drag("weg", "b4"))
        assertNull(drag("b4", "weg"))
    }

    @Test
    fun findsTheRowUnderTheFingerOrTheNearestOne() {
        // Zwischen b1 und b2 liegt ein Monatskopf (200 bis 230).
        val rows = listOf(
            BookingRowBounds("b0", 0, 100),
            BookingRowBounds("b1", 100, 200),
            BookingRowBounds("b2", 230, 330),
        )
        assertEquals("b0", bookingRowAt(rows, 50f))
        assertEquals("b1", bookingRowAt(rows, 150f))
        assertEquals("b1", bookingRowAt(rows, 210f))
        assertEquals("b2", bookingRowAt(rows, 225f))
        assertEquals("b0", bookingRowAt(rows, -80f))
        assertEquals("b2", bookingRowAt(rows, 900f))
        assertNull(bookingRowAt(emptyList(), 50f))
    }

    @Test
    fun listFollowsAtTheEdgesInTheDirectionOfTheDrag() {
        fun fraction(y: Float, startY: Float) = edgeScrollFraction(y, startY, viewport = 1_000f, edge = 100f)
        assertEquals(0f, fraction(500f, 400f), 0f)
        assertEquals(0.5f, fraction(950f, 400f), 1e-4f)
        assertEquals(1f, fraction(1_400f, 400f), 0f)
        assertEquals(-0.5f, fraction(50f, 400f), 1e-4f)
        assertEquals(-1f, fraction(-300f, 400f), 0f)
        // Am unteren Rand gedrückt und nach oben gezogen: die Liste bleibt stehen.
        assertEquals(0f, fraction(950f, 980f), 0f)
        assertTrue(fraction(990f, 980f) > 0f)
    }
}
