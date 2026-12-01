package com.tripflow.android.data.preferences

import android.content.Context
import android.content.SharedPreferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyBoolean
import org.mockito.ArgumentMatchers.anyString
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

/**
 * U03 — Prueba unitaria de UserPreferencesManager aislando Context y SharedPreferences con Mockito.
 * Verifica caso límite de moneda nula en SharedPreferences y actualización real de preferencias.
 */
class U03UserPreferencesManagerTest {

    private fun resetSingleton() {
        val field = UserPreferencesManager::class.java.getDeclaredField("INSTANCE")
        field.isAccessible = true
        field.set(null, null)
    }

    @Before
    fun setUp() {
        resetSingleton()
    }

    @After
    fun tearDown() {
        resetSingleton()
    }

    @Test
    fun u03_userPreferencesManager_updatesStateAndPersistsWithNullFallback() {
        // Arrange (Preparar)
        val mockContext = mock(Context::class.java)
        val mockPrefs = mock(SharedPreferences::class.java)
        val mockEditor = mock(SharedPreferences.Editor::class.java)

        `when`(mockContext.applicationContext).thenReturn(mockContext)
        `when`(mockContext.getSharedPreferences("tripflow_user_preferences", Context.MODE_PRIVATE))
            .thenReturn(mockPrefs)
        `when`(mockPrefs.getBoolean("dark_mode_enabled", false)).thenReturn(false)
        `when`(mockPrefs.getString("preferred_currency", "USD")).thenReturn(null)
        `when`(mockPrefs.getBoolean("overdraft_alerts_enabled", true)).thenReturn(true)
        `when`(mockPrefs.edit()).thenReturn(mockEditor)
        `when`(mockEditor.putBoolean(anyString(), anyBoolean())).thenReturn(mockEditor)
        `when`(mockEditor.putString(anyString(), anyString())).thenReturn(mockEditor)

        val manager = UserPreferencesManager.getInstance(mockContext)
        val initialCurrencyFallback = manager.preferredCurrency.value

        // Act (Actuar)
        manager.setDarkMode(true)
        manager.setPreferredCurrency("COP")
        manager.setOverdraftAlerts(false)

        // Assert (Comprobar)
        assertEquals("USD", initialCurrencyFallback)
        assertTrue(manager.isDarkMode.value)
        assertEquals("COP", manager.preferredCurrency.value)
        assertFalse(manager.overdraftAlerts.value)

        verify(mockEditor).putBoolean(eq("dark_mode_enabled"), eq(true))
        verify(mockEditor).putString(eq("preferred_currency"), eq("COP"))
        verify(mockEditor).putBoolean(eq("overdraft_alerts_enabled"), eq(false))
        verify(mockEditor, times(3)).apply()
    }
}
