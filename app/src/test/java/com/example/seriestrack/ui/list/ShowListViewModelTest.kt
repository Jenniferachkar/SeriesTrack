package com.example.seriestrack.ui.list

import com.example.seriestrack.MainDispatcherRule
import com.example.seriestrack.data.repository.ShowRepository
import com.example.seriestrack.fake.FakeEpisodateApi
import com.example.seriestrack.ui.components.UiError
import com.google.gson.Gson
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.net.UnknownHostException

// tests de la pagination / recherche du ViewModel avec la fausse API
@OptIn(ExperimentalCoroutinesApi::class)
class ShowListViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = FakeEpisodateApi()
    private fun createVm() = ShowListViewModel(ShowRepository(api, Gson()))

    // petit raccourci : l'etat actuel en Success (le test plante si c'est pas un Success)
    private fun ShowListViewModel.success() = uiState.value as ShowListUiState.Success

    @Test
    fun `au demarrage la page 1 des populaires est chargee`() = runTest {
        val vm = createVm()
        assertEquals(ShowListUiState.Loading, vm.uiState.value)

        advanceUntilIdle()

        assertEquals(20, vm.success().shows.size)
        assertTrue(vm.success().canLoadMore)
        assertEquals(listOf("popular:1"), api.calls)
    }

    @Test
    fun `loadNextPage ajoute la page suivante a la liste`() = runTest {
        val vm = createVm()
        advanceUntilIdle()

        vm.loadNextPage()
        advanceUntilIdle()

        assertEquals(40, vm.success().shows.size)
        assertEquals(listOf("popular:1", "popular:2"), api.calls)
    }

    @Test
    fun `pas d appel en double pendant un chargement`() = runTest {
        val vm = createVm()
        advanceUntilIdle()
        api.delayMs = 1_000

        vm.loadNextPage()
        runCurrent()
        assertTrue(vm.success().isLoadingMore)
        vm.loadNextPage() // l'ecran peut rappeler pdt que ca charge
        vm.loadNextPage()
        advanceUntilIdle()

        assertEquals(listOf("popular:1", "popular:2"), api.calls)
    }

    @Test
    fun `on ne demande jamais de page apres la derniere`() = runTest {
        api.totalPages = 2
        val vm = createVm()
        advanceUntilIdle()
        vm.loadNextPage()
        advanceUntilIdle()

        assertFalse(vm.success().canLoadMore)
        vm.loadNextPage()
        advanceUntilIdle()

        assertEquals(listOf("popular:1", "popular:2"), api.calls)
    }

    @Test
    fun `les doublons entre deux pages sont supprimes`() = runTest {
        api.duplicateFromPreviousPage = true
        val vm = createVm()
        advanceUntilIdle()
        vm.loadNextPage()
        advanceUntilIdle()

        val ids = vm.success().shows.map { it.id }
        assertEquals(39, ids.size)
        assertEquals(ids.size, ids.toSet().size) // aucun id en double -> pas de crash de la grille
    }

    @Test
    fun `une nouvelle recherche repart de la page 1`() = runTest {
        val vm = createVm()
        advanceUntilIdle()
        vm.loadNextPage()
        advanceUntilIdle()

        vm.onQueryChange("arrow")
        vm.onSearch()
        advanceUntilIdle()

        assertEquals("search:arrow:1", api.calls.last())
        assertEquals(20, vm.success().shows.size)
        assertEquals("arrow", vm.success().query)
    }

    @Test
    fun `debounce - une seule recherche quand on tape vite`() = runTest {
        val vm = createVm()
        advanceUntilIdle()

        listOf("a", "ar", "arr", "arro", "arrow").forEach { text ->
            vm.onQueryChange(text)
            advanceTimeBy(100) // on tape une lettre ttes les 100 ms
        }
        // pas encore 500 ms depuis la derniere lettre -> rien
        advanceTimeBy(SEARCH_DEBOUNCE_MS - 150)
        runCurrent()
        assertTrue(api.calls.none { it.startsWith("search") })

        advanceUntilIdle()
        assertEquals(listOf("search:arrow:1"), api.calls.filter { it.startsWith("search") })
    }

    @Test
    fun `effacer la recherche revient aux populaires`() = runTest {
        val vm = createVm()
        advanceUntilIdle()
        vm.onQueryChange("arrow")
        vm.onSearch()
        advanceUntilIdle()

        vm.onClearQuery()
        advanceUntilIdle()

        assertEquals("", vm.query.value)
        assertEquals("", vm.success().query)
        assertEquals("popular:1", api.calls.last())
    }

    @Test
    fun `erreur reseau sur la page 1 puis reessayer`() = runTest {
        api.error = UnknownHostException("www.episodate.com")
        val vm = createVm()
        advanceUntilIdle()

        assertEquals(ShowListUiState.Error(UiError.NO_CONNECTION), vm.uiState.value)

        vm.retry()
        advanceUntilIdle()
        assertEquals(20, vm.success().shows.size)
    }

    @Test
    fun `erreur sur la page suivante garde la liste deja chargee`() = runTest {
        val vm = createVm()
        advanceUntilIdle()
        api.error = UnknownHostException()

        vm.loadNextPage()
        advanceUntilIdle()

        assertEquals(20, vm.success().shows.size)
        assertTrue(vm.success().loadMoreError)

        vm.retry() // doit retenter la page 2, pas la 1
        advanceUntilIdle()
        assertEquals("popular:2", api.calls.last())
        assertEquals(40, vm.success().shows.size)
    }

    @Test
    fun `pull to refresh recharge la page 1 sans effacer la liste`() = runTest {
        val vm = createVm()
        advanceUntilIdle()
        vm.loadNextPage()
        advanceUntilIdle()

        vm.refresh()
        assertTrue(vm.success().isRefreshing)
        assertEquals(40, vm.success().shows.size) // la liste reste affichée pdt le refresh

        advanceUntilIdle()
        assertFalse(vm.success().isRefreshing)
        assertEquals(20, vm.success().shows.size)
        assertEquals("popular:1", api.calls.last())
    }

    @Test
    fun `pull to refresh en erreur garde la liste et previent l ecran`() = runTest {
        val vm = createVm()
        advanceUntilIdle()
        api.error = UnknownHostException()

        vm.refresh()
        advanceUntilIdle()

        assertEquals(20, vm.success().shows.size)
        assertTrue(vm.success().refreshFailed)

        vm.onRefreshErrorShown()
        assertFalse(vm.success().refreshFailed)
    }
}
