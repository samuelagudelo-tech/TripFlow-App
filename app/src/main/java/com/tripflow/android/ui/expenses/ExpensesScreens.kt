package com.tripflow.android.ui.expenses

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.tripflow.android.data.local.entity.TripEntity
import com.tripflow.android.data.model.Expense
import com.tripflow.android.ui.theme.BrandPrimary
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.tripflow.android.ui.theme.CatEntertainmentBg
import com.tripflow.android.ui.theme.CatEntertainmentText
import com.tripflow.android.ui.theme.CatFlightsBg
import com.tripflow.android.ui.theme.CatFlightsText
import com.tripflow.android.ui.theme.CatFoodBg
import com.tripflow.android.ui.theme.CatFoodText
import com.tripflow.android.ui.theme.CatLodgingBg
import com.tripflow.android.ui.theme.CatLodgingText
import com.tripflow.android.ui.theme.CatOtherBg
import com.tripflow.android.ui.theme.CatOtherText
import com.tripflow.android.ui.theme.CatTransportBg
import com.tripflow.android.ui.theme.CatTransportText
import com.tripflow.android.ui.theme.DestructiveLight
import com.tripflow.android.ui.theme.DestructiveRed

private enum class ExpenseCategory(val label: String, val background: Color, val foreground: Color) {
    FOOD("Alimentación", CatFoodBg, CatFoodText),
    TRANSPORT("Transporte", CatTransportBg, CatTransportText),
    LODGING("Alojamiento", CatLodgingBg, CatLodgingText),
    ENTERTAINMENT("Entretenimiento", CatEntertainmentBg, CatEntertainmentText),
    FLIGHT("Vuelos", CatFlightsBg, CatFlightsText),
    OTHER("Otros", CatOtherBg, CatOtherText)
}

@Composable
fun ExpensesScreen(
    onNavigateToNewExpense: () -> Unit,
    expenses: List<Expense> = emptyList(),
    trips: List<TripEntity> = emptyList()
) {
    var selectedExpense by remember { mutableStateOf<Expense?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToNewExpense,
                containerColor = BrandPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo gasto")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Mis Gastos", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Historial y detalles de compras realizadas",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (expenses.isEmpty()) {
                Text("Aún no tienes gastos registrados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(expenses, key = { it.id }) { expense ->
                        ExpenseRow(expense, trips) { selectedExpense = expense }
                    }
                }
            }
        }
    }

    selectedExpense?.let { expense ->
        ExpenseDetailsSheet(expense, trips) { selectedExpense = null }
    }
}

