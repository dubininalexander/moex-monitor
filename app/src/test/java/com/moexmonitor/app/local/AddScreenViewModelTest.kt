package com.moexmonitor.app.local

import com.moexmonitor.app.domain.models.PriceCandle
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.repository.SecurityRepository
import com.moexmonitor.app.domain.usecase.AddSecurityByIsinUseCase
import com.moexmonitor.app.testing.MainDispatcherRule
import com.moexmonitor.app.ui.screen.add.AddScreenUiAction
import com.moexmonitor.app.ui.screen.add.AddScreenUiEffect
import com.moexmonitor.app.ui.screen.add.AddScreenViewModel
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddScreenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun initialState_hasEmptyIsinNoErrorAndIsNotSaving() {
        val vm = addScreenViewModel()

        assertEquals("", vm.uiState.value.enteredIsin)
        assertNull(vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isSaving)
    }

    @Test
    fun isinChanged_updatesEnteredIsinAsTypedWithoutNormalization() {
        val vm = addScreenViewModel()

        val enteredIsin = " ru000a108eh4 "
        vm.onAction(AddScreenUiAction.IsinChanged(enteredIsin))

        assertEquals(enteredIsin, vm.uiState.value.enteredIsin)
        assertNull(vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isSaving)
    }

    @Test
    fun isinChanged_clearsPreviousErrorAndDoesNotEmitNewEffect() = runTest {
        val vm = addScreenViewModel()
        val effects = mutableListOf<AddScreenUiEffect>()
        backgroundScope.launch {
            vm.uiEffect.collect {
                effects += it
            }
        }

        runCurrent()

        vm.onAction(AddScreenUiAction.SaveClicked)
        runCurrent()

        assertEquals(1, effects.size)
        assertTrue(effects.single() is AddScreenUiEffect.IsinSavedError)
        assertNotNull(vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isSaving)

        val enteredIsin = " ru000a108eh4 "
        vm.onAction(AddScreenUiAction.IsinChanged(enteredIsin))
        runCurrent()

        assertEquals(1, effects.size)
        assertEquals(enteredIsin, vm.uiState.value.enteredIsin)
        assertNull(vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isSaving)
    }

    @Test
    fun saveClicked_withBlankIsin_showsErrorAndDoesNotCallUseCase() = runTest {
        val vm = addScreenViewModel()
        val effects = mutableListOf<AddScreenUiEffect>()
        backgroundScope.launch {
            vm.uiEffect.collect {
                effects += it
            }
        }

        runCurrent()

        vm.onAction(AddScreenUiAction.SaveClicked)
        runCurrent()

        assertEquals(1, effects.size)
        assertTrue(effects.single() is AddScreenUiEffect.IsinSavedError)
        assertNotNull(vm.uiState.value.errorMessage)
        assertEquals("Enter ISIN before saving", vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isSaving)
    }

    @Test
    fun saveClicked_withWhitespaceOnlyIsin_trimsToBlankAndShowsError() = runTest {
        val vm = addScreenViewModel()
        val effects = mutableListOf<AddScreenUiEffect>()
        backgroundScope.launch {
            vm.uiEffect.collect {
                effects += it
            }
        }
        runCurrent()

        val enteredIsin = "      "
        vm.onAction(AddScreenUiAction.IsinChanged(enteredIsin))
        runCurrent()

        vm.onAction(AddScreenUiAction.SaveClicked)
        runCurrent()

        assertEquals(1, effects.size)
        assertTrue(effects.single() is AddScreenUiEffect.IsinSavedError)
        assertNotNull(vm.uiState.value.errorMessage)
        assertEquals("Enter ISIN before saving", vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isSaving)
    }

    @Test
    fun saveClicked_normalizesIsinBeforeCallingUseCase() = runTest {
        val repo = FakeSecurityRepository()
        val useCase = AddSecurityByIsinUseCase(repo)
        val vm = AddScreenViewModel(useCase)

        val enteredIsin = " ru000a108eh4 "
        vm.onAction(AddScreenUiAction.IsinChanged(enteredIsin))
        runCurrent()

        vm.onAction(AddScreenUiAction.SaveClicked)
        runCurrent()

        assertEquals("RU000A108EH4", repo.requestedIsins.single())
        repo.addByIsinCompletableDeferred.complete(Unit)
    }

    @Test
    fun saveClicked_setsIsSavingAndClearsPreviousErrorWhileRequestIsPending() = runTest {
        val repo = FakeSecurityRepository()
        val useCase = AddSecurityByIsinUseCase(repo)
        val vm = AddScreenViewModel(useCase)

        val effects = mutableListOf<AddScreenUiEffect>()
        backgroundScope.launch {
            vm.uiEffect.collect {
                effects += it
            }
        }
        runCurrent()

        // generate error
        vm.onAction(AddScreenUiAction.IsinChanged("     "))
        runCurrent()

        vm.onAction(AddScreenUiAction.SaveClicked)
        runCurrent()
        assertNotNull(vm.uiState.value.errorMessage)
        assertEquals(1, effects.size)

        // enter valid isin and check that error is null, saving = true
        val enteredIsin = "ru000a108eh4"
        vm.onAction(AddScreenUiAction.IsinChanged(enteredIsin))
        vm.onAction(AddScreenUiAction.SaveClicked)
        runCurrent()
        assertNull(vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.isSaving)
        assertEquals(1, effects.size)

        // Finish adding and check saving = false
        repo.addByIsinCompletableDeferred.complete(Unit)
        runCurrent()
        assertFalse(vm.uiState.value.isSaving)
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(2, effects.size)
        assertTrue(effects.last() is AddScreenUiEffect.IsinSavedSucessefully,)
    }

    @Test
    fun saveClicked_success_updatesStateAndEmitsSuccessEffect() = runTest {
        val repo = FakeSecurityRepository()
        val useCase = AddSecurityByIsinUseCase(repo)
        val vm = AddScreenViewModel(useCase)

        val effects = mutableListOf<AddScreenUiEffect>()
        backgroundScope.launch {
            vm.uiEffect.collect {
                effects += it
            }
        }
        runCurrent()

        val enteredIsin = " ru000a108eh4 "
        vm.onAction(AddScreenUiAction.IsinChanged(enteredIsin))
        vm.onAction(AddScreenUiAction.SaveClicked)
        runCurrent()
        assertNull(vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.isSaving)

        // Finish adding and check saving = false
        repo.addByIsinCompletableDeferred.complete(Unit)
        runCurrent()
        assertFalse(vm.uiState.value.isSaving)
        assertNull(vm.uiState.value.errorMessage)
        assertEquals("RU000A108EH4", vm.uiState.value.enteredIsin)
        assertTrue(effects.single() is AddScreenUiEffect.IsinSavedSucessefully)
    }

    @Test
    fun saveClicked_error_updatesStateAndEmitsErrorEffect() = runTest{
        val repo = FakeSecurityRepository(addResult = AppResult.Error("some message"))
        val useCase = AddSecurityByIsinUseCase(repo)
        val vm = AddScreenViewModel(useCase)

        val effects = mutableListOf<AddScreenUiEffect>()
        backgroundScope.launch {
            vm.uiEffect.collect {
                effects += it
            }
        }
        runCurrent()
        val enteredIsin = " RU000A108EH4 "
        vm.onAction(AddScreenUiAction.IsinChanged(enteredIsin))

        vm.onAction(AddScreenUiAction.SaveClicked)
        runCurrent()
        assertNull(vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.isSaving)

        repo.addByIsinCompletableDeferred.complete(Unit)
        runCurrent()

        assertEquals("RU000A108EH4", vm.uiState.value.enteredIsin)
        assertFalse(vm.uiState.value.isSaving)
        assertNotNull(vm.uiState.value.errorMessage)
        assertTrue(effects.single() is AddScreenUiEffect.IsinSavedError)
    }

    @Test
    fun saveClicked_successThenNewIsin_canSaveSequentially() = runTest {
        val repo = FakeSecurityRepository()
        val useCase = AddSecurityByIsinUseCase(repo)
        val vm = AddScreenViewModel(useCase)

        val effects = mutableListOf<AddScreenUiEffect>()
        backgroundScope.launch {
            vm.uiEffect.collect {
                effects += it
            }
        }
        runCurrent()

        val enteredIsin = " ru000a108eh4 "
        vm.onAction(AddScreenUiAction.IsinChanged(enteredIsin))
        vm.onAction(AddScreenUiAction.SaveClicked)
        runCurrent()
        assertNull(vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.isSaving)

        repo.addByIsinCompletableDeferred.complete(Unit)
        runCurrent()
        assertFalse(vm.uiState.value.isSaving)
        assertNull(vm.uiState.value.errorMessage)
        assertEquals("RU000A108EH4", vm.uiState.value.enteredIsin)
        assertTrue(effects.single() is AddScreenUiEffect.IsinSavedSucessefully)

        val enteredIsin2 = " ru999a108eh4 "
        vm.onAction(AddScreenUiAction.IsinChanged(enteredIsin2))
        vm.onAction(AddScreenUiAction.SaveClicked)
        runCurrent()

        assertNull(vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.isSaving)

        repo.addByIsinCompletableDeferred.complete(Unit)
        runCurrent()
        assertFalse(vm.uiState.value.isSaving)
        assertNull(vm.uiState.value.errorMessage)
        assertEquals("RU999A108EH4", vm.uiState.value.enteredIsin)
    }

    private fun addScreenViewModel(): AddScreenViewModel {
        val repo = FakeSecurityRepository()
        val useCase = AddSecurityByIsinUseCase(repo)
        val vm = AddScreenViewModel(useCase)
        return vm
    }
}

