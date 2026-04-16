package com.example.neopay


import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.QrCode
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberCoroutineScope // Para el val scope
import kotlinx.coroutines.launch                    // Para el scope.launch
import androidx.compose.material.icons.filled.QrCodeScanner // Para el icono de escáner
import androidx.compose.material.icons.filled.QrCode        // Para el icono de QR
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image // Asegúrate de tener esta para dibujar el QR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: AppViewModel,
    onLogout: () -> Unit,
    onOpenScanner: () -> Unit, // Acción para abrir la cámara (botón flotante)
    onOpenQr: () -> Unit       // Acción para ampliar el QR si se toca
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showTransferPanel by remember { mutableStateOf(false) }
    var showServicesPanel by remember { mutableStateOf(false) }
    var showLoansPanel by remember { mutableStateOf(false) }
    var showRechargePanel by remember { mutableStateOf(false) }

    // Scaffold nos permite manejar el botón flotante (FAB) y el contenido
    Scaffold(
        floatingActionButton = {
            // BOTÓN DE ESCANEO (Igual que Yape)
            FloatingActionButton(
                onClick = onOpenScanner,
                containerColor = Color(0xFFD4AF37), // Dorado NeoPay
                contentColor = Color.Black,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = "Escanear QR"
                )
            }
        },
        floatingActionButtonPosition = FabPosition.Center
    ) { paddingValues ->

        Box(modifier = modifier
            .fillMaxSize()
            .padding(paddingValues)) {

            // Usamos un LazyColumn o un Column con verticalScroll para que no se corte el contenido
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF5F7FA))
                    .verticalScroll(rememberScrollState())
            ) {
                DashboardHeader(viewModel, onLogout)
                SaldoCard(viewModel)

                Spacer(modifier = Modifier.height(20.dp))

                // --- SECCIÓN MI QR INTEGRADA (Como Yape) ---
                Text(
                    text = "Recibir pagos con QR",
                    modifier = Modifier.padding(horizontal = 24.dp),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                        .clickable { onOpenQr() },
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Accedemos directamente al bitmap que ya cargamos en el login
                        val qrBitmap = viewModel.qrCodeBitmap.value

                        if (qrBitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Mi QR NeoPay",
                                modifier = Modifier.size(160.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Toca para ampliar", fontSize = 12.sp, color = Color.LightGray)
                        } else {
                            // Si por algún motivo es nulo, mostramos carga
                            Box(modifier = Modifier.size(160.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Color(0xFFD4AF37))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                QuickActionsRow(
                    onTransferClick = { showTransferPanel = true },
                    onServicesClick = { showServicesPanel = true },
                    onLoansClick = { showLoansPanel = true },
                    onRechargeClick = { showRechargePanel = true }
                )

                Spacer(modifier = Modifier.height(24.dp))

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = Color(0xFFD4AF37)
                ) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Movimientos") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Contactos") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Estadísticas") })
                }

                when (selectedTab) {
                    0 -> MovimientosTab(viewModel)
                    1 -> ContactosTab(viewModel)
                    2 -> EstadisticasTab(viewModel)
                }

                // Espacio extra al final para que el botón flotante no tape el último movimiento
                Spacer(modifier = Modifier.height(80.dp))
            }

            // PANELES SUPERPUESTOS (Modales)
            if (showTransferPanel) {
                TransferPanelInterno(viewModel) { showTransferPanel = false }
            }
            if (showServicesPanel) {
                ServicesPanel(viewModel) { showServicesPanel = false }
            }
            if (showLoansPanel) {
                LoansPanelInterno(viewModel) { showLoansPanel = false }
            }
            if (showRechargePanel) {
                RechargePanel(viewModel) { showRechargePanel = false }
            }
        }
    }
}

