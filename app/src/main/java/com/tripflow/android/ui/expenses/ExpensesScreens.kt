package com.tripflow.android.ui.expenses

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.tripflow.android.R
import com.tripflow.android.data.local.entity.TripEntity
import com.tripflow.android.data.model.Expense
import com.tripflow.android.ui.theme.BrandPrimary
import com.tripflow.android.ui.trips.ThousandsSeparatorVisualTransformation
import java.io.File
import java.io.FileOutputStream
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

private enum class ExpenseCategory(
    val label: String,
    val background: Color,
    val foreground: Color,
    val icon: ImageVector
) {
    FOOD("Alimentación", CatFoodBg, CatFoodText, Icons.Default.Restaurant),
    TRANSPORT("Transporte", CatTransportBg, CatTransportText, Icons.Default.DirectionsBus),
    LODGING("Alojamiento", CatLodgingBg, CatLodgingText, Icons.Default.Bed),
    ENTERTAINMENT("Entretenimiento", CatEntertainmentBg, CatEntertainmentText, Icons.Default.ConfirmationNumber),
    FLIGHT("Vuelos", CatFlightsBg, CatFlightsText, Icons.Default.Flight),
    OTHER("Otros", CatOtherBg, CatOtherText, Icons.Default.MoreHoriz)
}

