package com.example.neopay

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@Composable
fun TransferPanel(viewModel: AppViewModel, onDismiss: () -> Unit) {
    var step by remember { mutableStateOf(1) }
    var numeroDestino by remember { mutableStateOf("") }
    var nombreDestino by remember { mutableStateOf("") }
    var montoInput by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }

    // CORRECCIÓN 1: Usar ResultadoTransaccion con tipo explícito nullable
    var resultado by remember { mutableStateOf<ResultadoTransaccion?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        when (step) {
                            1 -> "Enviar Dinero"
                            2 -> "Ingresa el Monto"
                            else -> "Comprobante"
                        },
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, null, tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                when (step) {
                    1 -> {
                        // Paso 1: Buscar contacto
                        NeoTextField(
                            value = numeroDestino,
                            onValueChange = {
                                if (it.length <= 9) {
                                    numeroDestino = it
                                    if (it.length == 9) {
                                        viewModel.buscarDestinatario(it)
                                        nombreDestino = viewModel.nombreDestinatarioFound
                                    } else {
                                        nombreDestino = ""
                                    }
                                }
                            },
                            label = "Número de Celular",
                            keyType = KeyboardType.Phone
                        )

                        if (viewModel.nombreDestinatarioFound.isNotEmpty() && numeroDestino.length == 9) {
                            Spacer(modifier = Modifier.height(16.dp))

                            if (viewModel.usuarioEncontrado) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color(0xFFD4AF37).copy(0.1f)
                                    ),
                                    border = BorderStroke(1.dp, Color(0xFFD4AF37))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(40.dp),
                                            shape = CircleShape,
                                            color = Color(0xFFD4AF37)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    viewModel.nombreDestinatarioFound.take(1).uppercase(),
                                                    color = Color.Black,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                viewModel.nombreDestinatarioFound,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(numeroDestino, color = Color.Gray, fontSize = 12.sp)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                Button(
                                    onClick = { step = 2 },
                                    modifier = Modifier.fillMaxWidth().height(56.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("CONTINUAR", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                // Mostrar error si usuario no encontrado
                                Text(
                                    viewModel.nombreDestinatarioFound,
                                    color = Color(0xFFFF6B6B),
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }

                    2 -> {
                        // Paso 2: Ingresar monto
                        Text("Enviando a ${viewModel.nombreDestinatarioFound}", color = Color(0xFFD4AF37), fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "S/ ${if (montoInput.isEmpty()) "0.00" else montoInput}",
                            color = Color.White,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Black
                        )

                        Text(
                            "Disponible: S/ ${String.format("%.2f", viewModel.saldoPrincipal)}",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        NeoTextField(
                            value = mensaje,
                            onValueChange = { if (it.length <= 50) mensaje = it },
                            label = "Mensaje (opcional)",
                            keyType = KeyboardType.Text
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        NumericKeyboard(
                            onNumberClick = {
                                if (montoInput.length < 8) montoInput += it
                            },
                            onDeleteClick = {
                                if (montoInput.isNotEmpty()) montoInput = montoInput.dropLast(1)
                            }
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = {
                                val monto = montoInput.toDoubleOrNull() ?: 0.0

                                // --- CORRECCIÓN DEFINITIVA: Lanzar corrutina ---
                                scope.launch {
                                    val result = viewModel.realizarTransferencia(
                                        numeroDestino = numeroDestino,
                                        nombreDestino = viewModel.nombreDestinatarioFound,
                                        monto = monto,
                                        mensaje = mensaje
                                    )

                                    if (result.exitoso) {
                                        resultado = result
                                        step = 3
                                    } else {
                                        Toast.makeText(context, result.mensaje, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            enabled = (montoInput.toDoubleOrNull() ?: 0.0) > 0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD4AF37),
                                disabledContainerColor = Color.Gray
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("CONFIRMAR ENVÍO", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }

                    3 -> {
                        // Paso 3: Comprobante
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF51CF66),
                                modifier = Modifier.size(80.dp)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                "¡Transferencia Exitosa!",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Comprobante de Transferencia", fontSize = 12.sp, color = Color.Gray)

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        "S/ ${String.format("%.2f", resultado?.movimiento?.monto ?: montoInput.toDoubleOrNull() ?: 0.0)}",
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.Black
                                    )

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Para:", color = Color.Gray)
                                        Text(
                                            viewModel.nombreDestinatarioFound,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Celular:", color = Color.Gray)
                                        Text(numeroDestino, color = Color.Black)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Código:", color = Color.Gray)
                                        Text(
                                            resultado?.codigoOperacion ?: "OP-${UUID.randomUUID().toString().take(6).uppercase()}",
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFD4AF37)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Fecha:", color = Color.Gray)
                                        Text(
                                            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                                                .format(Date()),
                                            fontSize = 12.sp,
                                            color = Color.Black
                                        )
                                    }

                                    if (mensaje.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            "\"$mensaje\"",
                                            fontSize = 12.sp,
                                            color = Color.DarkGray,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Button(
                                onClick = {
                                    // Resetear estados
                                    step = 1
                                    numeroDestino = ""
                                    nombreDestino = ""
                                    montoInput = ""
                                    mensaje = ""
                                    resultado = null
                                    viewModel.nombreDestinatarioFound = ""
                                    viewModel.usuarioEncontrado = false
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("FINALIZAR", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}