@Composable
private fun ExpenseRow(expense: Expense, trips: List<TripEntity>, onClick: () -> Unit) {
    val category = categoryFor(expense.category)
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            CategoryIcon(category)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(expense.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    tripName(expense, trips),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(formatExpenseDate(expense.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("-${expense.amount}", color = BrandPrimary, style = MaterialTheme.typography.titleSmall)
                if (expense.receiptUrl != null) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, "Tiene recibo", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun CategoryIcon(category: ExpenseCategory) {
    val icon = when (category) {
        ExpenseCategory.FOOD -> Icons.Default.Restaurant
        ExpenseCategory.TRANSPORT -> Icons.Default.DirectionsBus
        ExpenseCategory.LODGING -> Icons.Default.Bed
        ExpenseCategory.ENTERTAINMENT -> Icons.Default.ConfirmationNumber
        ExpenseCategory.FLIGHT -> Icons.Default.Flight
        ExpenseCategory.OTHER -> Icons.Default.MoreHoriz
    }
    Box(Modifier.size(46.dp).clip(CircleShape).background(category.background), contentAlignment = Alignment.Center) {
        Icon(icon, category.label, tint = category.foreground)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseDetailsSheet(expense: Expense, trips: List<TripEntity>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            Text(expense.title, style = MaterialTheme.typography.titleLarge)
            Text(tripName(expense, trips), color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(Modifier.padding(vertical = 18.dp))
            DetailLine("Fecha", formatExpenseDate(expense.createdAt))
            DetailLine("Categoría", categoryFor(expense.category).label)
            DetailLine("Monto", "-${expense.amount}")
            if (expense.receiptUrl != null) {
                Text("Recibo adjunto", modifier = Modifier.padding(top = 18.dp), style = MaterialTheme.typography.titleSmall)
                Box(
                    Modifier.fillMaxWidth().height(100.dp).padding(top = 8.dp)
                        .clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, Modifier.weight(1f)) { Text("Editar") }
                Button(onClick = onDismiss, Modifier.weight(1f)) {
                    Icon(Icons.Default.Delete, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar")
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewExpenseScreen(
    onNavigateBack: () -> Unit,
    trips: List<TripEntity> = emptyList(),
    expenses: List<Expense> = emptyList(),
    budgetRemaining: Double? = null,
    onSaveExpense: (Expense) -> Unit = {}
) {
    var selectedTrip by remember { mutableStateOf<TripEntity?>(null) }
    var tripExpanded by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf(ExpenseCategory.LODGING) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showOverdraft by remember { mutableStateOf(false) }
    var receiptBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var receiptUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) {
        receiptBitmap = it
        receiptUri = null
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) cameraLauncher.launch(null) else cameraPermissionDenied = true
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        receiptUri = it
        receiptBitmap = null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("tripflow", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = BrandPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(scrollState).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Registrar Nuevo Gasto", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 10.dp, bottom = 14.dp))
            Button(
                onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        cameraLauncher.launch(null)
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.CameraAlt, null)
                Spacer(Modifier.width(8.dp))
                Text("Escanear Recibo", style = MaterialTheme.typography.titleMedium)
            }
            if (receiptBitmap != null || receiptUri != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (receiptUri != null) {
                        AsyncImage(model = receiptUri, contentDescription = "Recibo seleccionado", modifier = Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)))
                    } else {
                        Text("Recibo capturado", color = BrandPrimary)
                    }
                    TextButton(onClick = { galleryLauncher.launch("image/*") }) {
                        Icon(Icons.Default.PhotoLibrary, null)
                        Text("Cambiar")
                    }
                }
            } else {
                TextButton(onClick = { galleryLauncher.launch("image/*") }, Modifier.align(Alignment.End)) {
                    Icon(Icons.Default.PhotoLibrary, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Elegir de galería")
                }
            }

            FieldLabel("Viaje")
            ExpenseDropdown(
                value = selectedTrip?.destination ?: "Selecciona un viaje",
                expanded = tripExpanded,
                onExpandedChange = { tripExpanded = !tripExpanded },
                options = trips.map(::tripLabel),
                modifier = Modifier.fillMaxWidth()
            ) { selectedLabel ->
                selectedTrip = trips.firstOrNull { tripLabel(it) == selectedLabel }
                tripExpanded = false
            }

            val formattedDate = selectedDate?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            FieldLabel("Fecha")
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Text(
                    text = formattedDate ?: "Fecha del Gasto",
                    modifier = Modifier.weight(1f),
                    color = if (formattedDate == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Icon(Icons.Default.CalendarMonth, "Seleccionar fecha")
            }

            FieldLabel("Categoría")
            ExpenseDropdown(
                value = category.label,
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded },
                options = ExpenseCategory.entries.map { it.label },
                modifier = Modifier.fillMaxWidth()
            ) { selectedLabel ->
                category = categoryFor(selectedLabel)
                categoryExpanded = false
            }

            FieldLabel("Descripción")
            OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), placeholder = { Text("Descripción") }, singleLine = true, shape = RoundedCornerShape(8.dp))

            FieldLabel("Monto")
            OutlinedTextField(
                amount,
                { amount = it },
                Modifier.fillMaxWidth(),
                placeholder = { Text("Monto") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(Modifier.height(14.dp))
            val dateIso = selectedDate?.toString() ?: LocalDate.now().toString()
            val parsedAmount = amount.trim().toDoubleOrNull()
            Button(
                onClick = {
                    selectedTrip?.let { trip ->
                        val expenseAmount = parsedAmount ?: return@let
                        val overdraft = isExpenseOverBudget(
                            expenseAmount = expenseAmount,
                            trip = trip,
                            expenses = expenses,
                            budgetRemainingOverride = budgetRemaining
                        )
                        if (overdraft) {
                            showOverdraft = true
                        } else {
                            onSaveExpense(createExpense(description, amount.trim(), category, dateIso, receiptUri, trip.id))
                            onNavigateBack()
                        }
                    }
                },
                enabled = selectedTrip != null &&
                    description.isNotBlank() &&
                    parsedAmount != null &&
                    parsedAmount > 0.0 &&
                    parsedAmount.isFinite(),
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Registrar Gasto", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showDatePicker) {
        VerticalDatePickerDialog(
            initialDate = selectedDate ?: LocalDate.now(),
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                selectedDate = picked
                showDatePicker = false
            }
        )
    }
    if (showOverdraft) {
        val dateIso = selectedDate?.toString() ?: LocalDate.now().toString()
        AlertDialog(
            onDismissRequest = { showOverdraft = false },
            title = { Text("Posible sobregiro") },
            text = { Text("Este gasto supera el presupuesto restante del viaje. ¿Deseas registrarlo de todas formas?") },
            confirmButton = {
                TextButton(onClick = {
                    selectedTrip?.let { trip ->
                        showOverdraft = false
                        onSaveExpense(createExpense(description, amount.trim(), category, dateIso, receiptUri, trip.id))
                        onNavigateBack()
                    }
                }) { Text("Registrar", color = DestructiveRed) }
            },
            dismissButton = { TextButton(onClick = { showOverdraft = false }) { Text("Cancelar") } },
            containerColor = DestructiveLight
        )
    }
    if (cameraPermissionDenied) {
        AlertDialog(
            onDismissRequest = { cameraPermissionDenied = false },
            title = { Text("Permiso de cámara requerido") },
            text = { Text("Para escanear un recibo debes permitir el acceso a la cámara.") },
            confirmButton = { TextButton(onClick = { cameraPermissionDenied = false }) { Text("Entendido") } }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseDropdown(
    value: String,
    expanded: Boolean,
    onExpandedChange: () -> Unit,
    options: List<String>,
    modifier: Modifier = Modifier,
    onOptionSelected: (String) -> Unit
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { onExpandedChange() }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            modifier = modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = RoundedCornerShape(8.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = onExpandedChange
        ) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { onOptionSelected(option) })
            }
        }
    }
}

private fun createExpense(
    description: String,
    amount: String,
    category: ExpenseCategory,
    date: String,
    receiptUri: android.net.Uri?,
    tripId: Long
) = Expense(
    tripId = tripId.toString(),
    title = description.trim(),
    amount = amount.toDoubleOrNull() ?: 0.0,
    category = category.label,
    receiptUrl = receiptUri?.toString(),
    createdAt = date
)

/**
 * Determina si un nuevo gasto supera el presupuesto disponible del viaje seleccionado.
 * Usa BigDecimal para evitar falsos positivos por redondeo binario en sumas decimales.
 */
internal fun isExpenseOverBudget(
    expenseAmount: Double,
    trip: TripEntity,
    expenses: List<Expense>,
    budgetRemainingOverride: Double? = null
): Boolean {
    if (!expenseAmount.isFinite() || expenseAmount <= 0.0) return false
    val amountDecimal = BigDecimal.valueOf(expenseAmount)

    if (budgetRemainingOverride != null) {
        if (!budgetRemainingOverride.isFinite()) return false
        return amountDecimal > BigDecimal.valueOf(budgetRemainingOverride)
    }

    if (trip.budgetLimit <= 0.0) return false
    val spent = expenses
        .asSequence()
        .filter { it.tripId == trip.id.toString() }
        .fold(BigDecimal.ZERO) { acc, expense ->
            acc.add(BigDecimal.valueOf(expense.amount))
        }
    return spent.add(amountDecimal) > BigDecimal.valueOf(trip.budgetLimit)
}

private fun categoryFor(label: String) =
    ExpenseCategory.entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: ExpenseCategory.OTHER

private fun tripLabel(trip: TripEntity) =
    "${trip.destination} (${trip.startDate} - ${trip.endDate})"

private fun tripName(expense: Expense, trips: List<TripEntity>) =
    trips.firstOrNull { it.id.toString() == expense.tripId }?.destination ?: "Viaje sin asignar"

private fun formatExpenseDate(rawDate: String): String {
    val trimmed = rawDate.trim()
    if (trimmed.isBlank()) return "Sin fecha"
    val outFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    trimmed.toLongOrNull()?.let { millis ->
        return try {
            Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(outFormatter)
        } catch (_: Exception) {
            trimmed
        }
    }

    if (trimmed.length >= 10 && trimmed[4] == '-' && trimmed[7] == '-') {
        try {
            return LocalDate.parse(trimmed.take(10), DateTimeFormatter.ISO_LOCAL_DATE)
                .format(outFormatter)
        } catch (_: Exception) {
        }
    }

    return trimmed
}

/**
 * Selector de fecha con desplazamiento vertical (bajando/subiendo por meses)
 * y manejo directo de LocalDate para evitar desfases de zona horaria.
 */
@Composable
private fun VerticalDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    var tempSelectedDate by remember { mutableStateOf(initialDate) }
    val months = remember {
        val base = YearMonth.from(today)
        (-12..24).map { offset -> base.plusMonths(offset.toLong()) }
    }
    val initialMonthIndex = remember(initialDate) {
        months.indexOf(YearMonth.from(initialDate)).coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialMonthIndex)
    val esLocale = remember { Locale("es", "ES") }
    val headerFormatter = remember { DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", esLocale) }
    val monthTitleFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", esLocale) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Seleccionar fecha",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tempSelectedDate.format(headerFormatter).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(14.dp))

                // Encabezado fijo de días (Domingo a Sábado)
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("D", "L", "M", "M", "J", "V", "S").forEach { dayLetter ->
                        Text(
                            text = dayLetter,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // Lista vertical de meses (desplazamiento hacia abajo/arriba)
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(months, key = { it.toString() }) { month ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = month.format(monthTitleFormatter).replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            val firstOffset = month.atDay(1).dayOfWeek.value % 7
                            val totalDays = month.lengthOfMonth()
                            val cells = List(firstOffset) { null } + (1..totalDays).map { month.atDay(it) }
                            val weeks = cells.chunked(7)

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                weeks.forEach { week ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        for (col in 0 until 7) {
                                            val day = week.getOrNull(col)
                                            if (day == null) {
                                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                            } else {
                                                val isSelected = day == tempSelectedDate
                                                val isToday = day == today
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .padding(2.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) BrandPrimary else Color.Transparent
                                                        )
                                                        .then(
                                                            if (!isSelected && isToday) {
                                                                Modifier.border(1.dp, BrandPrimary, CircleShape)
                                                            } else {
                                                                Modifier
                                                            }
                                                        )
                                                        .clickable { tempSelectedDate = day },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = day.dayOfMonth.toString(),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                        color = when {
                                                            isSelected -> Color.White
                                                            isToday -> BrandPrimary
                                                            else -> MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { onConfirm(tempSelectedDate) }) {
                        Text("Aceptar", color = BrandPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
