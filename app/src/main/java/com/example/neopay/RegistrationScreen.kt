package com.example.neopay

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationScreen(viewModel: AppViewModel, onRegistrationComplete: () -> Unit) {
    var step by remember { mutableStateOf(1) }

    // Estados de campos
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var dni by remember { mutableStateOf("") }
    var nombres by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var fechaNac by remember { mutableStateOf("Fecha de Nacimiento") }
    var pin by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }

    // Control de calendario
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    // Validaciones
    val isStep1Valid = phone.length == 9 && email.contains("@") && email.contains(".")
    val isStep2Valid = nombres.isNotBlank() && apellidos.isNotBlank() && fechaNac.contains("/")
    val isStep3Valid = dni.length == 8 && pin.length == 6 && pin == pinConfirm

    // Diálogo de calendario
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            val formatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                            fechaNac = formatter.format(java.util.Date(it))
                        }
                        showDatePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37))
                ) {
                    Text("CONFIRMAR", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("CANCELAR", color = Color.Gray)
                }
            },
            colors = DatePickerDefaults.colors(containerColor = Color(0xFF1A1A1A))
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContainerColor = Color(0xFFD4AF37),
                    selectedDayContentColor = Color.Black,
                    todayContentColor = Color(0xFFD4AF37)
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0D0D0D), Color(0xFF2D2D2D))))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        // Header
        Icon(
            imageVector = Icons.Default.AccountBalanceWallet,
            contentDescription = null,
            tint = Color(0xFFD4AF37),
            modifier = Modifier.size(56.dp)
        )

        Text("Crear Cuenta NeoPlay", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("PASO $step DE 3", color = Color(0xFFD4AF37), fontSize = 12.sp, letterSpacing = 2.sp)

        Spacer(modifier = Modifier.height(16.dp))

        // Indicador de progreso
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { i ->
                Box(
                    modifier = Modifier
                        .size(if (step == i + 1) 32.dp else 10.dp, 8.dp)
                        .background(
                            if (step >= i + 1) Color(0xFFD4AF37) else Color.Gray,
                            CircleShape
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Contenido dinámico
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when (step) {
                    1 -> {
                        Text("Información de Contacto", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        NeoTextField(phone, { if (it.length <= 9) phone = it }, "Número de Celular", androidx.compose.ui.text.input.KeyboardType.Phone)
                        NeoTextField(email, { email = it }, "Correo Electrónico", androidx.compose.ui.text.input.KeyboardType.Email)
                    }
                    2 -> {
                        Text("Datos Personales", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        NeoTextField(nombres, { nombres = it }, "Nombres Completos")
                        NeoTextField(apellidos, { apellidos = it }, "Apellidos Completos")

                        Surface(
                            onClick = { showDatePicker = true },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (fechaNac.contains("/")) Color(0xFFD4AF37) else Color.Gray
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(fechaNac, color = if (fechaNac.contains("/")) Color.White else Color.Gray)
                                Icon(Icons.Default.DateRange, null, tint = Color(0xFFD4AF37))
                            }
                        }
                    }
                    3 -> {
                        Text("Seguridad", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        NeoTextField(dni, { if (it.length <= 8) dni = it }, "Número de DNI", androidx.compose.ui.text.input.KeyboardType.Number)
                        NeoSecureField(pin, { if (it.length <= 6) pin = it }, "PIN de 6 dígitos")
                        NeoSecureField(pinConfirm, { if (it.length <= 6) pinConfirm = it }, "Confirmar PIN")

                        if (pin.isNotEmpty() && pinConfirm.isNotEmpty() && pin != pinConfirm) {
                            Text("Los PINs no coinciden", color = Color(0xFFFF6B6B), fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Botones
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (step > 1) {
                        IconButton(
                            onClick = { step-- },
                            modifier = Modifier.size(56.dp).background(Color.White.copy(0.1f), RoundedCornerShape(16.dp))
                        ) {
                            Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                        }
                    }

                    Button(
                        onClick = {
                            if (step < 3) {
                                step++
                            } else {
                                viewModel.completarRegistro(phone, email, dni, nombres, apellidos, fechaNac, pin)
                                onRegistrationComplete()
                            }
                        },
                        enabled = when (step) {
                            1 -> isStep1Valid
                            2 -> isStep2Valid
                            else -> isStep3Valid
                        },
                        modifier = Modifier.weight(1f).height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD4AF37),
                            disabledContainerColor = Color.Gray.copy(0.3f)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            if (step < 3) "CONTINUAR" else "CREAR CUENTA",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}