private class FakeSecurityRepository(private val addResult : AppResult<Long> = AppResult.Success(1L)
) : SecurityRepository {
    val requestedIsins  = mutableListOf<String>()
    var addByIsinCompletableDeferred = CompletableDeferred<Unit>()

    override suspend fun addSecurityByIsin(isin: String): AppResult<Long> {
        requestedIsins.add(isin)
        if(addByIsinCompletableDeferred.isCompleted) addByIsinCompletableDeferred = CompletableDeferred<Unit>()
        addByIsinCompletableDeferred.await()
        return addResult
    }
    override suspend fun getSavedSecurities(): AppResult<List<SavedSecurity>> = error("Not used")
    override fun observeSavedSecurities(): Flow<List<SavedSecurity>> = emptyFlow()
    override suspend fun getSavedSecurityByIsin(isin: String): AppResult<SavedSecurity> = error("Not used")
    override suspend fun removeSecurity(isin: String): AppResult<Int> = error("Not used")
    override suspend fun refreshSecurity(isin: String): AppResult<SavedSecurity> = error("Not used")
    override suspend fun getSecurityPriceChart(
        security: SavedSecurity,
        days: Int,
    ): AppResult<List<PriceCandle>> = error("Not used")
    override suspend fun refreshAllSecurities(): AppResult<List<AppResult<SavedSecurity>>> = error("Not used")
    override suspend fun getSecuritiesCount(): AppResult<Long> = error("Not used")
}