package com.example.neopay

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun NeoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyType: KeyboardType = KeyboardType.Text,
    placeholder: String = "",
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = Color.DarkGray) },
        modifier = modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyType),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Color(0xFFD4AF37),
            unfocusedBorderColor = Color.Gray.copy(alpha = 0.5f),
            focusedLabelColor = Color(0xFFD4AF37),
            unfocusedLabelColor = Color.Gray
        )
    )
}

@Composable
fun NeoSecureField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Color(0xFFD4AF37),
            unfocusedBorderColor = Color.Gray.copy(alpha = 0.5f),
            focusedLabelColor = Color(0xFFD4AF37),
            unfocusedLabelColor = Color.Gray
        )
    )
}

@Composable
fun MovimientoItem(movimiento: Movimiento) {
    // CORRECCIÓN: Tu modelo usa Date, no String
    val dateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale("es", "PE"))
    val esIngreso = movimiento.tipo == TipoMovimiento.INGRESO

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(12.dp),
            color = if (esIngreso) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    if (esIngreso) "↙️" else "↗️",
                    fontSize = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                movimiento.concepto,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.White
            )
            // CORRECCIÓN: Convertir Date a String
            Text(
                dateFormat.format(movimiento.fecha),
                fontSize = 12.sp,
                color = Color.Gray
            )
            // Mostrar mensaje si existe
            if (movimiento.mensaje.isNotEmpty()) {
                Text(
                    movimiento.mensaje,
                    fontSize = 11.sp,
                    color = Color.Gray,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                "${if (esIngreso) "+" else "-"} S/ ${String.format("%.2f", movimiento.monto)}",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = if (esIngreso) Color(0xFF2E7D32) else Color(0xFFC62828)
            )
            // Mostrar categoría
            Text(
                movimiento.categoria.name,
                fontSize = 10.sp,
                color = Color.Gray
            )
        }
    }
    HorizontalDivider(color = Color.Gray.copy(alpha = 0.2f))
}

@Composable
fun ContactoItem(contacto: Contacto) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = Color(0xFFD4AF37)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    contacto.inicial,
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    contacto.nombre,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
                if (contacto.esFavorito) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("⭐", fontSize = 12.sp)
                }
            }
            Text(contacto.telefono, fontSize = 13.sp, color = Color.Gray)
        }

        IconButton(onClick = { /* Acción rápida de envío */ }) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = null,
                tint = Color(0xFFD4AF37)
            )
        }
    }
    HorizontalDivider(color = Color.Gray.copy(alpha = 0.2f))
}

@Composable
fun NumericKeyboard(
    onNumberClick: (String) -> Unit,
    onDeleteClick: () -> Unit
) {
    val buttons = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "0", "DEL")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        buttons.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { button ->
                    Button(
                        onClick = {
                            if (button == "DEL") onDeleteClick()
                            else onNumberClick(button)
                        },
                        modifier = Modifier
                            .height(65.dp)
                            .weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF222222)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            button,
                            fontSize = 20.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}