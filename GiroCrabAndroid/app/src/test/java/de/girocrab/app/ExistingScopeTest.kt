package de.girocrab.app

import de.girocrab.app.model.Account
import de.girocrab.app.model.AccountKind
import de.girocrab.app.model.Scope
import org.junit.Assert.assertEquals
import org.junit.Test

/** Rückkehr aus „Vermögen“: die gemerkte Kontoauswahl gilt nur, solange es das Konto noch gibt. */
class ExistingScopeTest {
    private val accounts = listOf(Account("1", "g1", "Musterbank", "Girokonto", null, AccountKind.Giro, 0))

    @Test
    fun anExistingChoiceStays() {
        for (scope in listOf(Scope.All, Scope.Group("g1"), Scope.OneAccount("1"))) {
            assertEquals(scope, existingScope(scope, accounts))
        }
    }

    @Test
    fun aDeletedAccountOrGroupFallsBackToAllAccounts() {
        assertEquals(Scope.All, existingScope(Scope.OneAccount("9"), accounts))
        assertEquals(Scope.All, existingScope(Scope.Group("g9"), accounts))
    }
}
