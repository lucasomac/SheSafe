package br.com.lucolimac.shesafe.presentation.viewmodel

import app.cash.turbine.test
import br.com.lucolimac.shesafe.core.domain.event.AppEventBusImpl
import br.com.lucolimac.shesafe.core.domain.model.AppError
import br.com.lucolimac.shesafe.core.domain.model.Resource
import br.com.lucolimac.shesafe.core.domain.model.isRecoverable
import br.com.lucolimac.shesafe.feature.auth.domain.usecase.GetCurrentUserUseCase
import br.com.lucolimac.shesafe.feature.auth.domain.usecase.ObserveCurrentUserUseCase
import br.com.lucolimac.shesafe.feature.auth.domain.usecase.SignInWithGoogleUseCase
import br.com.lucolimac.shesafe.feature.auth.presentation.viewmodel.AuthEvent
import br.com.lucolimac.shesafe.feature.auth.presentation.viewmodel.AuthViewModel
import br.com.lucolimac.shesafe.feature.contacts.domain.model.SecureContact
import br.com.lucolimac.shesafe.feature.contacts.domain.usecase.DeleteSecureContactUseCase
import br.com.lucolimac.shesafe.feature.contacts.domain.usecase.GetSecureContactByPhoneUseCase
import br.com.lucolimac.shesafe.feature.contacts.domain.usecase.ObserveSecureContactsUseCase
import br.com.lucolimac.shesafe.feature.contacts.domain.usecase.RefreshSecureContactsUseCase
import br.com.lucolimac.shesafe.feature.contacts.domain.usecase.SaveSecureContactUseCase
import br.com.lucolimac.shesafe.feature.contacts.presentation.viewmodel.RegisterContactEvent
import br.com.lucolimac.shesafe.feature.contacts.presentation.viewmodel.RegisterSecureContactViewModel
import br.com.lucolimac.shesafe.feature.contacts.presentation.viewmodel.SecureContactsEvent
import br.com.lucolimac.shesafe.feature.contacts.presentation.viewmodel.SecureContactsViewModel
import br.com.lucolimac.shesafe.test.fakes.FakeAuthRepository
import br.com.lucolimac.shesafe.test.fakes.FakeSecureContactRepository
import br.com.lucolimac.shesafe.test.junit5.MainDispatcherExtension
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

/**
 * JUnit 5 unit tests covering authentication error/external-provider branches in [AuthViewModel],
 * edit/delete failure flows in [SecureContactsViewModel] and [RegisterSecureContactViewModel],
 * and error recoverability classification in [AppError].
 */
@ExtendWith(MainDispatcherExtension::class)
@DisplayName("Fluxos complementares de AuthViewModel, ContactsViewModels e AppError")
class AuthAndContactsEdgeCasesTest {

    @Nested
    @DisplayName("AppError.isRecoverable")
    inner class AppErrorRecoverabilityTests {

        @Test
        fun `deve classificar corretamente erros recuperaveis e permanentes`() {
            assertTrue(AppError.Network.NoConnection.isRecoverable)
            assertTrue(AppError.Network.Timeout.isRecoverable)
            assertTrue(AppError.Network.RateLimited(retryAfterSeconds = 30).isRecoverable)
            assertTrue(AppError.Network.ServerError(code = 503, details = "Unavailable").isRecoverable)
            assertTrue(AppError.Database.WriteFailure("IO").isRecoverable)
            assertTrue(AppError.Delivery.GatewayRejected("SMS_DEV", "Busy").isRecoverable)

            assertFalse(AppError.Network.ServerError(code = 400).isRecoverable)
            assertFalse(AppError.Network.Unauthorized.isRecoverable)
            assertFalse(AppError.Auth.Unauthenticated.isRecoverable)
            assertFalse(AppError.Permission.LocationDenied.isRecoverable)
            assertFalse(AppError.Permission.SmsDenied.isRecoverable)
            assertFalse(AppError.Database.ReadFailure("Corrupt").isRecoverable)
            assertFalse(AppError.Unexpected("Crash").isRecoverable)
        }
    }