@Composable
fun ExpensesScreen(
    onNavigateToNewExpense: () -> Unit,
    onNavigateToEditExpense: (Expense) -> Unit = {},
    onDeleteExpense: (Expense) -> Unit = {},
    expenses: List<Expense> = emptyList(),
    trips: List<TripEntity> = emptyList()
) {
    var selectedExpense by remember { mutableStateOf<Expense?>(null) }
    var expenseToDelete by remember { mutableStateOf<Expense?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToNewExpense,
                shape = CircleShape,
                containerColor = BrandPrimary,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .padding(end = 4.dp, bottom = 12.dp)
                    .size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Nuevo gasto",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(0.dp))
            Column {
                Text(
                    text = "Mis Gastos",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
                Text(
                    text = "Historial y detalles de compras realizadas",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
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
        ExpenseDetailsSheet(
            expense = expense,
            trips = trips,
            onEdit = {
                selectedExpense = null
                onNavigateToEditExpense(expense)
            },
            onDelete = {
                selectedExpense = null
                expenseToDelete = expense
            },
            onDismiss = { selectedExpense = null }
        )
    }

    expenseToDelete?.let { expense ->
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = DestructiveRed
                )
            },
            title = {
                Text(
                    text = "Eliminar gasto",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "¿Deseas eliminar el gasto \"${expense.title}\"? Esta acción no se puede deshacer.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(expense)
                        expenseToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DestructiveRed)
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { expenseToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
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
                Text(formatExpenseAmount(expense.amount), color = BrandPrimary, style = MaterialTheme.typography.titleSmall)
                if (!expense.receiptUrl.isNullOrBlank()) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, "Tiene recibo", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun CategoryIcon(
    category: ExpenseCategory,
    size: Dp = 46.dp,
    iconSize: Dp = 24.dp
) {
    Box(
        Modifier.size(size).clip(CircleShape).background(category.background),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = category.icon,
            contentDescription = category.label,
            tint = category.foreground,
            modifier = Modifier.size(iconSize)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseDetailsSheet(
    expense: Expense,
    trips: List<TripEntity>,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var showFullReceipt by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            Text(expense.title, style = MaterialTheme.typography.titleLarge)
            Text(tripName(expense, trips), color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(Modifier.padding(vertical = 18.dp))
            DetailLine("Fecha", formatExpenseDate(expense.createdAt))
            DetailLine("Categoría", categoryFor(expense.category).label)
            DetailLine("Monto", formatExpenseAmount(expense.amount))
            if (!expense.receiptUrl.isNullOrBlank()) {
                Text("Recibo adjunto", modifier = Modifier.padding(top = 18.dp), style = MaterialTheme.typography.titleSmall)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { showFullReceipt = true },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = expense.receiptUrl,
                        contentDescription = "Recibo adjunto",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onEdit, Modifier.weight(1f)) { Text("Editar") }
                Button(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = DestructiveRed)
                ) {
                    Icon(Icons.Default.Delete, null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar", color = Color.White)
                }
            }
        }
    }

    if (showFullReceipt && !expense.receiptUrl.isNullOrBlank()) {
        Dialog(onDismissRequest = { showFullReceipt = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    AsyncImage(
                        model = expense.receiptUrl,
                        contentDescription = "Recibo adjunto ampliado",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    TextButton(
                        onClick = { showFullReceipt = false },
                        modifier = Modifier.align(Alignment.End).padding(top = 4.dp)
                    ) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}

private fun formatExpenseAmount(amount: Double): String {
    return "-${String.format(Locale.US, "$%,.2f", amount)}"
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
    initialExpense: Expense? = null,
    onSaveExpense: (Expense) -> Unit = {}
) {
    val isEditMode = initialExpense != null
    var selectedTrip by remember(initialExpense?.id, trips) {
        mutableStateOf(
            initialExpense?.let { exp -> trips.firstOrNull { it.id.toString() == exp.tripId } }
        )
    }
    var tripExpanded by remember { mutableStateOf(false) }
    var category by remember(initialExpense?.id) {
        mutableStateOf(initialExpense?.let { categoryFor(it.category) } ?: ExpenseCategory.LODGING)
    }
    var categoryExpanded by remember { mutableStateOf(false) }
    var selectedDate by remember(initialExpense?.id) {
        mutableStateOf(
            initialExpense?.createdAt?.let { raw -> runCatching { LocalDate.parse(raw) }.getOrNull() }
        )
    }
    var description by remember(initialExpense?.id) {
        mutableStateOf(initialExpense?.title ?: "")
    }
    var amount by remember(initialExpense?.id) {
        mutableStateOf(
            initialExpense?.amount?.let { formatEditableAmount(it) } ?: ""
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showOverdraft by remember { mutableStateOf(false) }
    var receiptBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var receiptUri by remember(initialExpense?.id) {
        mutableStateOf(
            initialExpense?.receiptUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        )
    }
    var cameraPermissionDenied by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        receiptBitmap = bitmap
        receiptUri = bitmap?.let { saveReceiptBitmapToFile(context, it) }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) cameraLauncher.launch(null) else cameraPermissionDenied = true
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        receiptUri = uri?.let { copyReceiptUriToFile(context, it) ?: it }
        receiptBitmap = null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Editar Gasto" else "Nuevo Gasto",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    Image(
                        painter = painterResource(id = R.drawable.icon),
                        contentDescription = "TripFlow Logo",
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .size(28.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(scrollState).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Text(
                    text = if (isEditMode) "Actualiza tu gasto" else "Registra tu gasto",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
                Text(
                    text = if (isEditMode) {
                        "Modifica el viaje, fecha, categoría, monto o recibo del gasto seleccionado."
                    } else {
                        "Ingresa los detalles de tu compra, selecciona la categoría y adjunta el recibo si lo deseas."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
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
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { CategoryIcon(category = category, size = 28.dp, iconSize = 16.dp) },
                optionLeadingIcon = { label ->
                    CategoryIcon(category = categoryFor(label), size = 28.dp, iconSize = 16.dp)
                }
            ) { selectedLabel ->
                category = categoryFor(selectedLabel)
                categoryExpanded = false
            }

            FieldLabel("Descripción")
            OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), placeholder = { Text("Descripción") }, singleLine = true, shape = RoundedCornerShape(8.dp))

            FieldLabel("Monto")
            OutlinedTextField(
                value = amount,
                onValueChange = { input ->
                    val sanitized = input.replace(",", "")
                    if (sanitized.isEmpty() || sanitized.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amount = sanitized
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                visualTransformation = ThousandsSeparatorVisualTransformation(),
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
                            budgetRemainingOverride = budgetRemaining,
                            excludeExpenseId = initialExpense?.id
                        )
                        if (overdraft) {
                            showOverdraft = true
                        } else {
                            onSaveExpense(
                                createExpense(
                                    description = description,
                                    amount = amount.trim(),
                                    category = category,
                                    date = dateIso,
                                    receiptUri = receiptUri,
                                    tripId = trip.id,
                                    existingId = initialExpense?.id ?: ""
                                )
                            )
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
                Text(
                    if (isEditMode) "Guardar Cambios" else "Registrar Gasto",
                    style = MaterialTheme.typography.titleMedium
                )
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
            icon = {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = DestructiveRed
                )
            },
            title = {
                Text(
                    text = "Posible sobregiro",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Este gasto supera el presupuesto restante del viaje. ¿Deseas registrarlo de todas formas?",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedTrip?.let { trip ->
                            showOverdraft = false
                            onSaveExpense(
                                createExpense(
                                    description = description,
                                    amount = amount.trim(),
                                    category = category,
                                    date = dateIso,
                                    receiptUri = receiptUri,
                                    tripId = trip.id,
                                    existingId = initialExpense?.id ?: ""
                                )
                            )
                            onNavigateBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DestructiveRed)
                ) {
                    Text("Registrar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverdraft = false }) {
                    Text("Cancelar")
                }
            }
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
    leadingIcon: (@Composable () -> Unit)? = null,
    optionLeadingIcon: (@Composable (String) -> Unit)? = null,
    onOptionSelected: (String) -> Unit
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { onExpandedChange() }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            modifier = modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
            leadingIcon = leadingIcon,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = RoundedCornerShape(8.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = onExpandedChange
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    leadingIcon = optionLeadingIcon?.let { iconProvider ->
                        { iconProvider(option) }
                    },
                    onClick = { onOptionSelected(option) }
                )
            }
        }
    }
}

private fun createExpense(
    description: String,
    amount: String,
    category: ExpenseCategory,
    date: String,
    receiptUri: Uri?,
    tripId: Long,
    existingId: String = ""
) = Expense(
    id = existingId,
    tripId = tripId.toString(),
    title = description.trim(),
    amount = amount.toDoubleOrNull() ?: 0.0,
    category = category.label,
    receiptUrl = receiptUri?.toString(),
    createdAt = date
)

private fun formatEditableAmount(amount: Double): String {
    val decimal = BigDecimal.valueOf(amount).stripTrailingZeros()
    val normalized = if (decimal.scale() < 0) decimal.setScale(0) else decimal
    return normalized.toPlainString()
}

private fun saveReceiptBitmapToFile(context: Context, bitmap: Bitmap): Uri? {
    return runCatching {
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        Uri.fromFile(file)
    }.getOrNull()
}

private fun copyReceiptUriToFile(context: Context, sourceUri: Uri): Uri? {
    return runCatching {
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")

        // Calcular factor de reducción para evitar BLOBs > 2 MB en SQLite (CursorWindow)
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, boundsOpts)
        }

        val maxDim = 1280
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decodedBitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        }

        if (decodedBitmap != null) {
            FileOutputStream(file).use { out ->
                decodedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
            decodedBitmap.recycle()
        } else {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
        }

        Uri.fromFile(file)
    }.getOrNull()
}

/**
 * Determina si un nuevo gasto supera el presupuesto disponible del viaje seleccionado.
 * Usa BigDecimal para evitar falsos positivos por redondeo binario en sumas decimales.
 */
internal fun isExpenseOverBudget(
    expenseAmount: Double,
    trip: TripEntity,
    expenses: List<Expense>,
    budgetRemainingOverride: Double? = null,
    excludeExpenseId: String? = null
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
        .filter { it.tripId == trip.id.toString() && it.id != excludeExpenseId }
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
