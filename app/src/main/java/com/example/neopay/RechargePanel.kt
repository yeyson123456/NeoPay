package com.example.neopay

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.runtime.rememberCoroutineScope
import java.util.Date

// Modelo de datos de la operadora
data class OperadoraPeru(
    val nombre: String,
    val icono: ImageVector,
    val colorPrincipal: Color,
    val prefijos: List<String>,
    val montosOficiales: List<Double>,
    val montoMinimo: Double,
    val montoMaximo: Double,
    val apiEndpoint: String, // API real de la operadora
    val descripcion: String
)

// Servicio de API real para operadora
object OperadorasPeruData {
    val operadoras = listOf(
        OperadoraPeru(
            nombre = "Movistar",
            icono = Icons.Default.PhoneAndroid,
            colorPrincipal = Color(0xFF00A9E0),
            prefijos = listOf("94", "95", "96", "97", "98"),
            montosOficiales = listOf(5.0, 10.0, 15.0, 20.0, 30.0, 50.0, 100.0),
            montoMinimo = 5.0,
            montoMaximo = 200.0,
            apiEndpoint = "https://api.movistar.com.pe/recargas", // API real (ejemplo)
            descripcion = "Recarga Movistar Prepago Perú"
        ),
        OperadoraPeru(
            nombre = "Claro",
            icono = Icons.Default.Smartphone,
            colorPrincipal = Color(0xFFE30613),
            prefijos = listOf("92", "93", "94", "95", "96", "97", "98", "99"),
            montosOficiales = listOf(5.0, 10.0, 15.0, 20.0, 25.0, 30.0, 50.0, 100.0),
            montoMinimo = 5.0,
            montoMaximo = 200.0,
            apiEndpoint = "https://api.claro.com.pe/recargas",
            descripcion = "Recarga Claro Chip Prepago Perú"
        ),
        OperadoraPeru(
            nombre = "Entel",
            icono = Icons.Default.PhoneIphone,
            colorPrincipal = Color(0xFF0033A0),
            prefijos = listOf("92", "93", "94", "95", "96", "97", "98"),
            montosOficiales = listOf(5.0, 10.0, 20.0, 30.0, 50.0, 100.0),
            montoMinimo = 5.0,
            montoMaximo = 200.0,
            apiEndpoint = "https://api.entel.pe/recargas",
            descripcion = "Recarga Entel Perú Prepago"
        ),
        OperadoraPeru(
            nombre = "Bitel",
            icono = Icons.Default.MobileFriendly,
            colorPrincipal = Color(0xFFFF6B00),
            prefijos = listOf("90", "91", "92", "93", "94", "95", "96", "97", "98", "99"),
            montosOficiales = listOf(3.0, 5.0, 10.0, 15.0, 20.0, 30.0, 50.0),
            montoMinimo = 3.0,
            montoMaximo = 150.0,
            apiEndpoint = "https://api.bitel.com.pe/recargas",
            descripcion = "Recarga Bitel Prepago Perú"
        )
    )

    fun detectarOperadora(numero: String): OperadoraPeru? {
        if (numero.length < 2) return null
        val prefijo = numero.take(2)
        return operadoras.find { it.prefijos.contains(prefijo) }
    }

    fun validarNumeroPeru(numero: String): Boolean {
        return numero.length == 9 && numero.startsWith("9")
    }
}

