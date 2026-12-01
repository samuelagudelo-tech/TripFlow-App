# Informe de Pruebas — TripFlow Android

Este documento consolida los **6 casos nuevos** implementados para el módulo `:app` (variante `debug`): **3 pruebas unitarias (`U01`–`U03`)** en `app/src/test/` y **3 pruebas funcionales de interfaz (`F01`–`F03`)** en `app/src/androidTest/`. No existían pruebas previas en el repositorio (`app/src/test` y `app/src/androidTest` no existían antes de esta entrega).

---

## 1. Matriz de casos de prueba (6 casos)

| ID | Tipo | Qué verifica | Precondiciones y datos | Pasos o método probado | Resultado esperado | Resultado obtenido | Estado | Evidencia |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **U01** | Unitaria (JUnit 4) | Cálculo de estado (`TripStatus`) y duración en días de un viaje, incluyendo fechas invertidas y malformadas. | Clase `TripsViewModel.Companion` sin dependencias Android. Fechas válidas respecto a `LocalDate.now()` (`-1..+3` días, `+5..+8` días, `-10..-2` días), rango invertido y cadena `"fecha-invalida"`. | Método `TripsViewModel.computeStatus(startDateStr, endDateStr)` y `TripsViewModel.computeDays(startDateStr, endDateStr)` en `U01TripStatusAndDaysTest`. | Activo -> `TripStatus.ACTIVE` y `5L` días; próximo -> `UPCOMING`; finalizado -> `FINISHED`; fecha inválida -> `UPCOMING` y `1L`; rango invertido -> `1L`. | Todas las aserciones pasaron exactamente con los valores esperados en `0.01 s`. | **Aprobada** | [XML U01](evidencias-pruebas/unit-tests/xml/TEST-com.tripflow.android.ui.trips.U01TripStatusAndDaysTest.xml) · [HTML U01](evidencias-pruebas/unit-tests/html/classes/com.tripflow.android.ui.trips.U01TripStatusAndDaysTest.html) |
| **U02** | Unitaria (JUnit 4) | Parseo de fechas ISO y formateo legible de rangos de fechas (mismo mes, cambio de año y formato inválido). | Clase `TripsViewModel.Companion` en locale español (`es-ES`). Entradas: `"2026-12-01"` a `"2026-12-05"`, `"2026-12-28"` a `"2027-01-03"`, `"31/12/2026"` y `""`. | Métodos `TripsViewModel.parseDate(dateStr)` y `TripsViewModel.formatDatesRange(startStr, endStr)` en `U02TripDateFormattingTest`. | `parseDate` devuelve `LocalDate(2026, 12, 1)` para ISO y `null` para `"31/12/2026"`; rango formateado `"1 - 5 dic 2026"`, `"28 dic 2026 - 3 ene 2027"` y respaldo `"31/12/2026 - "`. | Todas las aserciones coincidieron con el formato exacto esperado en `0.027 s`. | **Aprobada** | [XML U02](evidencias-pruebas/unit-tests/xml/TEST-com.tripflow.android.ui.trips.U02TripDateFormattingTest.xml) · [HTML U02](evidencias-pruebas/unit-tests/html/classes/com.tripflow.android.ui.trips.U02TripDateFormattingTest.html) |
| **U03** | Unitaria (JUnit 4 + Mockito) | Lectura con respaldo ante valor nulo y actualización/persistencia real de preferencias en `UserPreferencesManager`. | Singleton `UserPreferencesManager.INSTANCE` reiniciado antes y después; `Context`, `SharedPreferences` y `SharedPreferences.Editor` simulados con Mockito (`getString("preferred_currency", "USD")` retorna `null`). | `UserPreferencesManager.getInstance(mockContext)`, lectura de `preferredCurrency`, y llamadas a `setDarkMode(true)`, `setPreferredCurrency("COP")` y `setOverdraftAlerts(false)` en `U03UserPreferencesManagerTest`. | Respaldo inicial `"USD"` ante `null`; `StateFlow` actualizado (`true`, `"COP"`, `false`) y `verify(mockEditor)` confirmando escritura de claves y `apply()` 3 veces. | Todas las aserciones y verificaciones de Mockito pasaron en `1.139 s`. | **Aprobada** | [XML U03](evidencias-pruebas/unit-tests/xml/TEST-com.tripflow.android.data.preferences.U03UserPreferencesManagerTest.xml) · [HTML U03](evidencias-pruebas/unit-tests/html/classes/com.tripflow.android.data.preferences.U03UserPreferencesManagerTest.html) |
| **F01** | Funcional (Compose UI Test) | Flujo E2E de creación de viaje desde bienvenida y verificación en la lista `Mis Viajes`. | BD Room limpia y usuario de prueba `viajero.prueba@tripflow.com` / `TripFlow123` sembrado (`TestSeedHelper.resetAndSeedUser()`). Datos: destino `"Cartagena, Colombia"`, días `10`–`15`, presupuesto `"1200"`. | `F01CreateTripFunctionalTest.f01_createTrip_appearsInTripsList`: inicio de sesión -> `"Crear mi primer viaje"` -> formulario `NewTripScreen` -> pestaña `"Mis Viajes"`. | El viaje `"Cartagena, Colombia"` aparece en `TripsScreen` con presupuesto `"$0.00 / $1,200.00 USD"`. | Ejecutada en dispositivo `2201117TL` (Android 13); completó el flujo real y comprobó el viaje y presupuesto en `10.129 s`. | **Aprobada** | [XML F01](evidencias-pruebas/android-tests/xml/TEST-2201117TL%20-%2013-_app-.xml) · [HTML F01](evidencias-pruebas/android-tests/html/com.tripflow.android.ui.trips.F01CreateTripFunctionalTest.html) · [Log](evidencias-pruebas/android-tests/connectedDebugAndroidTest_aprobadas.log) |
| **F02** | Funcional (Compose UI Test) | Flujo E2E de registro de gasto asociado a un viaje y comprobación en su hoja de detalle (`ExpenseDetailsSheet`). | BD Room limpia con usuario `viajero.prueba@tripflow.com` y viaje previo `"Madrid, España"` (`800.0 USD`). Datos gasto: `"Cena tapas"`, `"45.5"`, fecha hoy, categoría por defecto `"Alojamiento"`. | `F02AddExpenseFunctionalTest.f02_addExpenseToTrip_reflectedInExpenseDetailsSheet`: login -> `"Mis Gastos"` -> FAB `"Nuevo gasto"` -> formulario `NewExpenseScreen` -> clic en `"Cena tapas"`. | Se abre `ExpenseDetailsSheet` mostrando `"Cena tapas"`, `"Madrid, España"`, `"Alojamiento"` y `"-45.5"`. | Ejecutada en dispositivo `2201117TL` (Android 13); el gasto se guardó, apareció en la lista y mostró todos los datos en su detalle en `14.797 s`. | **Aprobada** | [XML F02](evidencias-pruebas/android-tests/xml/TEST-2201117TL%20-%2013-_app-.xml) · [HTML F02](evidencias-pruebas/android-tests/html/com.tripflow.android.ui.expenses.F02AddExpenseFunctionalTest.html) · [Log](evidencias-pruebas/android-tests/connectedDebugAndroidTest_aprobadas.log) |
| **F03** | Funcional (Compose UI Test) | Validaciones reales del formulario `NewTripScreen` (destino vacío y ausencia de rango de fechas). | BD Room limpia y usuario de prueba `viajero.prueba@tripflow.com` / `TripFlow123` sembrado (`TestSeedHelper.resetAndSeedUser()`). Dato parcial: `"Lima, Perú"` sin fechas. | `F03NewTripValidationFunctionalTest.f03_newTripValidation_emptyFieldsAndMissingDates_displaysErrors`: login -> `"Crear mi primer viaje"` -> pulsar `"Crear Viaje"` vacío -> escribir destino y pulsar `"Crear Viaje"`. | Primero muestra `"Por favor ingresa un destino turístico"`; luego muestra `"Por favor selecciona el rango de fechas de tu viaje"`. | Ejecutada en dispositivo `2201117TL` (Android 13); mostró ambos mensajes de validación en `4.683 s`. | **Aprobada** | [XML F03](evidencias-pruebas/android-tests/xml/TEST-2201117TL%20-%2013-_app-.xml) · [HTML F03](evidencias-pruebas/android-tests/html/com.tripflow.android.ui.trips.F03NewTripValidationFunctionalTest.html) · [Log](evidencias-pruebas/android-tests/connectedDebugAndroidTest_aprobadas.log) |