@Composable
fun ContactosTab(viewModel: AppViewModel) {
    // 1. Obtenemos la lista de forma segura (si es nula, usamos una lista vacía)
    val listaContactos = viewModel.contactosFrecuentes ?: emptyList()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        // 2. Validamos si la lista tiene datos antes de intentar dibujarla
        if (listaContactos.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No tienes contactos frecuentes aún",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        } else {
            // 3. Dibujamos la lista solo si hay elementos
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "Contactos Frecuentes",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Usamos items para iterar la lista de contactos
                items(listaContactos) { contacto ->
                    // Validación lógica simple (sin try-catch prohibido)
                    if (contacto != null) {
                        ContactoItem(contacto)
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            thickness = 0.5.dp,
                            color = Color.LightGray.copy(alpha = 0.3f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardHeader(viewModel: AppViewModel, onLogout: () -> Unit) {
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Color(0xFF1A1A1A), Color(0xFF2D2D2D))))
            .padding(24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("Hola,", fontSize = 14.sp, color = Color.Gray)
            Text(
                // Agregamos .ifEmpty para evitar textos vacíos al cargar
                text = "${viewModel.nombres.ifEmpty { "Usuario" }} ${viewModel.apellidos}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Box {
            IconButton(onClick = { showMenu = true }) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = Color(0xFFD4AF37)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            // --- PROTECCIÓN AQUÍ ---
                            // Si nombres está vacío, ponemos "U" en lugar de hacer .take(1)
                            text = if (viewModel.nombres.isNotEmpty()) {
                                viewModel.nombres.take(1).uppercase()
                            } else {
                                "U"
                            },
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Mi Perfil") },
                    onClick = { showMenu = false },
                    leadingIcon = { Icon(Icons.Default.Person, null) }
                )
                DropdownMenuItem(
                    text = { Text("Configuración") },
                    onClick = { showMenu = false },
                    leadingIcon = { Icon(Icons.Default.Settings, null) }
                )
                DropdownMenuItem(
                    text = { Text("Ayuda") },
                    onClick = { showMenu = false },
                    leadingIcon = { Icon(Icons.Default.Info, null) }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    thickness = 1.dp,
                    color = Color.White.copy(alpha = 0.1f)
                )

                DropdownMenuItem(
                    text = { Text("Cerrar Sesión", color = Color(0xFFFF6B6B)) },
                    onClick = {
                        showMenu = false
                        onLogout()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Cerrar Sesión",
                            tint = Color(0xFFFF6B6B)
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun SaldoCard(viewModel: AppViewModel) {
    var showBalance by remember { mutableStateOf(true) }

    // Función interna para formatear sin que la app explote
    fun safeFormat(value: Double): String {
        return try {
            // Usamos US para asegurar que siempre use punto decimal y no falle por región
            String.format(java.util.Locale.US, "%.2f", value)
        } catch (e: Exception) {
            "0.00"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(200.dp),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(Color(0xFF1A1A1A), Color(0xFF434343))))
                .padding(24.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Saldo Disponible", color = Color(0xFFD4AF37), fontSize = 16.sp)
                    IconButton(onClick = { showBalance = !showBalance }) {
                        Icon(
                            if (showBalance) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            null,
                            tint = Color.White
                        )
                    }
                }

                Text(
                    text = if (showBalance) "S/ ${safeFormat(viewModel.saldoPrincipal)}" else "S/ ••••••",
                    color = Color.White,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black
                )

                Spacer(modifier = Modifier.weight(1f))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Ahorros", color = Color.Gray, fontSize = 11.sp)
                        Text(
                            text = "S/ ${safeFormat(viewModel.saldoAhorros)}",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text("Puntos", color = Color.Gray, fontSize = 11.sp)
                        Text(
                            text = "${viewModel.puntosRecompensa} pts",
                            color = Color(0xFFD4AF37),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text("Crédito", color = Color.Gray, fontSize = 11.sp)
                        Text(
                            text = "S/ ${safeFormat(viewModel.limiteCredito)}",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickActionsRow(
    onTransferClick: () -> Unit,
    onServicesClick: () -> Unit,
    onLoansClick: () -> Unit,
    onRechargeClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        QuickActionButton("Enviar", "📤", Color(0xFFE8E0FF), onTransferClick)
        QuickActionButton("Servicios", "⚡", Color(0xFFE0F7FA), onServicesClick)
        QuickActionButton("Préstamos", "💎", Color(0xFFFFF3E0), onLoansClick)
        QuickActionButton("Recargas", "📱", Color(0xFFFFE0F0), onRechargeClick)
    }
}

@Composable
fun QuickActionButton(label: String, icon: String, bgColor: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            modifier = Modifier.size(68.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = bgColor),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(icon, fontSize = 30.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF444444))
    }
}

@Composable
fun MovimientosTab(viewModel: AppViewModel) {
    val listaMovimientos = viewModel.movimientos ?: emptyList()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        if (listaMovimientos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aún no tienes movimientos", color = Color.Gray, fontSize = 14.sp)
            }
        } else {
            LazyColumn(modifier = Modifier.padding(24.dp)) {
                item {
                    Text("Movimientos Recientes", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))
                }

                items(listaMovimientos) { movimiento ->
                    // VALIDACIÓN LOGICA: En lugar de try-catch, verificamos que el objeto sea válido
                    if (movimiento != null) {
                        MovimientoItem(movimiento)
                    }
                }
            }
        }
    }
}
@Composable
fun EstadisticasTab(viewModel: AppViewModel) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Resumen Financiero", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(24.dp))

            // 1. CREAMOS UNA COPIA SEGURA DE LA LISTA
            // Si la lista es nula, usamos una lista vacía para que no explote el filter
            val listaSegura = viewModel.movimientos ?: emptyList()

            // 2. CALCULOS DENTRO DE UN TRY-CATCH O CON VALIDACIÓN
            val totalGastado = listaSegura
                .filter { it.tipo == TipoMovimiento.EGRESO }
                .sumOf { it.monto }

            val totalRecibido = listaSegura
                .filter { it.tipo == TipoMovimiento.INGRESO }
                .sumOf { it.monto }

            val promedioDiario = if (listaSegura.isNotEmpty()) totalGastado / 30 else 0.0

            // 3. FORMATEO SEGURO CON LOCALE.US
            val gastadoTexto = try {
                "S/ ${String.format(java.util.Locale.US, "%.2f", totalGastado)}"
            } catch(e: Exception) { "S/ 0.00" }

            val recibidoTexto = try {
                "S/ ${String.format(java.util.Locale.US, "%.2f", totalRecibido)}"
            } catch(e: Exception) { "S/ 0.00" }

            val promedioTexto = try {
                "S/ ${String.format(java.util.Locale.US, "%.2f", promedioDiario)}"
            } catch(e: Exception) { "S/ 0.00" }

            // 4. PASAMOS LOS TEXTOS YA PROCESADOS
            EstadisticaCard("Total Gastado Este Mes", gastadoTexto, Color(0xFFFF6B6B))
            Spacer(modifier = Modifier.height(12.dp))
            EstadisticaCard("Total Recibido", recibidoTexto, Color(0xFF51CF66))
            Spacer(modifier = Modifier.height(12.dp))
            EstadisticaCard("Promedio Diario", promedioTexto, Color(0xFF339AF0))
        }
    }
}

@Composable
fun EstadisticaCard(titulo: String, valor: String, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(titulo, fontSize = 14.sp, color = Color.DarkGray)
            Text(valor, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

// Panel de Transferencia Interno (Simple)
@Composable
fun TransferPanelInterno(viewModel: AppViewModel, onClose: () -> Unit) {
    var numeroDestino by remember { mutableStateOf("") }
    var montoEnvio by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black.copy(alpha = 0.6f)
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp, 4.dp)
                            .background(Color.LightGray, CircleShape)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enviar Dinero", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, null)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    OutlinedTextField(
                        value = numeroDestino,
                        onValueChange = {
                            if (it.length <= 9) {
                                numeroDestino = it
                                if (it.length == 9) {
                                    viewModel.buscarDestinatario(it)
                                } else {
                                    viewModel.usuarioEncontrado = false
                                    viewModel.nombreDestinatarioFound = ""
                                }
                            }
                        },
                        label = { Text("Número de celular") },
                        placeholder = { Text("912345678") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = { Icon(Icons.Default.Phone, null, tint = Color(0xFFD4AF37)) },
                        isError = numeroDestino.length == 9 && !viewModel.usuarioEncontrado
                    )

                    if (viewModel.nombreDestinatarioFound.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (viewModel.usuarioEncontrado) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = if (viewModel.usuarioEncontrado) Color(0xFF4CAF50) else Color.Red,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = viewModel.nombreDestinatarioFound,
                                color = if (viewModel.usuarioEncontrado) Color(0xFF4CAF50) else Color.Red,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = montoEnvio,
                        onValueChange = { if (it.length <= 6) montoEnvio = it },
                        label = { Text("¿Cuánto deseas enviar?") },
                        prefix = { Text("S/ ", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = {
                            val monto = montoEnvio.toDoubleOrNull() ?: 0.0
                            // CORRECCIÓN: Pasar nombre del destinatario
                            scope.launch {
                                val resultado = viewModel.realizarTransferencia(
                                    numeroDestino = numeroDestino,
                                    nombreDestino = viewModel.nombreDestinatarioFound,
                                    monto = monto
                                )

                                Toast.makeText(context, resultado.mensaje, Toast.LENGTH_SHORT)
                                    .show()

                                if (resultado.exitoso) {
                                    onClose()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1A1A1A),
                            disabledContainerColor = Color.LightGray
                        ),
                        enabled = viewModel.usuarioEncontrado && (montoEnvio.toDoubleOrNull() ?: 0.0) > 0.0
                    ) {
                        if (viewModel.isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("Confirmar Envío S/ $montoEnvio", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// Panel de Préstamos Interno (Simple)
@Composable
fun LoansPanelInterno(viewModel: AppViewModel, onClose: () -> Unit) {
    var montoSolicitado by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val monto = montoSolicitado.toDoubleOrNull() ?: 0.0
    val excedeLimite = monto > viewModel.limiteCredito

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black.copy(alpha = 0.6f)
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Línea decorativa superior
                    Box(
                        modifier = Modifier
                            .size(40.dp, 4.dp)
                            .background(Color.LightGray, RoundedCornerShape(2.dp))
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Solicitar Préstamo", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        IconButton(onClick = onClose, enabled = !isLoading) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar")
                        }
                    }

                    Spacer(modifier = Modifier.height(30.dp))

                    Text("Crédito disponible", color = Color.Gray, fontSize = 14.sp)
                    Text(
                        "S/ ${String.format("%.2f", viewModel.limiteCredito)}",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        color = if (excedeLimite) Color.Red else Color(0xFFD4AF37)
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    OutlinedTextField(
                        value = montoSolicitado,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() || it == '.' } && input.length <= 8) {
                                montoSolicitado = input
                            }
                        },
                        label = { Text("Monto a solicitar") },
                        prefix = { Text("S/ ", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        isError = excedeLimite,
                        supportingText = {
                            if (excedeLimite) {
                                Text("Monto excede el límite", color = Color.Red)
                            }
                        },
                        enabled = !isLoading,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done
                        )
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = {
                            if (monto > 0 && !excedeLimite) {
                                scope.launch {
                                    try {
                                        isLoading = true
                                        val resultado = viewModel.solicitarPrestamo(monto)

                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                            // 1. Apagamos el cargando PRIMERO
                                            isLoading = false

                                            Toast.makeText(context, resultado.mensaje, Toast.LENGTH_LONG).show()

                                            if (resultado.exitoso) {
                                                // 2. Recién después de limpiar estados, cerramos
                                                onClose()
                                            }
                                        }
                                    } catch (e: Exception) {
                                        isLoading = false // Seguridad por si falla el servidor
                                        android.util.Log.e("LoansPanel", "Error: ${e.message}")
                                    }
                                    // Eliminamos el bloque 'finally' de aquí para evitar que
                                    // intente tocar 'isLoading' después de que el panel cierre.
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(60.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37)),
                        enabled = !isLoading && monto > 0 && !excedeLimite
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), color = Color.Black)
                        } else {
                            Text("CONFIRMAR PRÉSTAMO", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}