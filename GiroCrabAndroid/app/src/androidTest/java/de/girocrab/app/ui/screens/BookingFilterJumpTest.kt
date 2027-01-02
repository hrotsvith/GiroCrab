package de.girocrab.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.girocrab.app.model.Account
import de.girocrab.app.model.AccountKind
import de.girocrab.app.model.AppUiState
import de.girocrab.app.model.Booking
import de.girocrab.app.model.Scope
import de.girocrab.app.model.VaultSnapshot
import de.girocrab.app.model.VaultState
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Ein Sprung aus den Analysen zeigt die angetippte Auswahl ohne ältere Filter dieser Ansicht. */
@RunWith(AndroidJUnit4::class)
class BookingFilterJumpTest {

    @get:Rule
    val compose = createComposeRule()

    private var jump by mutableStateOf(0)
    private var scope by mutableStateOf<Scope>(Scope.All)
    private var masked by mutableStateOf(false)

    private fun show() {
        val account = Account("1", "g", "Musterbank", "Haushaltskonto", null, AccountKind.Giro, 0)
        val bookings = listOf(
            Booking(
                "1", "1", LocalDate.of(2026, 12, 1), amountCents = -1_000, counterparty = "Laden",
                merchantName = "Laden", purpose = "Einkauf", checked = true,
            ),
        )
        compose.setContent {
            MaterialTheme {
                BookingStreamScreen(
                    state = AppUiState(
                        vaultState = VaultState.Own, scope = scope, privacyMode = masked,
                        data = VaultSnapshot(accounts = listOf(account), bookings = bookings),
                    ),
                    bookings = bookings,
                    onSearch = {},
                    onFilter = {},
                    analyticsJump = jump,
                )
            }
        }
    }

    @Test
    fun jumpFromAnalyticsDropsTheOldFiltersAndKeepsTheCompactList() {
        show()
        compose.onNodeWithTag("booking-density-compact").performClick()
        compose.onNodeWithText("Details").performClick()
        compose.onNodeWithText("Von €").assertDoesNotExist()
        compose.onNodeWithText("Ungeprüft").performScrollTo().performClick()
        compose.onNodeWithText("Übernehmen").performClick()
        compose.onNodeWithText("Laden").assertDoesNotExist()

        compose.runOnIdle { jump++ }
        compose.onNodeWithText("Laden").assertExists()
        compose.onNodeWithText("Details").assertExists()
        compose.onNodeWithTag("booking-density-compact").assertIsSelected()
    }

    @Test
    fun privacyModeHidesTheAccountNameInTheHeader() {
        scope = Scope.OneAccount("1")
        masked = true
        show()
        compose.onAllNodesWithText("Haushaltskonto", substring = true).assertCountEquals(0)
    }

    @Test
    fun privacyModeHidesTheAmountBoundsInTheFilterDialog() {
        show()
        compose.onNodeWithText("Details").performClick()
        compose.onNodeWithText("Von").performScrollTo().performTextInput("123,45")
        compose.onAllNodesWithText("123,45", substring = true).assertCountEquals(1)
        compose.runOnIdle { masked = true }
        compose.onAllNodesWithText("123,45", substring = true).assertCountEquals(0)
    }
}
