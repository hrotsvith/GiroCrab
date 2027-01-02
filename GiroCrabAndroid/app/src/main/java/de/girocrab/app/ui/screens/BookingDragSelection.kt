package de.girocrab.app.ui.screens

/** Eine sichtbare Buchungszeile und ihre Lage in der Liste (Pixel ab dem oberen Rand). */
internal data class BookingRowBounds(val id: String, val top: Int, val bottom: Int)

/** Langes Drücken auf eine Zeile: von hier aus markiert Ziehen. [before] ist die Auswahl davor. */
internal data class DragSelectionStart(val id: String, val before: Set<String>)

/**
 * Auswahl beim Ziehen: alles von der Startzeile bis zur Zeile unter dem Finger, dazu die vorherige
 * Auswahl. Zurückziehen verkleinert den Bereich, vorher Markiertes bleibt. Null, wenn eine der
 * Zeilen nicht mehr in der Liste steht (z. B. nach einem Abruf): dann ändert sich nichts.
 */
internal fun dragSelection(orderedIds: List<String>, start: DragSelectionStart, currentId: String): Set<String>? {
    val from = orderedIds.indexOf(start.id)
    val to = orderedIds.indexOf(currentId)
    if (from < 0 || to < 0) return null
    return start.before + orderedIds.subList(minOf(from, to), maxOf(from, to) + 1)
}

/** Die Zeile unter dem Finger; zwischen zwei Zeilen und außerhalb der Liste die nächstgelegene. */
internal fun bookingRowAt(rows: List<BookingRowBounds>, y: Float): String? =
    rows.minByOrNull { maxOf(it.top - y, y - it.bottom, 0f) }?.id

/**
 * Wie schnell die Liste am Rand mitläuft: -1 (nach oben) bis 1 (nach unten), 0 abseits der Ränder.
 * Nur in Zugrichtung, damit langes Drücken auf eine Zeile am Rand die Liste nicht wegzieht.
 */
internal fun edgeScrollFraction(y: Float, startY: Float, viewport: Float, edge: Float): Float = when {
    y < edge && y < startY -> -((edge - y) / edge).coerceAtMost(1f)
    y > viewport - edge && y > startY -> ((y - (viewport - edge)) / edge).coerceAtMost(1f)
    else -> 0f
}
