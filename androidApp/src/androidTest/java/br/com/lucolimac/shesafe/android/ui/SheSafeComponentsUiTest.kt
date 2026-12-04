package br.com.lucolimac.shesafe.android.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import br.com.lucolimac.shesafe.core.designsystem.component.DialogModel
import br.com.lucolimac.shesafe.core.designsystem.component.RoundedButton
import br.com.lucolimac.shesafe.core.designsystem.component.SheSafeDialog
import br.com.lucolimac.shesafe.core.designsystem.theme.SheSafeTheme
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Instrumented Compose UI tests executed via JUnit 5 (`AndroidJUnit5Builder`) and the
 * JUnit-agnostic `androidx.compose.ui.test.v2.runComposeUiTest` API.
 */
@OptIn(ExperimentalTestApi::class)
@DisplayName("Componentes visuais compartilhados do SheSafe (Compose UI + JUnit 5)")
class SheSafeComponentsUiTest {

    @Test
    @DisplayName("Deve renderizar RoundedButton e disparar callback ao clicar")
    fun rendersRoundedButtonAndInvokesCallbackOnClick() = runComposeUiTest {
        var clickCount = 0

        setContent {
            SheSafeTheme {
                RoundedButton(
                    text = "Pedir Ajuda",
                    onClick = { clickCount += 1 },
                )
            }
        }

        onNodeWithText("Pedir Ajuda")
            .assertIsDisplayed()
            .performClick()
        waitForIdle()

        assertEquals(1, clickCount)
    }

    @Test
    @DisplayName("Deve alternar checkbox e confirmar ação no SheSafeDialog")
    fun togglesCheckboxAndConfirmsActionInSheSafeDialog() = runComposeUiTest {
        var checkboxChecked = false
        var confirmed = false

        setContent {
            SheSafeTheme {
                SheSafeDialog(
                    dialogModel = DialogModel(
                        title = "Confirmar envio",
                        message = "Deseja enviar o pedido de socorro agora?",
                        confirmButtonText = "Enviar",
                        dismissButtonText = "Cancelar",
                        onConfirm = { confirmed = true },
                        onDismiss = {},
                        showCheckbox = true,
                        checkboxText = "Não perguntar novamente",
                        initialCheckboxValue = false,
                        onCheckboxCheckedChange = { checkboxChecked = it },
                    ),
                    onDismissRequest = {},
                )
            }
        }

        onNodeWithText("Confirmar envio").assertIsDisplayed()
        onNodeWithText("Não perguntar novamente")
            .assertIsDisplayed()
            .performClick()
        onNodeWithText("Enviar")
            .assertIsDisplayed()
            .performClick()
        waitForIdle()

        assertTrue(checkboxChecked)
        assertTrue(confirmed)
    }
}
