package de.girocrab.app.model

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Regression tests for applying search and dialog filter together (CodeRabbit review #4529). */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class BookingSearchFilterTest {

    private val models = mutableListOf<AppViewModel>()

    private val categories = listOf(
        Category(id = "1", name = "Lebensmittel"),
        Category(id = "2", name = "Freizeit"),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        // nothing of a model may still run on Main while it is reset
        runBlocking { models.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        Dispatchers.resetMain()
    }

    private fun vm(): AppViewModel {
        val snapshot = VaultSnapshot(categories = categories)
        val vault = FakeDebitVault(current = snapshot)
        val vm = AppViewModel(ioDispatcher = Dispatchers.Unconfined).also { models += it }
        vm.adoptOwnVault(snapshot, vault)
        return vm
    }

    @Test
    fun searchResolvesCategoryWhenFilterHasNone() {
        val vm = vm()
        vm.setSearchAndFilter("Lebensmittel", BookingFilter())
        assertEquals("1", vm.state.value.filter.categoryId)
        assertEquals("1", vm.state.value.searchAppliedCategoryId)
    }

    @Test
    fun clearingSearchRemovesSearchDerivedCategory() {
        val vm = vm()
        vm.setSearchAndFilter("Lebensmittel", BookingFilter())
        vm.setSearchAndFilter("", BookingFilter())
        assertNull(vm.state.value.filter.categoryId)
        assertNull(vm.state.value.searchAppliedCategoryId)
    }

    @Test
    fun changingSearchRecomputesCategory() {
        val vm = vm()
        vm.setSearchAndFilter("Lebensmittel", BookingFilter())
        vm.setSearchAndFilter("Freizeit", BookingFilter())
        assertEquals("2", vm.state.value.filter.categoryId)
        assertEquals("2", vm.state.value.searchAppliedCategoryId)
    }

    @Test
    fun explicitCategoryWinsOverSearch() {
        val vm = vm()
        vm.setSearchAndFilter("Freizeit", BookingFilter(categoryId = "1"))
        assertEquals("1", vm.state.value.filter.categoryId)
        assertNull(vm.state.value.searchAppliedCategoryId)
    }

    @Test
    fun uncategorizedChoiceWinsOverSearch() {
        val vm = vm()
        vm.setSearchAndFilter("Lebensmittel", BookingFilter(uncategorizedOnly = true))
        assertTrue(vm.state.value.filter.uncategorizedOnly)
        assertNull(vm.state.value.filter.categoryId)
        assertNull(vm.state.value.searchAppliedCategoryId)
    }

    @Test
    fun jumpFromTheAnalysesDropsTheOldSearch() {
        val vm = vm()
        vm.setSearchAndFilter("Laden", BookingFilter())
        vm.showFromAnalytics(BookingFilter(categoryId = "2", direction = Direction.Expense))
        assertEquals("", vm.state.value.search)
        assertEquals("2", vm.state.value.filter.categoryId)
        assertEquals(Direction.Expense, vm.state.value.filter.direction)
    }
}