---

## 2. Detalle de las pruebas unitarias (Arrange / Act / Assert)

* **U01 (`U01TripStatusAndDaysTest`)** — [U01TripStatusAndDaysTest.kt](../../app/src/test/java/com/tripflow/android/ui/trips/U01TripStatusAndDaysTest.kt)
  * **Preparar (Arrange):** Define rangos de fechas ISO relativos a `LocalDate.now()` para viajes activo (`-1..+3`), próximo (`+5..+8`) y finalizado (`-10..-2`), además de una cadena inválida (`"fecha-invalida"`).
  * **Actuar (Act):** Invoca `TripsViewModel.computeStatus(...)` y `TripsViewModel.computeDays(...)` sobre los casos válidos, fechas invertidas y fecha malformada.
  * **Comprobar (Assert):** Comprueba que el viaje en curso retorne `TripStatus.ACTIVE` y `5L` días, el futuro `UPCOMING`, el pasado `FINISHED`, y los casos límite/error devuelvan `UPCOMING` y `1L`.

* **U02 (`U02TripDateFormattingTest`)** — [U02TripDateFormattingTest.kt](../../app/src/test/java/com/tripflow/android/ui/trips/U02TripDateFormattingTest.kt)
  * **Preparar (Arrange):** Prepara pares de fechas válidos en el mismo mes (`"2026-12-01"` a `"2026-12-05"`), con cambio de año (`"2026-12-28"` a `"2027-01-03"`) y entradas no ISO (`"31/12/2026"`, `""`).
  * **Actuar (Act):** Ejecuta `TripsViewModel.parseDate(...)` y `TripsViewModel.formatDatesRange(...)`.
  * **Comprobar (Assert):** Valida `LocalDate.of(2026, 12, 1)` para ISO válido, `null` para formato erróneo, `"1 - 5 dic 2026"`, `"28 dic 2026 - 3 ene 2027"` y la cadena de respaldo `"31/12/2026 - "`.

