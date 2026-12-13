# ✈️ TripFlow Android

Aplicación móvil nativa para la gestión inteligente de presupuestos y gastos de viaje en tiempo real, desarrollada en **Kotlin** y **Jetpack Compose** para Android Studio, conectada al backend de **Supabase**.

Este proyecto es la evolución nativa de TripFlow Web, implementado bajo una arquitectura modular y colaborativa.

---

## 🛠️ Stack Tecnológico
* **Lenguaje:** Kotlin 2.0+ (JVM 17)
* **UI Toolkit:** Jetpack Compose + Material 3 (con soporte de modo oscuro dinámico)
* **Arquitectura:** MVVM + Clean Architecture modular
* **Navegación:** Navigation Compose (Bottom Navigation Bar)
* **Persistencia Local:** Room Database (`TripFlowDatabase`, DAOs y Entities con KSP) + `SharedPreferences` (sesión y preferencias de usuario)
* **Backend & Autenticación:** Supabase Kotlin SDK (Auth, PostgREST, Storage)
* **Carga de Imágenes:** Coil Compose
* **API Externa:** OpenStreetMap Nominatim (Búsqueda de destinos)
* **Pruebas:** JUnit 4, Mockito, Coroutines Test y Compose UI Tests

---

## ⚙️ Requisitos y Ejecución
* **Android Studio** (con soporte para Gradle 8.9 y JDK 17)
* **Android SDK:** `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`
* **Ejecución:** Clonar el repositorio, cambiar a la rama `develop`, esperar a que finalice el *Gradle Sync* y ejecutar el módulo `app` en un emulador o dispositivo físico.

---

## 📂 Estructura del Proyecto

```text
TripFlow-App/
├── AGENTS.md                        # Contexto y directrices para Antigravity (AGY)
├── docs/
│   ├── UI_SPECIFICATION.md          # Especificación visual completa extraída de TripFlow Web
│   └── Informe_Pruebas.md           # Informe y evidencias de pruebas
├── app/
│   └── src/main/java/com/tripflow/android/
│       ├── data/                    # Capa de datos local y remota
│       │   ├── local/               # Room Database (TripFlowDatabase, dao/, entity/)
│       │   ├── model/               # Modelos de dominio (User, Trip, Expense)
│       │   ├── preferences/         # Gestión de preferencias (UserPreferencesManager)
│       │   ├── session/             # Gestión de sesión local (UserSessionManager)
│       │   └── supabase/            # Cliente de Supabase
│       └── ui/                      # Capa de presentación modular
│           ├── theme/               # Colores magenta, tipografía y tema Material 3
│           ├── navigation/          # Rutas y barra de navegación inferior
│           ├── auth/                # Módulo de Login y Registro
│           ├── dashboard/           # Métricas, gráfica y Speed Dial FAB
│           ├── trips/               # Listado y creación de viajes
│           ├── expenses/            # Registro de tickets, fotos y categorías
│           └── preferences/         # Ajustes de usuario, modo oscuro y cierre de sesión
```

---

## 🚀 Flujo de Trabajo en Git

1. Clonar el repositorio.
2. Crear una rama según la tarea asignada:
   * `feature/auth`
   * `feature/trips`
   * `feature/expenses`
   * `feature/dashboard`
   * `feature/preferences`
3. Realizar commits siguiendo **Conventional Commits** (`feat:`, `fix:`, `ui:`, `docs:`, `test:`).
4. Abrir un Pull Request hacia la rama `develop`.
