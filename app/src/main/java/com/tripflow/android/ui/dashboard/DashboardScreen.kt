package com.tripflow.android.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tripflow.android.data.local.entity.TripEntity
import com.tripflow.android.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Módulo Dashboard & Estadísticas - Asignado a Integrante 5 (feature/dashboard)
 * Conectado exclusivamente a la base de datos local (Room).
 * Incluye:
 * - Estado de Bienvenida (sin viajes en la base de datos)
 * - Tarjeta de Viaje Activo con contador de días restantes
 * - Resumen de presupuesto y barra de progreso interactiva (Magenta / Rojo sobregiro)
 * - Gráfica de gastos interactiva con tabs (Semana / Mes) y tooltips
 * - Speed Dial FAB animado tipo Nequi (+ rota 45° y despliega "Nuevo Viaje" y "Nuevo Gasto")
 */
@Composable
fun DashboardScreen(
    onNavigateToNewTrip: () -> Unit,
    onNavigateToNewExpense: () -> Unit,
    onLogout: () -> Unit,
    viewModel: DashboardViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var isSpeedDialOpen by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            containerColor = Color.Transparent
        ) { paddingValues ->
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = BrandPrimary)
                }
            } else if (uiState.activeTrip == null) {
                // Estado de bienvenida cuando no hay viajes registrados en Room
                DashboardEmptyState(
                    paddingValues = paddingValues,
                    onNewTripClick = onNavigateToNewTrip,
                    onLogout = { showLogoutDialog = true }
                )
            } else {
                // Contenido principal del Dashboard con datos reales de Room
                DashboardContent(
                    paddingValues = paddingValues,
                    uiState = uiState,
                    onTripSelected = { viewModel.selectTrip(it) },
                    onTimeRangeSelected = { viewModel.setTimeRange(it) },
                    onLogout = { showLogoutDialog = true }
                )
            }
        }

        // Overlay semitransparente detrás del Speed Dial para atenuar el fondo
        if (isSpeedDialOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isSpeedDialOpen = false }
            )
        }

        // Speed Dial FAB por delante del overlay oscuro para que las opciones sean visibles y clicables
        SpeedDialFab(
            isOpen = isSpeedDialOpen,
            onToggle = { isSpeedDialOpen = !isSpeedDialOpen },
            onNewTrip = {
                isSpeedDialOpen = false
                onNavigateToNewTrip()
            },
            onNewExpense = {
                isSpeedDialOpen = false
                onNavigateToNewExpense()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.ExitToApp,
                    contentDescription = null,
                    tint = DestructiveRed
                )
            },
            title = {
                Text(
                    text = "Cerrar sesión",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "¿Deseas cerrar tu sesión actual en TripFlow?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) {
                    Text(
                        text = "Cerrar sesión",
                        color = DestructiveRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(
                        text = "Cancelar",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}

/**
 * Vista de contenido activo del Dashboard con scroll
 */
@Composable
private fun DashboardContent(
    paddingValues: PaddingValues,
    uiState: DashboardUiState,
    onTripSelected: (Long) -> Unit,
    onTimeRangeSelected: (TimeRangeFilter) -> Unit,
    onLogout: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Encabezado con botón de cerrar sesión
        DashboardHeader(onLogout = onLogout)

        // Tarjeta de Viaje Activo con selector rápido si hay múltiples viajes
        uiState.activeTrip?.let { trip ->
            ActiveTripCard(
                trip = trip,
                availableTrips = uiState.availableTrips,
                daysRemaining = uiState.daysRemaining,
                onTripSelected = onTripSelected
            )
        }

        // Tarjeta de Presupuesto Consumido
        BudgetCard(
            totalSpent = uiState.totalSpent,
            budgetLimit = uiState.budgetLimit,
            currency = uiState.currency,
            dailyBudgetAllowance = uiState.dailyBudgetAllowance,
            isNearBudgetLimit = uiState.isNearBudgetLimit,
            overdraftAlertsEnabled = uiState.overdraftAlertsEnabled
        )

        // Gráfica de Gastos
        ExpensesChartCard(
            dailyStats = uiState.dailyStats,
            selectedRange = uiState.selectedTimeRange,
            currency = uiState.currency,
            onRangeSelected = onTimeRangeSelected
        )

        // Resumen compacto por categoría de gasto
        if (uiState.categoryBreakdown.isNotEmpty()) {
            CategoryBreakdownCard(
                categories = uiState.categoryBreakdown,
                expensesCount = uiState.activeTripExpenses.size,
                currency = uiState.currency
            )
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}

/**
 * Encabezado de la pantalla con botón de cerrar sesión
 */
@Composable
private fun DashboardHeader(onLogout: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Dashboard",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
            Text(
                text = "Resumen de viaje activo y finanzas",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }

        // Botón de Cerrar Sesión
        IconButton(onClick = onLogout) {
            Icon(
                imageVector = Icons.Rounded.ExitToApp,
                contentDescription = "Cerrar sesión",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Tarjeta del Viaje Activo (con selector rápido cuando el usuario tiene más de un viaje)
 */
@Composable
private fun ActiveTripCard(
    trip: TripEntity,
    availableTrips: List<TripEntity>,
    daysRemaining: Long,
    onTripSelected: (Long) -> Unit
) {
    val statusInfo = getTripStatusInfo(trip.startDate, trip.endDate)
    val formattedDates = formatTripDates(trip.startDate, trip.endDate)
    val hasMultipleTrips = availableTrips.size > 1
    var isTripMenuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = Color.Black.copy(alpha = 0.05f)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Fila superior: Destino (con selector desplegable si hay > 1 viaje) + Badge de Estado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (hasMultipleTrips) {
                                    Modifier.clickable { isTripMenuExpanded = true }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "Ubicación",
                            tint = BrandPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = trip.destination,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (hasMultipleTrips) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Cambiar viaje",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = isTripMenuExpanded,
                        onDismissRequest = { isTripMenuExpanded = false }
                    ) {
                        availableTrips.forEach { option ->
                            val isCurrent = option.id == trip.id
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = option.destination,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isCurrent) BrandPrimary else MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatTripDates(option.startDate, option.endDate),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                trailingIcon = if (isCurrent) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Viaje seleccionado",
                                            tint = BrandPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    isTripMenuExpanded = false
                                    onTripSelected(option.id)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Badge de estado
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusInfo.bgColor
                ) {
                    Text(
                        text = statusInfo.label,
                        color = statusInfo.textColor,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)

            // Fila inferior: Fechas y Contador de Días Restantes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = "Fechas",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = formattedDates,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }

                val isFinished = statusInfo.label == "Finalizado"
                val daysBadgeText = when {
                    isFinished -> "Finalizado"
                    daysRemaining > 0 -> "$daysRemaining días rest."
                    else -> "Último día"
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isFinished) StatusFinishedBg else BrandLight
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "Días restantes",
                            tint = if (isFinished) StatusFinishedText else BrandPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = daysBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isFinished) StatusFinishedText else BrandPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

private val WarningAmber = Color(0xFFD97706)
private val WarningAmberLight = Color(0xFFFEF3C7)

/**
 * Tarjeta de Presupuesto Consumido con Barra de Progreso, alerta preventiva y ritmo diario
 */
@Composable
private fun BudgetCard(
    totalSpent: Double,
    budgetLimit: Double,
    currency: String,
    dailyBudgetAllowance: Double?,
    isNearBudgetLimit: Boolean,
    overdraftAlertsEnabled: Boolean,
) {
    val targetProgress = if (budgetLimit > 0) {
        (totalSpent / budgetLimit).toFloat().coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 450),
        label = "budgetProgress"
    )

    val progressPercent = if (budgetLimit > 0) {
        ((totalSpent / budgetLimit) * 100).toInt()
    } else 0

    val remaining = budgetLimit - totalSpent
    val isOver = (totalSpent > budgetLimit) && (budgetLimit > 0)

    val accentColor = when {
        isOver -> DestructiveRed
        isNearBudgetLimit -> WarningAmber
        else -> BrandPrimary
    }
    val trackColor = when {
        isOver -> DestructiveLight
        isNearBudgetLimit -> WarningAmberLight
        else -> BrandLight
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = Color.Black.copy(alpha = 0.05f)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Presupuesto Consumido",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )

                // Porcentaje
                Text(
                    text = "$progressPercent%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                )
            }

            // Barra de progreso animada
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = accentColor,
                trackColor = trackColor
            )

            // Aviso sutil preventivo o de sobregiro (respetando preferencia de alertas)
            if (overdraftAlertsEnabled && (isOver || isNearBudgetLimit)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isOver) DestructiveLight else WarningAmberLight
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (isOver) DestructiveRed else WarningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isOver) {
                                "Superaste el límite de presupuesto de este viaje"
                            } else {
                                "Cerca del límite de presupuesto ($progressPercent% usado)"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isOver) DestructiveRed else WarningAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            // Valores de dinero: Gastado / Límite
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Gastado",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Text(
                        text = String.format(Locale.US, "$%,.2f %s", totalSpent, currency),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isOver) DestructiveRed else MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Límite Total",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Text(
                        text = String.format(Locale.US, "$%,.2f %s", budgetLimit, currency),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)

            // Indicador de disponible o sobregiro
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isOver) "Monto Excedido" else "Saldo Disponible",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (isOver) DestructiveRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = if (isOver) {
                            String.format(Locale.US, "+$%,.2f %s", totalSpent - budgetLimit, currency)
                        } else {
                            String.format(Locale.US, "$%,.2f %s", remaining.coerceAtLeast(0.0), currency)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isOver) DestructiveRed else StatusActiveText
                        )
                    )
                }

                // Ritmo diario sugerido cuando el viaje está activo/próximo y no está en sobregiro
                if (!isOver && dailyBudgetAllowance != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Presupuesto diario sugerido",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Text(
                            text = String.format(Locale.US, "$%,.2f %s/día", dailyBudgetAllowance, currency),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Gráfica de Gastos Interactiva con Tabs (Semana / Mes) y Tooltip al tocar
 */
@Composable
private fun ExpensesChartCard(
    dailyStats: List<DailyExpenseStat>,
    selectedRange: TimeRangeFilter,
    currency: String,
    onRangeSelected: (TimeRangeFilter) -> Unit
) {
    var selectedBarIndex by remember(selectedRange) { mutableStateOf<Int?>(null) }
    val rawMax = dailyStats.maxOfOrNull { it.amount } ?: 0.0
    val maxAmount = if (rawMax > 0.0) rawMax else 1.0
    val scrollState = rememberScrollState()

    // En vista mensual, desplazar automáticamente hacia hoy o el último día con gasto
    LaunchedEffect(selectedRange, dailyStats) {
        if (selectedRange == TimeRangeFilter.MONTH && dailyStats.isNotEmpty()) {
            val todayStr = LocalDate.now().toString()
            val targetIdx = dailyStats.indexOfFirst { it.dateString == todayStr }
                .takeIf { it >= 0 }
                ?: dailyStats.indexOfLast { it.amount > 0.0 }
                    .takeIf { it >= 0 }
                ?: 0
            if (targetIdx > 3) {
                scrollState.scrollTo(((targetIdx - 3) * 90).coerceAtMost(scrollState.maxValue))
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = Color.Black.copy(alpha = 0.05f)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Selector de Rango (Esta Semana / Este Mes)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gráfica de Gastos",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )

                // Segmented Buttons / Tabs
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        ChartTabButton(
                            title = "Esta Semana",
                            isSelected = selectedRange == TimeRangeFilter.WEEK,
                            onClick = {
                                selectedBarIndex = null
                                onRangeSelected(TimeRangeFilter.WEEK)
                            }
                        )
                        ChartTabButton(
                            title = "Este Mes",
                            isSelected = selectedRange == TimeRangeFilter.MONTH,
                            onClick = {
                                selectedBarIndex = null
                                onRangeSelected(TimeRangeFilter.MONTH)
                            }
                        )
                    }
                }
            }

            // Tooltip si hay una barra seleccionada o aviso si el periodo no tiene gastos
            val hasAnyExpensesInRange = dailyStats.any { it.amount > 0.0 }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                contentAlignment = Alignment.Center
            ) {
                if (selectedBarIndex != null && selectedBarIndex!! in dailyStats.indices) {
                    val stat = dailyStats[selectedBarIndex!!]
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrandPrimary
                    ) {
                        Text(
                            text = "${formatChartTooltipDate(stat.dateString)}: " + String.format(Locale.US, "$%,.2f %s", stat.amount, currency),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Text(
                        text = if (hasAnyExpensesInRange) {
                            "Toca una barra para ver detalles"
                        } else {
                            "Sin gastos registrados en este periodo"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    )
                }
            }

            // Área de Barras con animación suave e indicador del día actual
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .then(
                        if (selectedRange == TimeRangeFilter.MONTH) Modifier.horizontalScroll(scrollState)
                        else Modifier
                    ),
                horizontalArrangement = if (selectedRange == TimeRangeFilter.WEEK) Arrangement.spacedBy(4.dp) else Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                dailyStats.forEachIndexed { index, stat ->
                    val isSelected = selectedBarIndex == index
                    val targetHeightFraction = if (stat.amount > 0.0) {
                        (stat.amount / maxAmount).toFloat().coerceIn(0.12f, 1f)
                    } else {
                        0.04f
                    }
                    val animatedHeightFraction by animateFloatAsState(
                        targetValue = targetHeightFraction,
                        animationSpec = tween(durationMillis = 350),
                        label = "barHeight_$index"
                    )
                    val itemModifier = if (selectedRange == TimeRangeFilter.WEEK) {
                        Modifier.weight(1f)
                    } else {
                        Modifier.width(26.dp)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = itemModifier
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                selectedBarIndex = if (selectedBarIndex == index) null else index
                            }
                    ) {
                        // Barra animada
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (isSelected) 0.85f else 0.7f)
                                    .fillMaxHeight(animatedHeightFraction)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(
                                        when {
                                            isSelected -> BrandPrimary
                                            stat.amount > 0 -> BrandPrimary.copy(alpha = 0.75f)
                                            else -> MaterialTheme.colorScheme.outline
                                        }
                                    )
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Etiqueta del día
                        Text(
                            text = stat.dayLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected || stat.isToday || stat.amount > 0) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    isSelected || stat.isToday -> BrandPrimary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            ),
                            maxLines = 1
                        )

                        // Punto sutil indicador del día de hoy
                        Box(
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (stat.isToday) BrandPrimary else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tarjeta compacta de desglose de gastos por categoría con barra segmentada
 */
@Composable
private fun CategoryBreakdownCard(
    categories: List<CategoryExpenseSummary>,
    expensesCount: Int,
    currency: String,
) {
    var showAll by remember(categories) { mutableStateOf(false) }
    val visibleCategories = if (showAll || categories.size <= 4) categories else categories.take(4)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = Color.Black.copy(alpha = 0.05f)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Encabezado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gastos por Categoría",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
                Text(
                    text = if (expensesCount == 1) "1 gasto" else "$expensesCount gastos",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Barra segmentada proporcional
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                categories.forEach { item ->
                    val style = categoryVisualStyle(item.category)
                    Box(
                        modifier = Modifier
                            .weight(item.percentage.coerceAtLeast(0.02f))
                            .fillMaxHeight()
                            .background(style.accentColor)
                    )
                }
            }

            // Filas de categorías
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                visibleCategories.forEach { item ->
                    val style = categoryVisualStyle(item.category)
                    val percentInt = (item.percentage * 100).toInt().coerceAtLeast(1)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(style.backgroundColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = item.category,
                                tint = style.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.category,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$percentInt% del total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = String.format(Locale.US, "$%,.2f %s", item.amount, currency),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }

            if (categories.size > 4) {
                TextButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier.align(Alignment.End),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (showAll) "Ver menos" else "Ver todas (${categories.size})",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = BrandPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }
}

private data class CategoryVisualStyle(
    val icon: ImageVector,
    val backgroundColor: Color,
    val accentColor: Color,
)

private fun categoryVisualStyle(category: String): CategoryVisualStyle {
    return when (category.trim().lowercase(Locale.ROOT)) {
        "alimentación", "alimentacion", "comida" -> CategoryVisualStyle(
            icon = Icons.Rounded.Restaurant,
            backgroundColor = CatFoodBg,
            accentColor = CatFoodText,
        )
        "transporte" -> CategoryVisualStyle(
            icon = Icons.Rounded.DirectionsBus,
            backgroundColor = CatTransportBg,
            accentColor = CatTransportText,
        )
        "alojamiento", "hospedaje" -> CategoryVisualStyle(
            icon = Icons.Rounded.Bed,
            backgroundColor = CatLodgingBg,
            accentColor = CatLodgingText,
        )
        "entretenimiento", "actividades" -> CategoryVisualStyle(
            icon = Icons.Rounded.ConfirmationNumber,
            backgroundColor = CatEntertainmentBg,
            accentColor = CatEntertainmentText,
        )
        "vuelos", "vuelo" -> CategoryVisualStyle(
            icon = Icons.Rounded.Flight,
            backgroundColor = CatFlightsBg,
            accentColor = CatFlightsText,
        )
        else -> CategoryVisualStyle(
            icon = Icons.Rounded.MoreHoriz,
            backgroundColor = CatOtherBg,
            accentColor = CatOtherText,
        )
    }
}

@Composable
private fun ChartTabButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) BrandPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/**
 * Estado Vacío (Sin viajes creados en Room)
 */
@Composable
private fun DashboardEmptyState(
    paddingValues: PaddingValues,
    onNewTripClick: () -> Unit,
    onLogout: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        IconButton(
            onClick = onLogout,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ExitToApp,
                contentDescription = "Cerrar sesión",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
        // Logo o ícono destacado
        Surface(
            shape = CircleShape,
            color = BrandLight,
            modifier = Modifier.size(100.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.FlightTakeoff,
                    contentDescription = "Logo TripFlow",
                    tint = BrandPrimary,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "¡Bienvenido a TripFlow!",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Aún no tienes ningún viaje registrado. Crea tu primer viaje para comenzar a registrar gastos y controlar tu presupuesto en tiempo real.",
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 22.sp
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onNewTripClick,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Crear mi primer viaje",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
        }
        }
    }
}

/**
 * Speed Dial FAB estilo Nequi
 */
@Composable
private fun SpeedDialFab(
    isOpen: Boolean,
    onToggle: () -> Unit,
    onNewTrip: () -> Unit,
    onNewExpense: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (isOpen) 45f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "fab_rotation"
    )

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.padding(bottom = 12.dp, end = 4.dp)
    ) {
        // Elementos desplegables
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(tween(200)) + slideInVertically(
                animationSpec = tween(200),
                initialOffsetY = { it / 2 }
            ),
            exit = fadeOut(tween(150)) + slideOutVertically(
                animationSpec = tween(150),
                targetOffsetY = { it / 2 }
            )
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Opción 1: Nuevo Viaje (ícono de mapa)
                SpeedDialItem(
                    label = "Nuevo Viaje",
                    icon = Icons.Rounded.Map,
                    onClick = onNewTrip
                )

                // Opción 2: Nuevo Gasto (ícono de ticket)
                SpeedDialItem(
                    label = "Nuevo Gasto",
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    onClick = onNewExpense
                )
            }
        }

        // Botón FAB principal
        FloatingActionButton(
            onClick = onToggle,
            shape = CircleShape,
            containerColor = BrandPrimary,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
            modifier = Modifier.size(56.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = if (isOpen) "Cerrar opciones" else "Acciones rápidas",
                modifier = Modifier
                    .size(28.dp)
                    .rotate(rotation)
            )
        }
    }
}

