package com.tripflow.android.ui.trips

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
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
 * F01 — Prueba funcional E2E en Compose UI:
 * Crear un viaje desde el flujo real del usuario y verificar que aparezca en el listado Mis Viajes.
 */
@RunWith(AndroidJUnit4::class)
class F01CreateTripFunctionalTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        TestSeedHelper.resetAndSeedUser()
    }

    @Test
    fun f01_createTrip_appearsInTripsList() {
        TestSeedHelper.loginThroughUi(composeRule)

        // Estado inicial sin viajes: entrar a crear el primer viaje
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Crear mi primer viaje")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Crear mi primer viaje").performClick()

        // Llenar destino
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Nuevo Viaje")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasSetTextAction() and hasText("Ej: París, Madrid, Cancún, Bogotá..."))
            .performTextInput("Cartagena, Colombia")

        // Seleccionar rango de fechas en DateRangePicker (días 10 y 15 del mes actual visible;
        // Material 3 Day usa clearAndSetSemantics en el Text y expone la fecha en ContentDescription)
        composeRule.onNodeWithText("Seleccionar rango de fechas").performClick()
        val day10Matcher = calendarDayMatcher(10)
        val day15Matcher = calendarDayMatcher(15)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(day10Matcher).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(day10Matcher).onFirst().performClick()
        composeRule.onAllNodes(day15Matcher).onFirst().performClick()
        composeRule.onNodeWithText("Confirmar").performClick()

        // Ingresar presupuesto límite y crear viaje
        composeRule.onNode(hasSetTextAction() and hasText("0.00"))
            .performTextInput("1200")
        composeRule.onNodeWithText("Crear Viaje").performScrollTo().performClick()

        // Navegar a la pestaña Mis Viajes y comprobar que el viaje aparezca en el listado
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Mis Viajes")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Mis Viajes").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Cartagena, Colombia")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Cartagena, Colombia").assertIsDisplayed()
        composeRule.onNodeWithText("$0.00 / $1,200.00 USD").assertIsDisplayed()
    }

    private fun calendarDayMatcher(day: Int): SemanticsMatcher {
        val dayRegex = Regex("(^|\\D)$day(\\D|$)")
        return SemanticsMatcher("Clickable calendar day $day") { node ->
            val hasClick = node.config.contains(SemanticsActions.OnClick)
            val textDesc = node.config.getOrNull(SemanticsProperties.Text)
                ?.joinToString(" ") { it.text }
                .orEmpty()
            hasClick && textDesc.isNotEmpty() && dayRegex.containsMatchIn(textDesc)
        }
    }
}
