package fr.eraglyn.kayoudex.ui.home

import app.cash.turbine.test
import fr.eraglyn.kayoudex.domain.Family
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.domain.Mineral
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Tests unitaires pour HomeViewModel.
 *
 * Teste la logique de regroupement, tri, filtrage et gestion du mode suppression.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private lateinit var repository: KayouRepository
    private lateinit var viewModel: HomeViewModel
    private val testDispatcher = StandardTestDispatcher()

    // Données de test
    private val families = listOf(
        Family(1, "Silicates"),
        Family(2, "Carbonates")
    )

    private val minerals = listOf(
        Mineral(1, "Quartz", 1, "Silicates", "Trigonal", 7.0, 1.54, 1.55, "Non"),
        Mineral(2, "Calcite", 2, "Carbonates", "Trigonal", 3.0, 1.48, 1.66, "Oui"),
        Mineral(3, "Feldspath", 1, "Silicates", "Triclinique", 6.0, 1.52, 1.53, "Oui")
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)

        // Configuration du repository mock
        every { repository.observeFamilies() } returns flowOf(families)
        every { repository.observeMinerals() } returns flowOf(minerals)
        every { repository.observeCollectedMineralCount() } returns flowOf(1)
        every { repository.observeCollectedMineralIds() } returns flowOf(setOf(1L))
        every { repository.observeEntryCountByMineralId() } returns flowOf(mapOf(1L to 2))
        every { repository.observeFirstPhotoUriByMineralId() } returns flowOf(mapOf(1L to "photo.jpg"))

        viewModel = HomeViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should have correct default values`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = expectMostRecentItem()

            assertEquals(3, state.minerals.size)
            assertEquals(2, state.families.size)
            assertEquals(1, state.collectedCount)
            assertEquals(3, state.totalCount)
            assertFalse(state.isDeleteMode)
            assertTrue(state.selectedForDeletion.isEmpty())
            assertEquals(GroupingMode.BY_FAMILY, state.groupingMode)
        }
    }

    @Test
    fun `grouping by family should organize minerals correctly`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = expectMostRecentItem()

            val groupedByFamily = state.groupedMinerals

            assertEquals(2, groupedByFamily.size)
            assertTrue(groupedByFamily.containsKey("Silicates"))
            assertTrue(groupedByFamily.containsKey("Carbonates"))
            assertEquals(2, groupedByFamily["Silicates"]?.size)
            assertEquals(1, groupedByFamily["Carbonates"]?.size)
        }
    }

    @Test
    fun `grouping by hardness should sort minerals correctly`() = runTest {
        viewModel.setGroupingMode(GroupingMode.BY_HARDNESS)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()

            val groups = state.groupedMinerals.keys.toList()
            // Doit être trié par dureté croissante : 3.0, 6.0, 7.0
            assertTrue(groups.isNotEmpty())
            assertTrue(groups.any { it.contains("3.0") })
        }
    }

    @Test
    fun `grouping by collection status should separate collected and not collected`() = runTest {
        viewModel.setGroupingMode(GroupingMode.BY_COLLECTION_STATUS)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()

            val groups = state.groupedMinerals
            // Vérifier que les groupes existent
            assertTrue(groups.isNotEmpty())
            // Au moins un minéral est collecté (Quartz)
            val collectedKey = groups.keys.find { it.contains("Collecté") || it.contains("collecté") }
            assertNotNull(collectedKey)
        }
    }

    @Test
    fun `toggle delete mode should switch state`() = runTest {
        viewModel.uiState.test {
            val initialState = awaitItem()
            assertFalse(initialState.isDeleteMode)

            viewModel.toggleDeleteMode()
            testDispatcher.scheduler.advanceUntilIdle()

            val newState = awaitItem()
            assertTrue(newState.isDeleteMode)
        }
    }

    @Test
    fun `toggle selection should add and remove minerals`() = runTest {
        viewModel.toggleDeleteMode()
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            skipItems(1) // Skip initial state

            viewModel.toggleSelection(1L)
            testDispatcher.scheduler.advanceUntilIdle()

            val stateAfterAdd = awaitItem()
            assertTrue(stateAfterAdd.selectedForDeletion.contains(1L))

            viewModel.toggleSelection(1L)
            testDispatcher.scheduler.advanceUntilIdle()

            val stateAfterRemove = awaitItem()
            assertFalse(stateAfterRemove.selectedForDeletion.contains(1L))
        }
    }

    @Test
    fun `delete selected minerals should call repository`() = runTest {
        coEvery { repository.deleteMineral(any()) } returns Unit

        viewModel.toggleDeleteMode()
        viewModel.toggleSelection(1L)
        viewModel.toggleSelection(2L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.deleteSelectedMinerals()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { repository.deleteMineral(1L) }
        coVerify(exactly = 1) { repository.deleteMineral(2L) }
    }

    @Test
    fun `add mineral should call repository with correct data`() = runTest {
        coEvery { repository.addMineral(any()) } returns 1L

        viewModel.addMineral(
            name = "Améthyste",
            familyName = "Silicates",
            crystalSystem = "Trigonal",
            hardness = 7.0,
            optical1 = 1.54,
            optical2 = 1.55,
            birefringence = "Non"
        )
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify {
            repository.addMineral(match {
                it.name == "Améthyste" &&
                it.familyName == "Silicates" &&
                it.crystalSystem == "Trigonal" &&
                it.hardness == 7.0
            })
        }
    }

    @Test
    fun `statistics should be calculated correctly`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = expectMostRecentItem()

            assertEquals(1, state.collectedCount)
            assertEquals(3, state.totalCount)
            assertEquals(2, state.families.size) // Utiliser families.size au lieu de familyCount

            // Vérifier familyCollectedStats
            val stats = state.familyCollectedStats
            assertEquals(1, stats["Silicates"]?.first) // 1 collecté sur 2
            assertEquals(2, stats["Silicates"]?.second)
            assertEquals(0, stats["Carbonates"]?.first) // 0 collecté sur 1
            assertEquals(1, stats["Carbonates"]?.second)
        }
    }

    @Test
    fun `exiting delete mode should clear selection`() = runTest {
        viewModel.toggleDeleteMode()
        viewModel.toggleSelection(1L)
        viewModel.toggleSelection(2L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            skipItems(1)

            viewModel.toggleDeleteMode() // Exit delete mode
            testDispatcher.scheduler.advanceUntilIdle()

            val state = awaitItem()
            assertFalse(state.isDeleteMode)
            assertTrue(state.selectedForDeletion.isEmpty())
        }
    }
}
