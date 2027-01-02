package de.girocrab.app.ui.screens

import de.girocrab.app.model.Account
import de.girocrab.app.model.AccountGroup
import de.girocrab.app.model.AccountKind
import de.girocrab.app.model.BookingFilter
import de.girocrab.app.model.ConnectorKind
import de.girocrab.app.model.Scope
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The filter dialog must not turn a search-derived category into an explicit choice (#4529). */
class BookingFilterDialogTest {

    @Test
    fun searchDerivedCategoryIsNotCarriedIntoTheDialog() {
        val filter = BookingFilter(categoryId = "1")
        assertNull(dialogBaseFilter(filter, searchAppliedCategoryId = "1").categoryId)
    }

    @Test
    fun explicitCategoryStaysInTheDialog() {
        val filter = BookingFilter(categoryId = "2")
        assertEquals("2", dialogBaseFilter(filter, searchAppliedCategoryId = "1").categoryId)
        assertEquals("2", dialogBaseFilter(filter, searchAppliedCategoryId = null).categoryId)
    }

    private fun account(id: String, group: String, archived: Boolean = false, hidden: Boolean = false) = Account(
        id = id, groupId = group, bankName = "Musterbank", name = "Konto $id", iban = null,
        kind = AccountKind.Giro, balanceCents = 0, archived = archived, hidden = hidden,
    )

    private val accounts = listOf(
        account("1", "g1"),
        account("2", "g2", archived = true),
        account("3", "g1", hidden = true),
    )
    private val groups = listOf("g1", "g2", "g3").map { AccountGroup(it, it, ConnectorKind.Manual, 0xFF000000) }

    @Test
    fun hiddenAndArchivedAccountsAndEmptyGroupsAreNotOffered() {
        assertEquals(listOf("1"), filterDialogAccounts(accounts, Scope.All).map { it.id })
        assertEquals(listOf("g1"), filterDialogGroups(accounts, groups, Scope.All).map { it.id })
    }

    @Test
    fun theCurrentChoiceStaysAvailable() {
        assertEquals(listOf("1", "2"), filterDialogAccounts(accounts, Scope.OneAccount("2")).map { it.id })
        assertEquals(listOf("g1", "g2"), filterDialogGroups(accounts, groups, Scope.Group("g2")).map { it.id })
    }

    @Test
    fun customRangeWithoutDatesMeansAll() {
        assertEquals(TimeRange.All, effectiveRange(TimeRange.Custom, "", " "))
        assertEquals(TimeRange.Custom, effectiveRange(TimeRange.Custom, "2026-12-01", ""))
        assertEquals(TimeRange.Days30, effectiveRange(TimeRange.Days30, "", ""))
    }

    @Test
    fun openingTheDialogShowsTheRangeThatIsReallyApplied() {
        val today = LocalDate.of(2027, 1, 2)
        val preset = BookingFilter(from = TimeRange.Days30.presetFrom(today))
        assertEquals(TimeRange.Days30, shownRange(TimeRange.Days30, preset, today))
        assertEquals(TimeRange.Custom, shownRange(TimeRange.All, preset, today))
        // Der Zeitraum wurde von anderer Stelle geleert: nicht weiter „Benutzerdefiniert“.
        assertEquals(TimeRange.All, shownRange(TimeRange.Custom, BookingFilter(), today))
    }
}
