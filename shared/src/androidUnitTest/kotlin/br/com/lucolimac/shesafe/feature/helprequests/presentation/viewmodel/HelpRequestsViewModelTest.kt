package br.com.lucolimac.shesafe.feature.helprequests.presentation.viewmodel

import br.com.lucolimac.shesafe.core.domain.model.AppError
import br.com.lucolimac.shesafe.feature.helprequests.domain.model.HelpRequest
import br.com.lucolimac.shesafe.feature.helprequests.domain.usecase.ObserveHelpRequestsUseCase
import br.com.lucolimac.shesafe.feature.helprequests.domain.usecase.RefreshHelpRequestsUseCase
import br.com.lucolimac.shesafe.platform.LocationCoordinates
import br.com.lucolimac.shesafe.test.fakes.FakeHelpRequestRepository
import br.com.lucolimac.shesafe.test.junit5.MainDispatcherExtension
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import shesafe.shared.generated.resources.Res
import shesafe.shared.generated.resources.error_no_connection

/**
 * JUnit 5 unit tests for [HelpRequestsViewModel] leveraging [MainDispatcherExtension], `@Nested`,
 * and descriptive backtick test names.
 */
@ExtendWith(MainDispatcherExtension::class)
@DisplayName("HelpRequestsViewModel")
class HelpRequestsViewModelTest {

    private fun sampleRequest(
        id: String = "req_1",
        withLocation: Boolean = true,
    ): HelpRequest = HelpRequest(
        id = id,
        phoneNumbers = listOf("11999998888", "21988887777"),
        location = if (withLocation) LocationCoordinates(-23.55052, -46.633308) else null,
        createdAt = Instant.fromEpochMilliseconds(1_735_689_600_000L),
    )

    @Nested
    @DisplayName("Quando o historico local esta vazio")
    inner class WhenCacheIsEmpty {

        @Test
        fun `deve concluir carregamento sem erro quando refresh remoto tem sucesso`() = runTest {
            val repository = FakeHelpRequestRepository()
            val viewModel = HelpRequestsViewModel(
                observeHelpRequestsUseCase = ObserveHelpRequestsUseCase(repository),
                refreshHelpRequestsUseCase = RefreshHelpRequestsUseCase(repository),
            )

            assertFalse(viewModel.uiState.value.isLoading)
            assertTrue(viewModel.uiState.value.helpRequests.isEmpty())
            assertNull(viewModel.uiState.value.errorResource)
        }

        @Test
        fun `deve expor errorResource quando refresh falha e limpar erro ao tentar novamente`() = runTest {
            val repository = FakeHelpRequestRepository().apply {
                refreshError = AppError.Network.NoConnection
            }
            val viewModel = HelpRequestsViewModel(
                observeHelpRequestsUseCase = ObserveHelpRequestsUseCase(repository),
                refreshHelpRequestsUseCase = RefreshHelpRequestsUseCase(repository),
            )

            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(Res.string.error_no_connection, viewModel.uiState.value.errorResource)

            repository.refreshError = null
            repository.registerHelpRequest(sampleRequest(id = "req_recovered"))
            viewModel.refresh()

            assertFalse(viewModel.uiState.value.isLoading)
            assertNull(viewModel.uiState.value.errorResource)
            assertEquals(1, viewModel.uiState.value.helpRequests.size)
            assertEquals("req_recovered", viewModel.uiState.value.helpRequests.first().id)
        }
    }

    @Nested
    @DisplayName("Quando ja existem pedidos em cache local")
    inner class WhenCacheIsPopulated {

        @Test
        fun `deve preservar itens em cache e suprimir banner de erro se refresh falhar offline`() = runTest {
            val cached = sampleRequest(id = "cached_1")
            val repository = FakeHelpRequestRepository(initialRequests = listOf(cached)).apply {
                refreshError = AppError.Network.NoConnection
            }

            val viewModel = HelpRequestsViewModel(
                observeHelpRequestsUseCase = ObserveHelpRequestsUseCase(repository),
                refreshHelpRequestsUseCase = RefreshHelpRequestsUseCase(repository),
            )

            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(listOf(cached), viewModel.uiState.value.helpRequests)
            assertNull(viewModel.uiState.value.errorResource)
            assertEquals(
                "https://www.google.com/maps/search/?api=1&query=-23.55052,-46.633308",
                viewModel.uiState.value.helpRequests.first().mapLink,
            )
        }
    }
}
