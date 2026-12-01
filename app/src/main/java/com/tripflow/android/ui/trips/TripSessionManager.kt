package com.tripflow.android.ui.trips

import android.content.Context
import com.tripflow.android.data.session.UserSessionManager

/**
 * Gestor de sesión ligero para el Módulo de Viajes.
 * Delega en UserSessionManager para obtener únicamente el usuario autenticado real,
 * evitando compartir datos o asignar usuarios por defecto.
 */
object TripSessionManager {

    /**
     * Obtiene el ID del usuario actualmente autenticado, o null si no hay sesión activa.
     */
    suspend fun getActiveUserId(context: Context): Long? {
        return UserSessionManager.getInstance(context).getCurrentUser()?.id
    }
}
