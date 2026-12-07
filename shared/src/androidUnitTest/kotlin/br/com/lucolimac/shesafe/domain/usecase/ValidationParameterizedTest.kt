package br.com.lucolimac.shesafe.domain.usecase

import br.com.lucolimac.shesafe.core.domain.event.AppEventBusImpl
import br.com.lucolimac.shesafe.core.domain.model.AppError
import br.com.lucolimac.shesafe.core.domain.model.Resource
import br.com.lucolimac.shesafe.feature.contacts.domain.model.SecureContact
import br.com.lucolimac.shesafe.feature.contacts.domain.usecase.SaveSecureContactUseCase
import br.com.lucolimac.shesafe.feature.profile.domain.usecase.UpdateHelpMessageUseCase
import br.com.lucolimac.shesafe.platform.HelpRequestComposer
import br.com.lucolimac.shesafe.platform.LocationCoordinates
import br.com.lucolimac.shesafe.test.fakes.FakeProfilePreferencesRepository
import br.com.lucolimac.shesafe.test.fakes.FakeSecureContactRepository
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

/**
 * JUnit 5 parameterized unit tests validating input sanitization, edge cases, and formatting across
 * [SaveSecureContactUseCase], [UpdateHelpMessageUseCase], and [HelpRequestComposer].
 */
@DisplayName("Validações parametrizadas de casos de uso e composição de alertas")
class ValidationParameterizedTest {

    @Nested
    @DisplayName("SaveSecureContactUseCase")
    inner class SaveSecureContactTests {

        @ParameterizedTest(name = "nome inválido: \"{0}\"")
        @ValueSource(strings = ["", " ", "   ", "\t\n"])
        fun `deve rejeitar nomes vazios ou apenas com espacos`(invalidName: String) = runTest {
            val useCase = SaveSecureContactUseCase(FakeSecureContactRepository(), AppEventBusImpl())

            val result = useCase(name = invalidName, phoneNumber = "11999998888")

            assertTrue(result is Resource.Error)
            assertEquals(AppError.Validation.EmptyName, (result as Resource.Error).error)
        }

        @ParameterizedTest(name = "entrada sem dígitos: \"{0}\"")
        @ValueSource(strings = ["", "   ", "---", "()- ", "abc"])
        fun `deve retornar EmptyPhone quando telefone nao possui nenhum digito`(rawPhone: String) = runTest {
            val useCase = SaveSecureContactUseCase(FakeSecureContactRepository(), AppEventBusImpl())

            val result = useCase(name = "Maria", phoneNumber = rawPhone)

            assertTrue(result is Resource.Error)
            assertEquals(AppError.Validation.EmptyPhone, (result as Resource.Error).error)
        }

        @ParameterizedTest(name = "telefone curto ({0}) deve ser rejeitado")
        @ValueSource(strings = ["1", "11999", "1198888777", "(11) 3333-4444"])
        fun `deve rejeitar telefones com menos de 11 digitos`(shortPhone: String) = runTest {
            val useCase = SaveSecureContactUseCase(FakeSecureContactRepository(), AppEventBusImpl())

            val result = useCase(name = "Maria", phoneNumber = shortPhone)

            assertTrue(result is Resource.Error)
            assertEquals(AppError.Validation.InvalidPhoneDigits, (result as Resource.Error).error)
        }

        @ParameterizedTest(name = "entrada \"{0}\" normaliza para \"{1}\"")
        @CsvSource(
            "'(11) 99999-8888', 11999998888",
            "'21 98765 4321', 21987654321",
            "'+55 (31) 99123-4567', 5531991234567",
        )
        fun `deve remover mascara e persistir apenas digitos validos`(
            formattedPhone: String,
            expectedDigits: String,
        ) = runTest {
            val repository = FakeSecureContactRepository()
            val useCase = SaveSecureContactUseCase(repository, AppEventBusImpl())

            val saveResult = useCase(name = "  Ana Clara  ", phoneNumber = formattedPhone)

            assertTrue(saveResult is Resource.Success)
            val saved = repository.getSecureContactByPhone(expectedDigits)
            assertTrue(saved is Resource.Success)
            assertEquals(SecureContact(name = "Ana Clara", phoneNumber = expectedDigits), (saved as Resource.Success).data)
        }
    }

    @Nested
    @DisplayName("UpdateHelpMessageUseCase")
    inner class UpdateHelpMessageTests {

        @ParameterizedTest(name = "mensagem em branco: \"{0}\"")
        @ValueSource(strings = ["", " ", "    ", "\n\t"])
        fun `deve rejeitar mensagens de emergencia em branco`(blankMessage: String) = runTest {
            val repository = FakeProfilePreferencesRepository(initialMessage = "Mensagem anterior")
            val useCase = UpdateHelpMessageUseCase(repository)

            val result = useCase(blankMessage)

            assertTrue(result is Resource.Error)
            assertEquals(AppError.Validation.EmptyMessage, (result as Resource.Error).error)
            assertEquals("Mensagem anterior", repository.currentMessage)
        }

        @ParameterizedTest(name = "entrada \"{0}\" salva como \"{1}\"")
        @CsvSource(
            "'  Socorro urgente!  ', 'Socorro urgente!'",
            "'Preciso de ajuda imediata', 'Preciso de ajuda imediata'",
        )
        fun `deve aparar espacos laterais ao salvar mensagem valida`(
            rawInput: String,
            expectedSaved: String,
        ) = runTest {
            val repository = FakeProfilePreferencesRepository()
            val useCase = UpdateHelpMessageUseCase(repository)

            val result = useCase(rawInput)

            assertTrue(result is Resource.Success)
            assertEquals(expectedSaved, repository.currentMessage)
        }
    }

    @Nested
    @DisplayName("HelpRequestComposer")
    inner class HelpRequestComposerTests {

        @ParameterizedTest(name = "coords ({0}, {1}) -> sufixo {2}")
        @CsvSource(
            "-23.55052, -46.633308, '-23.55052,-46.633308'",
            "-22.0087, -47.8909, '-22.0087,-47.8909'",
            "0.0, 0.0, '0.0,0.0'",
        )
        fun `deve anexar URL do Google Maps com coordenadas exatas`(
            latitude: Double,
            longitude: Double,
            expectedQuery: String,
        ) {
            val composed = HelpRequestComposer.composeMessage(
                message = "  Emergência! ",
                location = LocationCoordinates(latitude = latitude, longitude = longitude),
            )

            assertEquals(
                "Emergência! https://www.google.com/maps/search/?api=1&query=$expectedQuery",
                composed,
            )
        }
    }
}