* **U03 (`U03UserPreferencesManagerTest`)** — [U03UserPreferencesManagerTest.kt](../../app/src/test/java/com/tripflow/android/data/preferences/U03UserPreferencesManagerTest.kt)
  * **Dependencias simuladas con Mockito:** `android.content.Context`, `android.content.SharedPreferences` y `android.content.SharedPreferences.Editor`.
  * **Preparar (Arrange):** Reinicia `UserPreferencesManager.INSTANCE` por reflexión para garantizar independencia entre ejecuciones, configura los mocks para devolver `null` en `getString("preferred_currency", "USD")` y habilita el encadenamiento del `Editor`.
  * **Actuar (Act):** Obtiene la instancia real de `UserPreferencesManager`, lee el valor inicial de respaldo y ejecuta `setDarkMode(true)`, `setPreferredCurrency("COP")` y `setOverdraftAlerts(false)`.
  * **Comprobar (Assert):** Verifica que ante `null` inicial el respaldo sea `"USD"`, que los `StateFlow` cambien a `true`, `"COP"` y `false`, y que `SharedPreferences.Editor` reciba las tres escrituras y tres llamadas a `apply()`.

---

## 3. Pasos manuales reproducibles desde Android Studio (Pruebas funcionales)

### F01 — Crear un viaje y verificarlo en el listado (`F01CreateTripFunctionalTest`)
Código: [F01CreateTripFunctionalTest.kt](../../app/src/androidTest/java/com/tripflow/android/ui/trips/F01CreateTripFunctionalTest.kt) (usa [TestSeedHelper.kt](../../app/src/androidTest/java/com/tripflow/android/TestSeedHelper.kt))
1. Abrir el proyecto en Android Studio con datos limpios de la app y una cuenta creada sin viajes previos (o ejecutar el test instrumentado).
2. En la pantalla de inicio de sesión, ingresar correo y contraseña de prueba y pulsar **Iniciar sesión**.
3. En la bienvenida sin viajes, pulsar **Crear mi primer viaje**.
4. Escribir `Cartagena, Colombia` en el campo de destino turístico.
5. Pulsar **Seleccionar rango de fechas**, elegir los días `10` y `15` del mes actual y pulsar **Confirmar**.
6. Ingresar `1200` en **Presupuesto límite** y pulsar **Crear Viaje**.
7. Abrir la pestaña **Mis Viajes** en la barra inferior y confirmar que aparece la tarjeta `Cartagena, Colombia` con `$0.00 / $1,200.00 USD`.

