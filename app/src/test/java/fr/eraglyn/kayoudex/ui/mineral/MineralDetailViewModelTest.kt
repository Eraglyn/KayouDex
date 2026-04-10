package fr.eraglyn.kayoudex.ui.mineral

import app.cash.turbine.test
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CollectionEntryCreate
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.domain.Mineral
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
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
 * Tests unitaires pour MineralDetailViewModel.
 *
 * Teste le système de focus automatique et la gestion des spécimens.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MineralDetailViewModelTest {

    private lateinit var repository: KayouRepository
    private lateinit var viewModel: MineralDetailViewModel
    private val testDispatcher = StandardTestDispatcher()

    private val mineralId = 1L
    private val mineral = Mineral(
        id = mineralId,
        exportId = "uuid-min-1",
        name = "Quartz",
        familyId = 1L,
        familyName = "Silicates",
        crystalSystem = "Trigonal",
        hardness = 7.0,
        opticalIndex1 = 1.54,
        opticalIndex2 = 1.55,
        birefringence = "Non"
    )

    private val entry1 = CollectionEntry(
        id = 1L,
        exportId = "uuid-entry-1",
        mineralId = mineralId,
        photoUri = "photo1.jpg",
        color = "Transparent",
        cutState = CutState.RAW,
        cutShape = null,
        provenance = "Brésil",
        description = null,
        createdAt = 1000L
    )

    private val entry2 = CollectionEntry(
        id = 2L,
        exportId = "uuid-entry-2",
        mineralId = mineralId,
        photoUri = "photo2.jpg",
        color = "Rose",
        cutState = CutState.CUT,
        cutShape = "Cabochon",
        provenance = "Madagascar",
        description = null,
        createdAt = 2000L
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)

        coEvery { repository.getMineralById(mineralId) } returns mineral
        every { repository.observeEntriesByMineral(mineralId) } returns flowOf(listOf(entry1, entry2))

        viewModel = MineralDetailViewModel(repository, mineralId)
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should load mineral and entries`() = runTest {
        viewModel.uiState.test {
            val state = awaitItem()

            assertNotNull(state.mineral)
            assertEquals("Quartz", state.mineral?.name)
            assertEquals(2, state.entries.size)
            assertNull(state.error)
        }
    }

    @Test
    fun `focus should default to first entry`() = runTest {
        viewModel.uiState.test {
            val state = awaitItem()

            assertEquals(1L, state.focusedEntryId) // Premier par défaut
            assertNotNull(state.focusedEntry)
            assertEquals("Transparent", state.focusedEntry?.color)
        }
    }

    @Test
    fun `setFocusedEntry should change focus`() = runTest {
        viewModel.uiState.test {
            skipItems(1) // Skip initial state

            viewModel.setFocusedEntry(2L)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = awaitItem()
            assertEquals(2L, state.focusedEntryId)
            assertEquals("Rose", state.focusedEntry?.color)
        }
    }

    @Test
    fun `focusedEntry should return entry matching focusedEntryId`() = runTest {
        viewModel.setFocusedEntry(2L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()

            assertEquals(2L, state.focusedEntry?.id)
            assertEquals("Rose", state.focusedEntry?.color)
            assertEquals(CutState.CUT, state.focusedEntry?.cutState)
        }
    }

    @Test
    fun `focusedEntry should fallback to first if focusedEntryId not found`() = runTest {
        viewModel.setFocusedEntry(999L) // ID inexistant
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()

            // Devrait fallback sur le premier
            assertNotNull(state.focusedEntry)
            assertEquals(1L, state.focusedEntry?.id)
        }
    }

    @Test
    fun `focusedEntry should be null when no entries`() = runTest {
        every { repository.observeEntriesByMineral(mineralId) } returns flowOf(emptyList())

        val emptyViewModel = MineralDetailViewModel(repository, mineralId)
        testDispatcher.scheduler.advanceUntilIdle()

        emptyViewModel.uiState.test {
            val state = awaitItem()

            assertNull(state.focusedEntry)
            assertNull(state.focusedEntryId)
        }
    }

    @Test
    fun `addEntry should call repository`() = runTest {
        coEvery { repository.addEntry(any()) } returns 1L

        val newEntry = CollectionEntryCreate(
            mineralId = mineralId,
            photoUri = "photo3.jpg",
            color = "Bleu",
            cutState = CutState.RAW,
            cutShape = null,
            provenance = "France",
            description = null
        )

        viewModel.addEntry(newEntry)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) {
            repository.addEntry(match {
                it.mineralId == mineralId &&
                it.color == "Bleu" &&
                it.cutState == CutState.RAW
            })
        }
    }

    @Test
    fun `updateEntry should call repository`() = runTest {
        coEvery { repository.updateEntry(any()) } returns Unit

        val updatedEntry = entry1.copy(color = "Fumé")

        viewModel.updateEntry(updatedEntry)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) {
            repository.updateEntry(match {
                it.id == 1L &&
                it.color == "Fumé"
            })
        }
    }

    @Test
    fun `deleteEntry should call repository`() = runTest {
        coEvery { repository.deleteEntry(any()) } returns Unit

        viewModel.deleteEntry(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { repository.deleteEntry(1L) }
    }

    @Test
    fun `deleting focused entry should call repository`() = runTest {
        // Setup : 2 entrées, focus sur la première
        viewModel.setFocusedEntry(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        coEvery { repository.deleteEntry(1L) } returns Unit

        viewModel.deleteEntry(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        // Vérifier que la suppression a été appelée
        coVerify(exactly = 1) { repository.deleteEntry(1L) }
    }

    @Test
    fun `error handling should update error state`() = runTest {
        coEvery { repository.getMineralById(mineralId) } throws Exception("DB Error")

        val errorViewModel = MineralDetailViewModel(repository, mineralId)
        testDispatcher.scheduler.advanceUntilIdle()

        errorViewModel.uiState.test {
            val state = awaitItem()

            assertNotNull(state.error)
            assertTrue(state.error!!.contains("Error"))
        }
    }

    @Test
    fun `clearError should reset error state`() = runTest {
        coEvery { repository.addEntry(any()) } throws Exception("Test error")

        val newEntry = CollectionEntryCreate(
            mineralId = mineralId,
            photoUri = null,
            color = "Test",
            cutState = CutState.RAW,
            cutShape = null,
            provenance = "Test",
            description = null
        )

        viewModel.addEntry(newEntry)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            skipItems(1)

            viewModel.clearError()
            testDispatcher.scheduler.advanceUntilIdle()

            val state = awaitItem()
            assertNull(state.error)
        }
    }
}
