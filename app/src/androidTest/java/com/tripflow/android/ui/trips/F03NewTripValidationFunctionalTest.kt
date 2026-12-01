package com.tripflow.android.ui.trips

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tripflow.android.MainActivity
import com.tripflow.android.TestSeedHelper
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * F03 — Prueba funcional E2E en Compose UI:
 * Verificar validaciones reales del formulario de Nuevo Viaje (destino vacío y fechas faltantes).
 */
@RunWith(AndroidJUnit4::class)
class F03NewTripValidationFunctionalTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        TestSeedHelper.resetAndSeedUser()
    }

    @Test
    fun f03_newTripValidation_emptyFieldsAndMissingDates_displaysErrors() {
        TestSeedHelper.loginThroughUi(composeRule)

        // Navegar al formulario de Nuevo Viaje
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Crear mi primer viaje")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Crear mi primer viaje").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Crear Viaje")).fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Intentar crear viaje con destino vacío -> debe mostrar mensaje de error
        composeRule.onNodeWithText("Crear Viaje").performScrollTo().performClick()
        composeRule.onNodeWithText("Por favor ingresa un destino turístico").assertIsDisplayed()

        // 2. Ingresar destino válido pero omitir fechas -> debe exigir el rango de fechas
        composeRule.onNode(hasSetTextAction() and hasText("Ej: París, Madrid, Cancún, Bogotá..."))
            .performTextInput("Lima, Perú")
        composeRule.onNodeWithText("Crear Viaje").performScrollTo().performClick()
        composeRule.onNodeWithText("Por favor selecciona el rango de fechas de tu viaje").assertIsDisplayed()
    }
}