    @Nested
    @DisplayName("AuthViewModel")
    inner class AuthViewModelTests {

        @Test
        fun `deve expor erro e emitir ShowMessage quando login Google ou provedor externo falhar`() =
            runTest {
                val authRepo = FakeAuthRepository().apply {
                    signInResult = Resource.Error(AppError.Auth.SignInFailed("Invalid token"))
                }
                val viewModel = AuthViewModel(
                    observeCurrentUserUseCase = ObserveCurrentUserUseCase(authRepo),
                    getCurrentUserUseCase = GetCurrentUserUseCase(authRepo),
                    signInWithGoogleUseCase = SignInWithGoogleUseCase(authRepo, AppEventBusImpl()),
                )

                viewModel.events.test {
                    viewModel.onGoogleTokensReceived(idToken = "bad_token", accessToken = null)
                    val firstEvent = awaitItem()
                    assertTrue(firstEvent is AuthEvent.ShowMessage)
                    assertNotNull(viewModel.uiState.value.errorResource)
                    assertFalse(viewModel.uiState.value.isAuthenticated)

                    viewModel.onExternalAuthFailure("OAuth cancelled")
                    val failureEvent = awaitItem()
                    assertTrue(failureEvent is AuthEvent.ShowMessage)
                    assertNotNull(viewModel.uiState.value.errorResource)

                    viewModel.onExternalAuthSuccess()
                    assertEquals(AuthEvent.NavigateToHome, awaitItem())
                    assertTrue(viewModel.uiState.value.isAuthenticated)
                    assertNull(viewModel.uiState.value.errorResource)
                    cancelAndIgnoreRemainingEvents()
                }
            }
    }

    @Nested
    @DisplayName("SecureContactsViewModel e RegisterSecureContactViewModel")
    inner class ContactsViewModelsTests {

        @Test
        fun `deve emitir NavigateToEdit cancelar exclusao e emitir ShowMessage quando delete falhar`() =
            runTest {
                val maria = SecureContact(name = "Maria", phoneNumber = "11999998888")
                val repo = FakeSecureContactRepository(listOf(maria)).apply {
                    mutationError = AppError.Database.WriteFailure("Disk full")
                }
                val viewModel = SecureContactsViewModel(
                    observeSecureContactsUseCase = ObserveSecureContactsUseCase(repo),
                    refreshSecureContactsUseCase = RefreshSecureContactsUseCase(repo),
                    deleteSecureContactUseCase = DeleteSecureContactUseCase(
                        repo, AppEventBusImpl()
                    ),
                )

                viewModel.onRequestDeleteContact(maria)
                assertEquals(maria, viewModel.uiState.value.contactPendingDelete)
                viewModel.onDismissDeleteSheet()
                assertNull(viewModel.uiState.value.contactPendingDelete)

                viewModel.events.test {
                    viewModel.onEditContactClicked(maria)
                    assertEquals(SecureContactsEvent.NavigateToEdit("11999998888"), awaitItem())

                    viewModel.onRequestDeleteContact(maria)
                    viewModel.onConfirmDeleteContact()
                    assertTrue(awaitItem() is SecureContactsEvent.ShowMessage)
                    cancelAndIgnoreRemainingEvents()
                }
            }

        @Test
        fun `deve carregar contato em modo edicao atualizar telefone existente e tratar contato inexistente`() =
            runTest {
                val existing = SecureContact(name = "Ana", phoneNumber = "11988887777")
                val repo = FakeSecureContactRepository(listOf(existing))
                val viewModel = RegisterSecureContactViewModel(
                    getSecureContactByPhoneUseCase = GetSecureContactByPhoneUseCase(repo),
                    saveSecureContactUseCase = SaveSecureContactUseCase(repo, AppEventBusImpl()),
                )

                viewModel.initialize("(11) 98888-7777")
                assertTrue(viewModel.uiState.value.isEditMode)
                assertEquals("Ana", viewModel.uiState.value.name)
                assertEquals("11988887777", viewModel.uiState.value.phoneNumber)

                // Idempotent re-initialization with same normalized phone
                viewModel.initialize("11988887777")

                // Inputs exceeding 11 digits are ignored
                viewModel.onPhoneChanged("1198888777799")
                assertEquals("11988887777", viewModel.uiState.value.phoneNumber)

                // Update existing contact phone number
                viewModel.onNameChanged("Ana Atualizada")
                viewModel.onPhoneChanged("11977776666")
                viewModel.events.test {
                    viewModel.onSaveClicked()
                    assertEquals(RegisterContactEvent.NavigateBack, awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
                assertTrue(repo.getSecureContactByPhone("11977776666") is Resource.Success)

                // Missing contact during edit initialization emits ShowMessage + NavigateBack
                val missingVm = RegisterSecureContactViewModel(
                    getSecureContactByPhoneUseCase = GetSecureContactByPhoneUseCase(repo),
                    saveSecureContactUseCase = SaveSecureContactUseCase(repo, AppEventBusImpl()),
                )
                missingVm.events.test {
                    missingVm.initialize("21900001111")
                    assertTrue(awaitItem() is RegisterContactEvent.ShowMessage)
                    assertEquals(RegisterContactEvent.NavigateBack, awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            }
    }
}
