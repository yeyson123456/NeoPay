package com.example.neopay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AccesoScreen(
    viewModel: AppViewModel,
    onUsuarioExiste: () -> Unit,
    onUsuarioNuevo: () -> Unit
) {
    var numeroTelefono by remember { mutableStateOf("") }
    var isChecking by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D0D0D), Color(0xFF1A1A1A), Color(0xFF2D2D2D))
                )
            )
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Logo
        Icon(
            imageVector = Icons.Default.Phone,
            contentDescription = null,
            tint = Color(0xFFD4AF37),
            modifier = Modifier.size(80.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "Bienvenido a NeoPlay",
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            color = Color.White
        )

        Text(
            "Tu billetera digital del futuro",
            fontSize = 16.sp,
            color = Color(0xFFD4AF37),
            fontWeight = FontWeight.Light
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Campo de teléfono
        OutlinedTextField(
            value = numeroTelefono,
            onValueChange = {
                if (it.length <= 9 && it.all { char -> char.isDigit() }) {
                    numeroTelefono = it
                }
            },
            label = { Text("Número de celular", color = Color.Gray) },
            placeholder = { Text("912345678", color = Color.DarkGray) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            leadingIcon = {
                Icon(Icons.Default.Phone, null, tint = Color(0xFFD4AF37))
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFFD4AF37),
                unfocusedBorderColor = Color.Gray,
                cursorColor = Color(0xFFD4AF37)
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Botón de continuar
        Button(
            onClick = {
                if (numeroTelefono.length == 9) {
                    isChecking = true
                    viewModel.verificarUsuarioExistente(numeroTelefono) { existe ->
                        isChecking = false
                        if (existe) {
                            onUsuarioExiste()
                        } else {
                            onUsuarioNuevo()
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFD4AF37),
                disabledContainerColor = Color.Gray.copy(alpha = 0.3f)
            ),
            enabled = numeroTelefono.length == 9 && !isChecking
        ) {
            if (isChecking) {
                CircularProgressIndicator(
                    color = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Text(
                    "CONTINUAR",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "Ingresa tu número de celular para continuar",
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}