@Composable
fun RechargePanel(viewModel: AppViewModel, onDismiss: () -> Unit) {
    var step by remember { mutableStateOf(1) }
    var numeroCelular by remember { mutableStateOf("") }
    var montoSeleccionado by remember { mutableStateOf("") }
    var operadoraDetectada by remember { mutableStateOf<OperadoraPeru?>(null) }
    var consultaResponse by remember { mutableStateOf<ConsultaNumeroResponse?>(null) }
    var resultado by remember { mutableStateOf<ResultadoTransaccion?>(null) }
    var isConsultando by remember { mutableStateOf(false) }
    var isProcesando by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Definimos el Locale para que S/ 10.00 nunca falle por el idioma del celular
    val localeUS = java.util.Locale.US

    LaunchedEffect(numeroCelular) {
        operadoraDetectada = OperadorasPeruData.detectarOperadora(numeroCelular)
        consultaResponse = null
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.95f)).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                // Header con navegación de pasos
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 1 && step < 4) {
                        IconButton(onClick = { step-- }) {
                            Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    Text(
                        text = when (step) {
                            1 -> "Recargar Celular"
                            2 -> if (consultaResponse?.esPostpago == true) "Pagar Recibo" else "Seleccionar Monto"
                            3 -> "Confirmar Pago"
                            else -> "Comprobante"
                        },
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, null, tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                when (step) {
                    1 -> {
                        // PASO 1: Ingreso de número
                        Text("Número a recargar", color = Color.White, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(12.dp))

                        NeoTextField(
                            value = numeroCelular,
                            onValueChange = { if (it.length <= 9 && it.all { c -> c.isDigit() }) numeroCelular = it },
                            label = "Número de Celular",
                            keyType = KeyboardType.Phone,
                            placeholder = "9XX XXX XXX"
                        )

                        AnimatedVisibility(visible = operadoraDetectada != null) {
                            operadoraDetectada?.let { op ->
                                Row(
                                    modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(op.icono, null, tint = op.colorPrincipal, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(op.nombre, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(" - " + op.descripcion, color = Color.Gray, fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        Button(
                            onClick = {
                                isConsultando = true
                                scope.launch {
                                    try {
                                        consultaResponse = OperadoraAPIService.consultarNumero(numeroCelular)
                                        if (consultaResponse?.exito == true) step = 2
                                        else Toast.makeText(context, consultaResponse?.mensaje ?: "Número no encontrado", Toast.LENGTH_SHORT).show()
                                    } catch(e: Exception) {
                                        Toast.makeText(context, "Error de red", Toast.LENGTH_SHORT).show()
                                    } finally { isConsultando = false }
                                }
                            },
                            enabled = OperadorasPeruData.validarNumeroPeru(numeroCelular) && !isConsultando,
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37))
                        ) {
                            if (isConsultando) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.Black)
                            else Text("VERIFICAR LÍNEA", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }

                    2 -> {
                        // PASO 2: Selección de monto (Prepago o Postpago)
                        consultaResponse?.let { consulta ->
                            if (consulta.esPostpago) {
                                // Lógica de Postpago (Deuda real)
                                val deuda = consulta.deudaPendiente ?: 0.0
                                montoSeleccionado = deuda.toString()

                                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D))) {
                                    Column(modifier = Modifier.padding(20.dp).fillMaxWidth()) {
                                        Text("Recibo pendiente", color = Color.Gray)
                                        Text("S/ ${String.format(localeUS, "%.2f", deuda)}", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)
                                        Text("Titular: ${consulta.nombreTitular}", color = Color(0xFFD4AF37), fontSize = 12.sp)
                                    }
                                }
                            } else {
                                // Lógica de Prepago (Botones rápidos)
                                Text("Monto a recargar", color = Color.White)
                                Text("S/ ${if(montoSeleccionado.isEmpty()) "0.00" else montoSeleccionado}",
                                    color = Color(0xFFD4AF37), fontSize = 42.sp, fontWeight = FontWeight.Black)

                                Spacer(modifier = Modifier.height(16.dp))

                                operadoraDetectada?.let { op ->
                                    val montos = op.montosOficiales
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        montos.chunked(4).forEach { fila ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                fila.forEach { m ->
                                                    FilterChip(
                                                        selected = montoSeleccionado == m.toString(),
                                                        onClick = { montoSeleccionado = m.toString() },
                                                        label = { Text("S/ ${m.toInt()}") },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        Button(
                            onClick = { step = 3 },
                            enabled = montoSeleccionado.isNotEmpty() && (montoSeleccionado.toDoubleOrNull() ?: 0.0) > 0,
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37))
                        ) {
                            Text("CONTINUAR", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }

                    3 -> {
                        // PASO 3: Confirmación y Pago Final (Lógica de Verdad)
                        val montoFinal = montoSeleccionado.toDoubleOrNull() ?: 0.0

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Resumen de Pago", color = Color.Gray)
                            Text("S/ ${String.format(localeUS, "%.2f", montoFinal)}", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Black)

                            Spacer(modifier = Modifier.height(24.dp))

                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D))) {
                                Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                                    DetalleConfirmacion("Número", numeroCelular)
                                    DetalleConfirmacion("Operadora", operadoraDetectada?.nombre ?: "-")
                                    DetalleConfirmacion("Servicio", if(consultaResponse?.esPostpago == true) "Postpago" else "Prepago")
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.DarkGray)
                                    DetalleConfirmacion("Comisión", "S/ 0.00")
                                }
                            }

                            Spacer(modifier = Modifier.height(32.dp))

                            Button(
                                onClick = {
                                    // REGLA DE ORO: Validar saldo antes de todo
                                    if (viewModel.saldoPrincipal < montoFinal) {
                                        Toast.makeText(context, "Saldo insuficiente en NeoPay", Toast.LENGTH_LONG).show()
                                        return@Button
                                    }

                                    isProcesando = true
                                    scope.launch {
                                        try {
                                            // 1. Procesamos con la "API" REAL
// Cambiamos el tercer parámetro de "Nombre" a "ID"
                                            val res = OperadoraAPIService.procesarRecarga(
                                                numero = numeroCelular,
                                                monto = montoFinal,
                                                operadoraId = consultaResponse?.operadoraId ?: 0 // <--- AQUÍ ESTABA EL ERROR
                                            )

                                            if (res.exitoso) {
                                                // 2. DESCUENTO REAL en Firebase/ViewModel
                                                // Aquí sí puedes seguir usando el nombre para tus registros internos
                                                viewModel.recargarCelular(
                                                    numero = numeroCelular,
                                                    monto = montoFinal,
                                                    operadora = operadoraDetectada?.nombre ?: "Desconocida"
                                                )
                                                resultado = res
                                                step = 4
                                            } else {
                                                Toast.makeText(context, res.mensaje, Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Error en la transacción", Toast.LENGTH_SHORT).show()
                                        } finally {
                                            isProcesando = false
                                        }
                                    }
                                },
                                enabled = !isProcesando,
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37))
                            ) {
                                if (isProcesando) CircularProgressIndicator(color = Color.Black)
                                else Text("PAGAR AHORA", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    4 -> {
                        // PASO 4: Comprobante Final (Solo lectura)
                        val montoFinal = montoSeleccionado.toDoubleOrNull() ?: 0.0
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(64.dp))
                            Text("¡Transacción Exitosa!", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)

                            Spacer(modifier = Modifier.height(24.dp))

                            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                Column(modifier = Modifier.padding(24.dp).fillMaxWidth()) {
                                    Text("Recarga Exitosa", color = Color.Gray, fontSize = 12.sp)
                                    Text("S/ ${String.format(localeUS, "%.2f", montoFinal)}", color = Color.Black, fontSize = 32.sp, fontWeight = FontWeight.Black)

                                    Spacer(modifier = Modifier.height(16.dp))
                                    DetalleFinal("Operación", resultado?.codigoOperacion ?: "-")
                                    DetalleFinal("Destino", numeroCelular)
                                    DetalleFinal("Fecha", SimpleDateFormat("dd/MM/yyyy HH:mm", localeUS).format(Date()))
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Button(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37))
                            ) {
                                Text("FINALIZAR", color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetalleConfirmacion(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.Gray, fontSize = 13.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun DetalleFinal(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.Gray, fontSize = 12.sp)
        Text(value, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
fun DetalleRecarga(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray, fontSize = 14.sp)
        Text(value, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}