### F02 — Agregar un gasto a un viaje y comprobar su detalle (`F02AddExpenseFunctionalTest`)
Código: [F02AddExpenseFunctionalTest.kt](../../app/src/androidTest/java/com/tripflow/android/ui/expenses/F02AddExpenseFunctionalTest.kt)
1. Partir de una cuenta autenticada que tenga registrado al menos el viaje `Madrid, España` (presupuesto `800.0 USD`) sin gastos.
2. Ir a la pestaña **Mis Gastos** en la barra de navegación inferior.
3. Pulsar el botón flotante **+** (*Nuevo gasto*).
4. Desplegar el selector **Viaje** y elegir `Madrid, España`.
5. Pulsar **Fecha del Gasto** y presionar **Aceptar** en el calendario vertical para confirmar la fecha de hoy.
6. Escribir `Cena tapas` en **Descripción** y `45.5` en **Monto**.
7. Pulsar **Registrar Gasto** para volver al listado y tocar la fila **Cena tapas**.
8. Comprobar en la hoja inferior de detalle que aparecen `Cena tapas`, `Madrid, España`, `Alojamiento` y `-45.5`.

### F03 — Validación del formulario de Nuevo Viaje (`F03NewTripValidationFunctionalTest`)
Código: [F03NewTripValidationFunctionalTest.kt](../../app/src/androidTest/java/com/tripflow/android/ui/trips/F03NewTripValidationFunctionalTest.kt)
1. Iniciar sesión con una cuenta limpia sin viajes y pulsar **Crear mi primer viaje**.
2. Sin llenar ningún campo, desplazarse al final y pulsar **Crear Viaje**.
3. Verificar que se muestra el mensaje de error `Por favor ingresa un destino turístico`.
4. Escribir `Lima, Perú` en el campo de destino (sin seleccionar fechas) y pulsar nuevamente **Crear Viaje**.
5. Verificar que se muestra el mensaje de error `Por favor selecciona el rango de fechas de tu viaje`.

---

## 4. Comandos ejecutados, entorno de prueba y resumen final

### Nota sobre el Gradle Wrapper
* El repositorio incluye [gradle-wrapper.properties](../../gradle/wrapper/gradle-wrapper.properties) configurado para **Gradle 8.9**, sin archivos `gradlew` / `gradlew.bat` en la raíz, por lo que se invocó directamente la distribución Gradle 8.9 del wrapper local (`%USERPROFILE%\.gradle\wrapper\dists\gradle-8.9-bin\...\gradle-8.9\bin\gradle.bat`).

### Comandos ejecutados
1. **Pruebas funcionales en dispositivo físico por depuración Wi-Fi ADB (`2201117TL`, Android 13):**
   ```powershell
   $env:JAVA_HOME = "D:\u\jbr"
   C:\Users\juane\.gradle\wrapper\dists\gradle-8.9-bin\90cnw93cvbtalezasaz0blq0a\gradle-8.9\bin\gradle.bat :app:connectedDebugAndroidTest --info
   ```
   *(Resultado: `BUILD SUCCESSFUL in 1m 3s`; 3 pruebas instrumentadas ejecutadas y aprobadas en `31.628 s`).*
2. **Reejecución final de pruebas unitarias tras la última edición (`U01`–`U03`):**
   ```powershell
   $env:JAVA_HOME = "D:\u\jbr"
   C:\Users\juane\.gradle\wrapper\dists\gradle-8.9-bin\90cnw93cvbtalezasaz0blq0a\gradle-8.9\bin\gradle.bat :app:testDebugUnitTest --rerun-tasks
   ```
   *(Resultado: `BUILD SUCCESSFUL in 21s`; 3 pruebas unitarias ejecutadas y aprobadas).*

### Entorno de prueba
* **Sistema operativo:** Windows
* **Java / JDK:** OpenJDK `21.0.10` (`D:\u\jbr`, JetBrains Runtime)
* **Gradle / AGP:** Gradle `8.9` · Android Gradle Plugin `8.7.2` · Kotlin `2.0.21`
* **SDK Android:** `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`
* **Librerías de prueba añadidas:** JUnit `4.13.2`, Mockito `5.14.2`, `kotlinx-coroutines-test` `1.9.0`, `androidx.test.ext:junit:1.2.1`, `androidx.test:runner:1.6.2`, `androidx.compose.ui:ui-test-junit4` y `ui-test-manifest` (`composeBom: 2024.10.01`)
* **Dispositivo físico usado para F01–F03:** `2201117TL` (`spes_global`, Android `13` / API `33`) conectado por depuración inalámbrica ADB (`adb-6f154460-GLVB4i._adb-tls-connect._tcp`).

### Totales de ejecución
* **Aprobados:** `6` (`U01`, `U02`, `U03`, `F01`, `F02`, `F03`)
* **Fallidos:** `0`
* **No ejecutados:** `0`
* **Total de casos:** `6`
