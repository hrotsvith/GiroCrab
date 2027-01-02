package de.girocrab.app.model

import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Die sichtbaren Buchungen: „Ohne Kategorie“ wie im Kern, und kein Filtern ohne neuen Anlass. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class VisibleBookingsTest {

    private val models = mutableListOf<AppViewModel>()

    private val account = Account(
        id = "1", groupId = "g", bankName = "Musterbank", name = "Girokonto", iban = null,
        kind = AccountKind.Giro, balanceCents = 0,
    )

    private fun booking(
        id: String,
        category: String? = null,
        transfer: Boolean = false,
        splits: List<SplitPart> = emptyList(),
    ) = Booking(
        id, "1", LocalDate.of(2026, 12, 1), amountCents = -1_000, counterparty = "Laden $id",
        purpose = "Einkauf", categoryId = category, isTransfer = transfer, splits = splits,
    )

    @Before
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After
    fun tearDown() {
        // nothing of a model may still run on Main while it is reset
        runBlocking { models.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        Dispatchers.resetMain()
    }

    @Test
    fun uncategorizedLeavesOutTransfersAndFullyCategorizedSplits() {
        val bookings = listOf(
            booking("offen"),
            booking("kategorie", category = "7"),
            booking("umbuchung", transfer = true),
            booking("geteilt", splits = listOf(SplitPart("7", -400), SplitPart("8", -600))),
            booking("geteilt-offen", splits = listOf(SplitPart("7", -400), SplitPart(null, -600))),
        )
        val state = AppUiState(
            data = VaultSnapshot(accounts = listOf(account), bookings = bookings),
            filter = BookingFilter(uncategorizedOnly = true),
        )
        assertEquals(listOf("offen", "geteilt-offen"), AppViewModel.filterBookings(state).map { it.id })
    }

    /** Zählt, wie oft die Liste durchlaufen wird. */
    private class CountingList(private val rows: List<Booking>) : AbstractList<Booking>() {
        var passes = 0
        override val size get() = rows.size
        override fun get(index: Int) = rows[index]
        override fun iterator(): Iterator<Booking> {
            passes++
            return rows.iterator()
        }
    }

    @Test
    fun markingBookingsDoesNotFilterTheListAgain() {
        val bookings = CountingList(listOf(booking("1"), booking("2")))
        val vm = AppViewModel(ioDispatcher = Dispatchers.Unconfined).also { models += it }
        vm.adoptOwnVault(VaultSnapshot(accounts = listOf(account), bookings = bookings))
        val scope = CoroutineScope(Dispatchers.Unconfined)
        scope.launch { vm.visibleBookings.collect {} }
        assertEquals(2, vm.visibleBookings.value.size)

        val before = bookings.passes
        vm.setBookingSelection(setOf("1"))
        vm.setBookingSelection(setOf("1", "2"))
        assertEquals(before, bookings.passes)

        vm.setSearch("Laden 1")
        assertTrue(bookings.passes > before)
        assertEquals(listOf("1"), vm.visibleBookings.value.map { it.id })
        scope.cancel()
    }
}
