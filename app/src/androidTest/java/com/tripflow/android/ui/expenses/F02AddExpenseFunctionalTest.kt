package com.tripflow.android.ui.expenses

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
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
 * F02 — Prueba funcional E2E en Compose UI:
 * Agregar un gasto a un viaje existente y verificar que se refleje en su hoja de detalle.
 */
@RunWith(AndroidJUnit4::class)
class F02AddExpenseFunctionalTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        TestSeedHelper.resetAndSeedUser(seedTripDestination = "Madrid, España")
    }

    @Test
    fun f02_addExpenseToTrip_reflectedInExpenseDetailsSheet() {
        TestSeedHelper.loginThroughUi(composeRule)

        // Ir a la pestaña Mis Gastos y abrir formulario de nuevo gasto
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Mis Gastos")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Mis Gastos").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Aún no tienes gastos registrados.")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Nuevo gasto").performClick()

        // Seleccionar viaje existente
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Registrar Nuevo Gasto")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Selecciona un viaje").performClick()
        composeRule.onNode(hasText("Madrid, España", substring = true)).performClick()

        // Seleccionar fecha de hoy en el calendario vertical
        composeRule.onNodeWithText("Fecha del Gasto").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Aceptar")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Aceptar").performClick()

        // Completar descripción y monto, y guardar
        composeRule.onNode(hasSetTextAction() and hasText("Descripción"))
            .performTextInput("Cena tapas")
        composeRule.onNode(hasSetTextAction() and hasText("Monto"))
            .performTextInput("45.5")
        composeRule.onNodeWithText("Registrar Gasto").performScrollTo().performClick()

        // Verificar que aparece en Mis Gastos y abrir la hoja de detalle
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Cena tapas")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Cena tapas").performClick()

        // Comprobar los datos reflejados en ExpenseDetailsSheet (último nodo sobre el BottomSheet)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Categoría")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Cena tapas").onLast().assertIsDisplayed()
        composeRule.onAllNodesWithText("Madrid, España").onLast().assertIsDisplayed()
        composeRule.onNodeWithText("Alojamiento").assertIsDisplayed()
        composeRule.onAllNodesWithText("-45.5").onLast().assertIsDisplayed()
    }
}
