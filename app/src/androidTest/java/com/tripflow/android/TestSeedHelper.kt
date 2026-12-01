package com.tripflow.android

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.tripflow.android.data.local.TripFlowDatabase
import com.tripflow.android.data.local.entity.TripEntity
import com.tripflow.android.data.local.entity.UserEntity
import com.tripflow.android.data.preferences.UserPreferencesManager
import com.tripflow.android.data.session.UserSessionManager
import kotlinx.coroutines.runBlocking
import java.security.MessageDigest
import java.time.LocalDate

/**
 * Utilidad compartida para preparar un estado inicial conocido en pruebas funcionales Compose UI.
 */
object TestSeedHelper {

    const val TEST_USER_NAME = "Viajero Prueba"
    const val TEST_USER_EMAIL = "viajero.prueba@tripflow.com"
    const val TEST_USER_PASS = "TripFlow123"

    fun resetAndSeedUser(seedTripDestination: String? = null): Long {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = TripFlowDatabase.getDatabase(context)

        db.clearAllTables()
        context.getSharedPreferences("tripflow_session_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences("tripflow_user_preferences", Context.MODE_PRIVATE)
            .edit().clear().commit()

        return runBlocking {
            UserSessionManager.getInstance(context).logout()
            UserPreferencesManager.getInstance(context).setDarkMode(false)

            val userId = db.userDao().insertUser(
                UserEntity(
                    fullName = TEST_USER_NAME,
                    email = TEST_USER_EMAIL,
                    passwordHash = sha256(TEST_USER_PASS)
                )
            )

            if (seedTripDestination != null) {
                val today = LocalDate.now()
                db.tripDao().insertTrip(
                    TripEntity(
                        userId = userId,
                        destination = seedTripDestination,
                        startDate = today.toString(),
                        endDate = today.plusDays(4).toString(),
                        budgetLimit = 800.0,
                        currency = "USD"
                    )
                )
            }
            userId
        }
    }

    @OptIn(ExperimentalTestApi::class)
    fun loginThroughUi(composeRule: AndroidComposeTestRule<*, MainActivity>) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Iniciar sesión")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasSetTextAction() and hasText("nombre@correo.com"))
            .performTextInput(TEST_USER_EMAIL)
        composeRule.onNode(hasSetTextAction() and hasText("Ingresa tu contraseña"))
            .performTextInput(TEST_USER_PASS)
        composeRule.onNodeWithText("Iniciar sesión").performClick()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
