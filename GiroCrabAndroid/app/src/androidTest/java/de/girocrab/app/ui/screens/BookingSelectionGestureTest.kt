package de.girocrab.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.girocrab.app.model.Account
import de.girocrab.app.model.AccountKind
import de.girocrab.app.model.AppUiState
import de.girocrab.app.model.Booking
import de.girocrab.app.model.VaultSnapshot
import de.girocrab.app.model.VaultState
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Auswahlmodus der Buchungsliste: Wischen blättert, erst langes Drücken plus Ziehen markiert. */
@RunWith(AndroidJUnit4::class)
class BookingSelectionGestureTest {

    @get:Rule
    val compose = createComposeRule()

    private var selected by mutableStateOf(emptySet<String>())

    private val bookings = (0 until 60).map { i ->
        Booking(
            "$i", "1", LocalDate.of(2026, 12, 31).minusDays(i / 3L), amountCents = -1_000L - i,
            counterparty = "Laden $i", merchantName = "Laden $i", purpose = "Einkauf", checked = true,
        )
    }

    private fun show(initial: Set<String>) {
        selected = initial
        val account = Account("1", "g", "Musterbank", "Girokonto", null, AccountKind.Giro, 0)
        val snapshot = VaultSnapshot(accounts = listOf(account), bookings = bookings)
        compose.setContent {
            MaterialTheme {
                BookingStreamScreen(
                    state = AppUiState(vaultState = VaultState.Own, data = snapshot, selectedBookingIds = selected),
                    bookings = bookings,
                    onSearch = {},
                    onFilter = {},
                    onFetch = {},
                    onNewTransfer = {},
                    selectedIds = selected,
                    onToggleSelection = { id -> selected = if (id in selected) selected - id else selected + id },
                    onSetSelection = { selected = it },
                )
            }
        }
    }

    /** Mitte einer Zeile, gemessen in der Liste. */
    private fun rowCenter(title: String): Offset {
        val list = compose.onNodeWithTag("bookings-list").fetchSemanticsNode().boundsInRoot
        val row = compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot
        return Offset(row.center.x - list.left, row.center.y - list.top)
    }

    @Test
    fun swipingScrollsAndKeepsTheSelection() {
        show(initial = setOf("1"))
        compose.onNodeWithText("Laden 0").assertIsDisplayed()

        compose.onNodeWithTag("bookings-list").performTouchInput { swipeUp(durationMillis = 400) }
        compose.waitForIdle()

        assertEquals(setOf("1"), selected)
        compose.onNodeWithText("Laden 0").assertDoesNotExist()
    }

    @Test
    fun longPressAndDragSelectsAndPullingBackReleases() {
        show(initial = emptySet())
        val start = rowCenter("Laden 1")
        val end = rowCenter("Laden 3")
        val back = rowCenter("Laden 2")

        compose.onNodeWithTag("bookings-list").performTouchInput {
            down(start)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(start)
        }
        compose.waitForIdle()
        assertEquals("long press starts the selection", setOf("1"), selected)

        compose.onNodeWithTag("bookings-list").performTouchInput {
            moveTo(Offset(start.x, (start.y + end.y) / 2))
            moveTo(end)
        }
        compose.waitForIdle()
        assertEquals(setOf("1", "2", "3"), selected)

        compose.onNodeWithTag("bookings-list").performTouchInput { moveTo(back); up() }
        compose.waitForIdle()
        assertEquals(setOf("1", "2"), selected)
    }
}
