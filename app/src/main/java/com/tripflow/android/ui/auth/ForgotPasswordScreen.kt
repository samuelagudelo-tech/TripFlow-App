package com.tripflow.android.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tripflow.android.ui.theme.BrandLight
import com.tripflow.android.ui.theme.BrandPrimary
import com.tripflow.android.ui.theme.DestructiveRed
import kotlinx.coroutines.delay

private enum class RecoveryStep {
    EMAIL,
    VERIFY_CODE,
    RESET_PASSWORD
}

@Composable
fun ForgotPasswordScreen(
    onNavigateBack: () -> Unit,
    viewModel: AuthViewModel = viewModel()
) {
    var step by remember { mutableStateOf(RecoveryStep.EMAIL) }
    var email by remember { mutableStateOf("") }
    var generatedCode by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showCodePopup by remember { mutableStateOf(false) }
    var showInvalidCodePopup by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    // Ocultar automáticamente el popup con el código después de 2 segundos
    LaunchedEffect(showCodePopup) {
        if (showCodePopup) {
            delay(2000)
            showCodePopup = false
        }
    }

    fun sendVerificationCode() {
        viewModel.findUserByEmail(email) { exists, error ->
            if (!exists) {
                errorMessage = error
            } else {
                errorMessage = null
                generatedCode = (0..9999).random().toString().padStart(4, '0')
                codeInput = ""
                step = RecoveryStep.VERIFY_CODE
                showCodePopup = true
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                TripFlowLogoHeader(modifier = Modifier.align(Alignment.Center))
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = when (step) {
                    RecoveryStep.EMAIL -> "Recuperar contraseña"
                    RecoveryStep.VERIFY_CODE -> "Verificar código"
                    RecoveryStep.RESET_PASSWORD -> "Nueva contraseña"
                },
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when (step) {
                    RecoveryStep.EMAIL -> "Ingresa tu correo electrónico registrado para recibir un código de verificación."
                    RecoveryStep.VERIFY_CODE -> "Digita el código de 4 dígitos que apareció en pantalla para validar tu identidad."
                    RecoveryStep.RESET_PASSWORD -> "Ingresa tu nueva contraseña y confírmala para restablecer el acceso."
                },
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            when (step) {
                RecoveryStep.EMAIL -> {
                    TripFlowTextField(
                        label = "Correo electrónico",
                        value = email,
                        onValueChange = {
                            email = it
                            errorMessage = null
                        },
                        placeholder = "nombre@correo.com",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        )
                    )

                    errorMessage?.let { error ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = error,
                            color = DestructiveRed,
                            fontSize = 13.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    TripFlowPrimaryButton(
                        text = "Enviar código de verificación",
                        onClick = { sendVerificationCode() }
                    )
                }

                RecoveryStep.VERIFY_CODE -> {
                    TripFlowTextField(
                        label = "Código de verificación",
                        value = codeInput,
                        onValueChange = { input ->
                            if (input.length <= 4 && input.all { it.isDigit() }) {
                                codeInput = input
                                errorMessage = null
                            }
                        },
                        placeholder = "0000",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        TextButton(onClick = { sendVerificationCode() }) {
                            Text(
                                text = "Reenviar código",
                                color = BrandPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TripFlowPrimaryButton(
                        text = "Confirmar código",
                        onClick = {
                            if (codeInput.trim() == generatedCode && generatedCode.isNotEmpty()) {
                                errorMessage = null
                                step = RecoveryStep.RESET_PASSWORD
                            } else {
                                showInvalidCodePopup = true
                            }
                        }
                    )
                }

                RecoveryStep.RESET_PASSWORD -> {
                    TripFlowPasswordField(
                        label = "Nueva contraseña",
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            errorMessage = null
                        },
                        placeholder = "Mínimo 8 caracteres, letra y número",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    TripFlowPasswordField(
                        label = "Confirmar contraseña",
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMessage = null
                        },
                        placeholder = "Repite tu nueva contraseña",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        )
                    )

                    errorMessage?.let { error ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = error,
                            color = DestructiveRed,
                            fontSize = 13.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    TripFlowPrimaryButton(
                        text = "Restablecer contraseña",
                        onClick = {
                            viewModel.resetPasswordByEmail(
                                email = email,
                                newPassword = newPassword,
                                confirmPassword = confirmPassword
                            ) { success, message ->
                                if (success) {
                                    showSuccessDialog = true
                                } else {
                                    errorMessage = message
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    // Popup temporal (2 segundos) mostrando el código aleatorio generado
    if (showCodePopup) {
        AlertDialog(
            onDismissRequest = { showCodePopup = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(16.dp),
            icon = {
                Icon(
                    imageVector = Icons.Default.MarkEmailRead,
                    contentDescription = null,
                    tint = BrandPrimary,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    text = "Código de verificación",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Usa este código para validar tu identidad:",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .background(BrandLight, RoundedCornerShape(12.dp))
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = generatedCode,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 6.sp,
                            color = BrandPrimary
                        )
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Notificación emergente cuando el código ingresado no coincide
    if (showInvalidCodePopup) {
        AlertDialog(
            onDismissRequest = { showInvalidCodePopup = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(16.dp),
            icon = {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = DestructiveRed,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    text = "Código incorrecto",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "El código ingresado no corresponde al código de verificación generado. Verifica e inténtalo nuevamente.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = { showInvalidCodePopup = false },
                    colors = ButtonDefaults.buttonColors(containerColor = DestructiveRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Entendido", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Diálogo de confirmación final de restablecimiento de contraseña
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                onNavigateBack()
            },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(16.dp),
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = BrandPrimary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "¡Contraseña restablecida!",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Tu contraseña se actualizó correctamente. Ya puedes iniciar sesión con tu nueva contraseña.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Ir a Iniciar Sesión", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
