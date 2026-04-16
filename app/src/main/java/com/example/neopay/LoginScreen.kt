package com.example.neopay

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoginScreen(viewModel: AppViewModel, onLoginSuccess: () -> Unit) {
    var pinInput by remember { mutableStateOf("") }
    var errorVisible by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Estados para recuperación de PIN
    var stepForgot by remember { mutableStateOf(1) }
    var dniVerify by remember { mutableStateOf("") }
    var emailVerify by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = Color(0xFFD4AF37),
            modifier = Modifier.size(72.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text("Bienvenido", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)

        // Verificación de seguridad para el nombre
        val nombreUsuario = viewModel.nombres.ifEmpty { "Cargando perfil..." }
        Text(
            text = nombreUsuario,
            color = if (viewModel.nombres.isEmpty()) Color.DarkGray else Color(0xFFD4AF37),
            fontSize = 20.sp
        )

        Text("Ingresa tu PIN de seguridad", color = Color.Gray, fontSize = 14.sp)

        Spacer(modifier = Modifier.height(48.dp))

        // Visualización de puntos del PIN
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(6) { i ->
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(
                            if (pinInput.length > i) Color(0xFFD4AF37) else Color.DarkGray,
                            CircleShape
                        )
                )
            }
        }

        if (errorVisible) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("PIN incorrecto. Inténtalo de nuevo.", color = Color(0xFFFF6B6B), fontSize = 14.sp)
        }

        Spacer(modifier = Modifier.height(56.dp))

        val buttons = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "DEL")

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            buttons.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    row.forEach { digit ->
                        if (digit.isEmpty()) {
                            Spacer(modifier = Modifier.size(75.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(75.dp)
                                    .background(Color(0xFF1A1A1A), CircleShape)
                                    .clickable {
                                        if (digit == "DEL") {
                                            if (pinInput.isNotEmpty()) {
                                                pinInput = pinInput.dropLast(1)
                                                errorVisible = false
                                            }
                                        } else if (pinInput.length < 6) {
                                            pinInput += digit

                                            if (pinInput.length == 6) {
                                                // VALIDACIÓN CON PROTECCIÓN
                                                try {
                                                    if (viewModel.validarPin(pinInput)) {
                                                        errorVisible = false
                                                        // Intentamos cargar historial, si falla no detiene la app
                                                        try {
                                                            viewModel.cargarHistorialDePorVida()
                                                        } catch (e: Exception) {
                                                            println("Error cargando historial: ${e.message}")
                                                        }

                                                        // Acción de éxito
                                                        onLoginSuccess()
                                                    } else {
                                                        errorVisible = true
                                                        pinInput = ""
                                                    }
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Error al validar: ${e.message}", Toast.LENGTH_LONG).show()
                                                    pinInput = ""
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = digit,
                                    color = Color.White,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        TextButton(onClick = {
            showForgotDialog = true
            stepForgot = 1
        }) {
            Text(
                "¿Olvidaste tu PIN?",
                color = Color(0xFFD4AF37),
                textDecoration = TextDecoration.Underline
            )
        }
    }

    // DIÁLOGO DE RECUPERACIÓN
    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = Color(0xFF1A1A1A),
            title = { Text("Recuperar PIN", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (stepForgot == 1) {
                        Text("Verifica tu identidad", color = Color.Gray)
                        NeoTextField(
                            value = dniVerify,
                            onValueChange = { if (it.length <= 8) dniVerify = it },
                            label = "DNI",
                            keyType = androidx.compose.ui.text.input.KeyboardType.Number
                        )
                        NeoTextField(
                            value = emailVerify,
                            onValueChange = { emailVerify = it },
                            label = "Email",
                            keyType = androidx.compose.ui.text.input.KeyboardType.Email
                        )
                    } else {
                        Text("Nuevo PIN de 6 dígitos", color = Color(0xFFD4AF37))
                        NeoSecureField(
                            value = newPin,
                            onValueChange = { if (it.length <= 6) newPin = it },
                            label = "Nuevo PIN"
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val dniDb = viewModel.dni?.trim() ?: ""
                        val emailDb = viewModel.email?.trim() ?: ""

                        if (stepForgot == 1) {
                            if (dniDb.isNotEmpty() &&
                                dniVerify.trim() == dniDb &&
                                emailVerify.trim().equals(emailDb, ignoreCase = true)) {
                                stepForgot = 2
                            } else {
                                val msg = if (dniDb.isEmpty()) "Sincronizando con servidor..." else "Datos incorrectos"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            if (newPin.length == 6) {
                                viewModel.resetearPin(newPin)
                                showForgotDialog = false
                                Toast.makeText(context, "PIN actualizado con éxito", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37))
                ) {
                    Text(if (stepForgot == 1) "VERIFICAR" else "ACTUALIZAR", color = Color.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("CANCELAR", color = Color.Gray)
                }
            }
        )
    }
}