@Composable
private fun SpeedDialItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        // Etiqueta flotante con sombra
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        // Mini FAB circular
        SmallFloatingActionButton(
            onClick = onClick,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = BrandPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// -------------------------------------------------------------
// Utilidades de Fechas y Estados
// -------------------------------------------------------------

private data class TripStatusInfo(
    val label: String,
    val bgColor: Color,
    val textColor: Color
)

private fun getTripStatusInfo(startDateStr: String, endDateStr: String): TripStatusInfo {
    return try {
        val today = LocalDate.now()
        val formatter = DateTimeFormatter.ISO_DATE
        val start = LocalDate.parse(startDateStr.take(10), formatter)
        val end = LocalDate.parse(endDateStr.take(10), formatter)

        when {
            today.isBefore(start) -> TripStatusInfo("Próximo a iniciar", StatusUpcomingBg, StatusUpcomingText)
            today.isAfter(end) -> TripStatusInfo("Finalizado", StatusFinishedBg, StatusFinishedText)
            else -> TripStatusInfo("En curso", StatusActiveBg, StatusActiveText)
        }
    } catch (_: Exception) {
        TripStatusInfo("En curso", StatusActiveBg, StatusActiveText)
    }
}

private fun formatTripDates(startDateStr: String, endDateStr: String): String {
    return try {
        val formatter = DateTimeFormatter.ISO_DATE
        val outFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale("es", "ES"))
        val outYearFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("es", "ES"))

        val start = LocalDate.parse(startDateStr.take(10), formatter)
        val end = LocalDate.parse(endDateStr.take(10), formatter)

        "${start.format(outFormatter)} - ${end.format(outYearFormatter)}"
    } catch (_: Exception) {
        "$startDateStr - $endDateStr"
    }
}

private fun formatChartTooltipDate(dateStr: String): String {
    return try {
        val date = LocalDate.parse(dateStr.take(10), DateTimeFormatter.ISO_LOCAL_DATE)
        date.format(DateTimeFormatter.ofPattern("EEE dd MMM", Locale("es", "ES")))
            .replaceFirstChar { it.uppercase() }
    } catch (_: Exception) {
        dateStr
    }
}
