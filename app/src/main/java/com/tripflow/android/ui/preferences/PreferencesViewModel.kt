package com.tripflow.android.ui.preferences

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tripflow.android.data.local.TripFlowDatabase
import com.tripflow.android.data.local.entity.UserEntity
import com.tripflow.android.data.preferences.UserPreferencesManager
import com.tripflow.android.data.session.UserSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.security.MessageDigest

/**
 * ViewModel de Preferencias de Usuario.
 * Gestiona ajustes de apariencia y edición de datos personales del usuario activo.
 */
class PreferencesViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesManager = UserPreferencesManager.getInstance(application)
    private val userDao = TripFlowDatabase.getDatabase(application).userDao()
    private val sessionManager = UserSessionManager.getInstance(application)

    /** Estado del modo oscuro (persiste entre sesiones vía DataStore/SharedPreferences) */
    val isDarkMode: StateFlow<Boolean> = preferencesManager.isDarkMode

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    init {
        viewModelScope.launch {
            sessionManager.activeUserId.collect { uid ->
                _currentUser.value = if (uid > 0L) userDao.getUserById(uid) else null
            }
        }
    }

    /** Activa o desactiva el modo oscuro */
    fun toggleDarkMode(enabled: Boolean) {
        preferencesManager.setDarkMode(enabled)
    }

    /** Actualiza el nombre completo y el correo electrónico del usuario actual */
    fun updateProfile(
        fullName: String,
        email: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val uid = sessionManager.activeUserId.value
        val trimmedName = fullName.trim()
        val trimmedEmail = email.trim()

        if (uid <= 0L) {
            onResult(false, "No hay una sesión activa")
            return
        }
        if (trimmedName.isBlank()) {
            onResult(false, "El nombre no puede estar vacío")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            onResult(false, "Ingresa un correo electrónico válido")
            return
        }

        viewModelScope.launch {
            val existing = userDao.getUserByEmail(trimmedEmail)
            if (existing != null && existing.id != uid) {
                onResult(false, "Este correo ya está registrado por otro usuario")
                return@launch
            }
            userDao.updateProfile(uid, trimmedName, trimmedEmail)
            _currentUser.value = userDao.getUserById(uid)
            onResult(true, "Datos personales actualizados")
        }
    }

    /** Cambia la contraseña validando la actual y la confirmación doble */
    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val uid = sessionManager.activeUserId.value
        if (uid <= 0L) {
            onResult(false, "No hay una sesión activa")
            return
        }
        if (currentPassword.isBlank()) {
            onResult(false, "Ingresa tu contraseña actual")
            return
        }
        if (!isValidPassword(newPassword)) {
            onResult(false, "La nueva contraseña debe tener al menos 8 caracteres, una letra y un número")
            return
        }
        if (newPassword != confirmPassword) {
            onResult(false, "Las contraseñas nuevas no coinciden")
            return
        }

        viewModelScope.launch {
            val user = userDao.getUserById(uid)
            if (user == null) {
                onResult(false, "Usuario no encontrado")
                return@launch
            }
            val currentHash = hashPassword(currentPassword)
            if (user.passwordHash != currentHash && user.passwordHash != currentPassword) {
                onResult(false, "La contraseña actual es incorrecta")
                return@launch
            }
            userDao.updatePassword(uid, hashPassword(newPassword))
            _currentUser.value = userDao.getUserById(uid)
            onResult(true, "Contraseña actualizada correctamente")
        }
    }

    private fun isValidPassword(password: String): Boolean {
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        return password.length >= 8 && hasLetter && hasDigit
    }

    private fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
