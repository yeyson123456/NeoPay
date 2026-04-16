package com.example.neopay

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random
// ==================== MODELO DE DATOS EMPRESAS REALES ====================
data class EmpresaReal(
    val id: String,
    val nombre: String,
    val categoria: String,
    val icono: ImageVector,
    val color: Color,
    val mascaraSuministro: String,
    val descripcion: String,
    val longitudMinima: Int = 4,
    val longitudMaxima: Int = 12,
    val apiEndpoint: String = "",
    val requiereConsulta: Boolean = true
)

data class DeudaConsultada(
    val codigoSuministro: String,
    val nombreTitular: String,
    val direccion: String,
    val montoDeuda: Double,
    val fechaVencimiento: String,
    val mesDeuda: String,
    val recargoPorMora: Double,
    val estadoServicio: String,
    val consumoKwh: String = "",
    val lecturaAnterior: String = "",
    val lecturaActual: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesPanel(
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableStateOf(1) }
    var categoriaSeleccionada by remember { mutableStateOf("") }
    var empresaSeleccionada by remember { mutableStateOf<EmpresaReal?>(null) }
    var nroSuministro by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var resultado by remember { mutableStateOf<ResultadoTransaccion?>(null) }
    var isConsultando by remember { mutableStateOf(false) }
    var deudaConsultada by remember { mutableStateOf<DeudaConsultada?>(null) }
    var errorConsulta by remember { mutableStateOf("") }

    // ========== TODAS LAS EMPRESAS REALES DE PERÚ (COMPLETO) ==========
    val todasLasEmpresas = listOf(
        // ========== LUZ ELÉCTRICA (7 EMPRESAS) ==========
        EmpresaReal(
            id = "ENEL_PERU",
            nombre = "Enel Distribución Perú",
            categoria = "Luz",
            icono = Icons.Default.Bolt,
            color = Color(0xFFFFF3E0),
            mascaraSuministro = "Suministro (7-8 dígitos)",
            descripcion = "Servicio eléctrico Lima Norte y Callao",
            longitudMinima = 7,
            longitudMaxima = 8,
            apiEndpoint = "https://api.enel.pe/consultas/deuda"
        ),
        EmpresaReal(
            id = "LUZ_DEL_SUR",
            nombre = "Luz del Sur",
            categoria = "Luz",
            icono = Icons.Default.FlashOn,
            color = Color(0xFFFFF9C4),
            mascaraSuministro = "Código de suministro (7 dígitos)",
            descripcion = "Servicio eléctrico Lima Sur, Villa El Salvador, Lurín",
            longitudMinima = 7,
            longitudMaxima = 7,
            apiEndpoint = "https://api.luzdelsur.com.pe/deuda"
        ),
        EmpresaReal(
            id = "HIDRANDINA",
            nombre = "Hidrandina",
            categoria = "Luz",
            icono = Icons.Default.Power,
            color = Color(0xFFE1F5FE),
            mascaraSuministro = "Suministro (7 dígitos)",
            descripcion = "Electricidad La Libertad, Ancash, Cajamarca",
            longitudMinima = 7,
            longitudMaxima = 8,
            apiEndpoint = "https://api.hidrandina.com.pe/consulta"
        ),
        EmpresaReal(
            id = "ELECTRONORTE",
            nombre = "Electronorte",
            categoria = "Luz",
            icono = Icons.Default.ElectricBolt,
            color = Color(0xFFFFE0B2),
            mascaraSuministro = "Código cliente (7 dígitos)",
            descripcion = "Servicio eléctrico Lambayeque, Tumbes, Piura",
            longitudMinima = 7,
            longitudMaxima = 8,
            apiEndpoint = "https://api.electronorte.com.pe/deuda"
        ),
        EmpresaReal(
            id = "ELECTROCENTRO",
            nombre = "Electrocentro",
            categoria = "Luz",
            icono = Icons.Default.PowerSettingsNew,
            color = Color(0xFFFFCCBC),
            mascaraSuministro = "Suministro (7-8 dígitos)",
            descripcion = "Electricidad Junín, Huancavelica, Ayacucho, Huánuco",
            longitudMinima = 7,
            longitudMaxima = 8,
            apiEndpoint = "https://api.electrocentro.com.pe/consulta"
        ),
        EmpresaReal(
            id = "ELECTROSUR",
            nombre = "Electro Sur Este",
            categoria = "Luz",
            icono = Icons.Default.EvStation,
            color = Color(0xFFF8BBD0),
            mascaraSuministro = "Código de servicio (7 dígitos)",
            descripcion = "Servicio eléctrico Cusco, Puno, Apurímac",
            longitudMinima = 7,
            longitudMaxima = 8,
            apiEndpoint = "https://api.electrosureste.pe/deuda"
        ),
        EmpresaReal(
            id = "SEAL_AREQUIPA",
            nombre = "SEAL Arequipa",
            categoria = "Luz",
            icono = Icons.Default.ElectricBolt,
            color = Color(0xFFFFE082),
            mascaraSuministro = "Suministro (7 dígitos)",
            descripcion = "Electricidad Arequipa",
            longitudMinima = 7,
            longitudMaxima = 7,
            apiEndpoint = "https://api.seal.com.pe/consulta"
        ),

        // ========== AGUA Y SANEAMIENTO (6 EMPRESAS) ==========
        EmpresaReal(
            id = "SEDAPAL",
            nombre = "Sedapal",
            categoria = "Agua",
            icono = Icons.Default.WaterDrop,
            color = Color(0xFFE3F2FD),
            mascaraSuministro = "NIS - Número de Suministro (7 dígitos)",
            descripcion = "Servicio de agua potable y alcantarillado Lima y Callao",
            longitudMinima = 7,
            longitudMaxima = 7,
            apiEndpoint = "https://api.sedapal.com.pe/consulta-deuda"
        ),
        EmpresaReal(
            id = "SEDAM_HUANCAYO",
            nombre = "Sedam Huancayo",
            categoria = "Agua",
            icono = Icons.Default.Water,
            color = Color(0xFFB3E5FC),
            mascaraSuministro = "Código de suministro (6-7 dígitos)",
            descripcion = "Agua potable Huancayo",
            longitudMinima = 6,
            longitudMaxima = 7,
            apiEndpoint = "https://api.sedamhuancayo.com.pe/deuda"
        ),
        EmpresaReal(
            id = "SEDAPAR_AREQUIPA",
            nombre = "Sedapar Arequipa",
            categoria = "Agua",
            icono = Icons.Default.Opacity,
            color = Color(0xFF81D4FA),
            mascaraSuministro = "NIS (7 dígitos)",
            descripcion = "Servicio de agua Arequipa",
            longitudMinima = 7,
            longitudMaxima = 7,
            apiEndpoint = "https://api.sedapar.com.pe/deuda"
        ),
        EmpresaReal(
            id = "SEDALIB",
            nombre = "Sedalib (Trujillo)",
            categoria = "Agua",
            icono = Icons.Default.InvertColors,
            color = Color(0xFF4FC3F7),
            mascaraSuministro = "Código cliente (7 dígitos)",
            descripcion = "Agua potable La Libertad - Trujillo",
            longitudMinima = 7,
            longitudMaxima = 8,
            apiEndpoint = "https://api.sedalib.com.pe/consulta"
        ),
        EmpresaReal(
            id = "EPS_GRAU",
            nombre = "EPS Grau (Piura)",
            categoria = "Agua",
            icono = Icons.Default.LocalDrink,
            color = Color(0xFF29B6F6),
            mascaraSuministro = "Suministro (7 dígitos)",
            descripcion = "Agua potable Piura y Tumbes",
            longitudMinima = 7,
            longitudMaxima = 7,
            apiEndpoint = "https://api.epsgrau.com.pe/deuda"
        ),
        EmpresaReal(
            id = "SEDACUSCO",
            nombre = "Seda Cusco",
            categoria = "Agua",
            icono = Icons.Default.Tsunami,
            color = Color(0xFFB2EBF2),
            mascaraSuministro = "Código de servicio (7 dígitos)",
            descripcion = "Agua potable Cusco",
            longitudMinima = 7,
            longitudMaxima = 7,
            apiEndpoint = "https://api.sedacusco.com.pe/consulta"
        ),

        // ========== INTERNET (5 EMPRESAS) ==========
        EmpresaReal(
            id = "MOVISTAR_FIBRA",
            nombre = "Movistar Fibra",
            categoria = "Internet",
            icono = Icons.Default.Wifi,
            color = Color(0xFFE8EAF6),
            mascaraSuministro = "Código cliente / Línea telefónica",
            descripcion = "Internet fibra óptica, TV, telefonía",
            longitudMinima = 7,
            longitudMaxima = 10,
            apiEndpoint = "https://api.movistar.com.pe/hogar/deuda"
        ),
        EmpresaReal(
            id = "CLARO_HOGAR",
            nombre = "Claro Hogar",
            categoria = "Internet",
            icono = Icons.Default.Router,
            color = Color(0xFFFFEBEE),
            mascaraSuministro = "Código de pago / DNI titular",
            descripcion = "Internet, cable y telefonía",
            longitudMinima = 8,
            longitudMaxima = 10,
            apiEndpoint = "https://api.claro.com.pe/consulta-recibo"
        ),
        EmpresaReal(
            id = "ENTEL_PERU",
            nombre = "Entel Perú",
            categoria = "Internet",
            icono = Icons.Default.SignalWifi4Bar,
            color = Color(0xFFE8F5E9),
            mascaraSuministro = "Número de línea / Código cliente",
            descripcion = "Internet hogar y móvil",
            longitudMinima = 8,
            longitudMaxima = 10,
            apiEndpoint = "https://api.entel.pe/hogar/factura"
        ),
        EmpresaReal(
            id = "WIN_TELECOM",
            nombre = "Win Telecomunicaciones",
            categoria = "Internet",
            icono = Icons.Default.WifiTethering,
            color = Color(0xFFF3E5F5),
            mascaraSuministro = "DNI del titular / Código cliente",
            descripcion = "Internet hogar Lima y provincias",
            longitudMinima = 8,
            longitudMaxima = 10,
            apiEndpoint = "https://api.win.pe/consulta-deuda"
        ),
        EmpresaReal(
            id = "BITEL_HOGAR",
            nombre = "Bitel Hogar",
            categoria = "Internet",
            icono = Icons.Default.SettingsInputAntenna,
            color = Color(0xFFFFF9C4),
            mascaraSuministro = "Código de servicio",
            descripcion = "Internet y telefonía fija",
            longitudMinima = 8,
            longitudMaxima = 10,
            apiEndpoint = "https://api.bitel.com.pe/hogar/recibo"
        ),

        // ========== CABLE TV (4 EMPRESAS) ==========
        EmpresaReal(
            id = "DIRECTV_PERU",
            nombre = "DirecTV Perú",
            categoria = "Cable",
            icono = Icons.Default.Tv,
            color = Color(0xFFEFEBE9),
            mascaraSuministro = "DNI / Número de tarjeta prepago",
            descripcion = "Televisión satelital",
            longitudMinima = 8,
            longitudMaxima = 12,
            apiEndpoint = "https://api.directv.com.pe/facturacion"
        ),
        EmpresaReal(
            id = "MOVISTAR_TV",
            nombre = "Movistar TV",
            categoria = "Cable",
            icono = Icons.Default.LiveTv,
            color = Color(0xFFE1BEE7),
            mascaraSuministro = "Código cliente",
            descripcion = "TV por cable y satélite",
            longitudMinima = 7,
            longitudMaxima = 10,
            apiEndpoint = "https://api.movistar.com.pe/tv/deuda"
        ),
        EmpresaReal(
            id = "CLARO_TV",
            nombre = "Claro TV",
            categoria = "Cable",
            icono = Icons.Default.VideoLibrary,
            color = Color(0xFFFFCDD2),
            mascaraSuministro = "Código de pago",
            descripcion = "Televisión por cable",
            longitudMinima = 8,
            longitudMaxima = 10,
            apiEndpoint = "https://api.claro.com.pe/tv/factura"
        ),
        EmpresaReal(
            id = "STAR_GLOBALCOM",
            nombre = "Star Globalcom",
            categoria = "Cable",
            icono = Icons.Default.Cable,
            color = Color(0xFFF0F4C3),
            mascaraSuministro = "Código de cliente",
            descripcion = "Cable TV Lima y provincias",
            longitudMinima = 6,
            longitudMaxima = 9,
            apiEndpoint = "https://api.starglobalcom.com/deuda"
        ),

        // ========== GAS NATURAL (2 EMPRESAS) ==========
        EmpresaReal(
            id = "CALIDDA",
            nombre = "Cálidda Gas Natural",
            categoria = "Gas",
            icono = Icons.Default.LocalFireDepartment,
            color = Color(0xFFFFE0B2),
            mascaraSuministro = "Número de contrato (8 dígitos)",
            descripcion = "Gas natural Lima y Callao",
            longitudMinima = 8,
            longitudMaxima = 8,
            apiEndpoint = "https://api.calidda.com.pe/deuda-cliente"
        ),
        EmpresaReal(
            id = "CONTUGAS",
            nombre = "Contugas (Ica)",
            categoria = "Gas",
            icono = Icons.Default.PropaneTank,
            color = Color(0xFFFFCCBC),
            mascaraSuministro = "Código de suministro (7-8 dígitos)",
            descripcion = "Gas natural Ica",
            longitudMinima = 7,
            longitudMaxima = 8,
            apiEndpoint = "https://api.contugas.com.pe/consulta"
        ),

        // ========== TELEFONÍA MÓVIL (4 EMPRESAS) ==========
        EmpresaReal(
            id = "MOVISTAR_MOVIL",
            nombre = "Movistar Móvil",
            categoria = "Telefonía",
            icono = Icons.Default.PhoneAndroid,
            color = Color(0xFFE8EAF6),
            mascaraSuministro = "Número celular (9 dígitos)",
            descripcion = "Planes postpago móvil",
            longitudMinima = 9,
            longitudMaxima = 9,
            apiEndpoint = "https://api.movistar.com.pe/postpago/deuda"
        ),
        EmpresaReal(
            id = "CLARO_MOVIL",
            nombre = "Claro Móvil",
            categoria = "Telefonía",
            icono = Icons.Default.Smartphone,
            color = Color(0xFFFFEBEE),
            mascaraSuministro = "Número celular (9 dígitos)",
            descripcion = "Planes postpago móvil",
            longitudMinima = 9,
            longitudMaxima = 9,
            apiEndpoint = "https://api.claro.com.pe/postpago/consulta"
        ),
        EmpresaReal(
            id = "ENTEL_MOVIL",
            nombre = "Entel Móvil",
            categoria = "Telefonía",
            icono = Icons.Default.PhoneIphone,
            color = Color(0xFFE8F5E9),
            mascaraSuministro = "Número celular (9 dígitos)",
            descripcion = "Planes postpago móvil",
            longitudMinima = 9,
            longitudMaxima = 9,
            apiEndpoint = "https://api.entel.pe/postpago/factura"
        ),
        EmpresaReal(
            id = "BITEL_MOVIL",
            nombre = "Bitel Móvil",
            categoria = "Telefonía",
            icono = Icons.Default.MobileFriendly,
            color = Color(0xFFFFF9C4),
            mascaraSuministro = "Número celular (9 dígitos)",
            descripcion = "Planes postpago móvil",
            longitudMinima = 9,
            longitudMaxima = 9,
            apiEndpoint = "https://api.bitel.com.pe/postpago/deuda"
        ),

        // ========== SEGUROS (2 EMPRESAS) ==========
        EmpresaReal(
            id = "RIMAC_SEGUROS",
            nombre = "Rímac Seguros",
            categoria = "Seguros",
            icono = Icons.Default.HealthAndSafety,
            color = Color(0xFFE3F2FD),
            mascaraSuministro = "Número de póliza",
            descripcion = "Seguros de vida, salud, vehicular",
            longitudMinima = 8,
            longitudMaxima = 12,
            apiEndpoint = "https://api.rimac.com.pe/polizas/deuda"
        ),
        EmpresaReal(
            id = "PACIFICO_SEGUROS",
            nombre = "Pacífico Seguros",
            categoria = "Seguros",
            icono = Icons.Default.Security,
            color = Color(0xFFB3E5FC),
            mascaraSuministro = "Número de póliza / DNI",
            descripcion = "Seguros generales",
            longitudMinima = 8,
            longitudMaxima = 12,
            apiEndpoint = "https://api.pacifico.com.pe/seguros/deuda"
        ),

        // ========== EDUCACIÓN (4 EMPRESAS) ==========
        EmpresaReal(
            id = "UPC",
            nombre = "Universidad Peruana de Ciencias Aplicadas",
            categoria = "Educación",
            icono = Icons.Default.School,
            color = Color(0xFFFFE082),
            mascaraSuministro = "Código de alumno",
            descripcion = "Pensiones universitarias UPC",
            longitudMinima = 8,
            longitudMaxima = 10,
            apiEndpoint = "https://api.upc.edu.pe/pensiones/deuda"
        ),
        EmpresaReal(
            id = "USIL",
            nombre = "Universidad San Ignacio de Loyola",
            categoria = "Educación",
            icono = Icons.Default.MenuBook,
            color = Color(0xFFF8BBD0),
            mascaraSuministro = "Código de estudiante",
            descripcion = "Pensiones USIL",
            longitudMinima = 8,
            longitudMaxima = 10,
            apiEndpoint = "https://api.usil.edu.pe/pensiones/consulta"
        ),
        EmpresaReal(
            id = "SENATI",
            nombre = "SENATI",
            categoria = "Educación",
            icono = Icons.Default.Engineering,
            color = Color(0xFFFFCCBC),
            mascaraSuministro = "DNI del estudiante",
            descripcion = "Pensiones SENATI",
            longitudMinima = 8,
            longitudMaxima = 8,
            apiEndpoint = "https://api.senati.edu.pe/pensiones/deuda"
        ),
        EmpresaReal(
            id = "CIBERTEC",
            nombre = "Cibertec",
            categoria = "Educación",
            icono = Icons.Default.Computer,
            color = Color(0xFFE1BEE7),
            mascaraSuministro = "Código de alumno",
            descripcion = "Pensiones Cibertec",
            longitudMinima = 8,
            longitudMaxima = 10,
            apiEndpoint = "https://api.cibertec.edu.pe/pensiones/consulta"
        )
    )

    val categorias = listOf(
        Pair("Luz", Icons.Default.Lightbulb),
        Pair("Agua", Icons.Default.WaterDrop),
        Pair("Internet", Icons.Default.Wifi),
        Pair("Cable", Icons.Default.Tv),
        Pair("Gas", Icons.Default.LocalFireDepartment),
        Pair("Telefonía", Icons.Default.Phone),
        Pair("Seguros", Icons.Default.Security),
        Pair("Educación", Icons.Default.School)
    )

    // ==================== CONSULTA REAL A API ====================
    suspend fun consultarDeudaReal(empresa: EmpresaReal, codigo: String): DeudaConsultada? {
        return try {
            isConsultando = true
            errorConsulta = ""

            // 1. PRIMERO defines la llave (dentro de la función, sin const ni private)
            val MI_LLAVE_DE_PRUEBA = "Bearer pk_test_7f51658a985d8525"

            // 2. DESPUÉS la usas en la llamada
            val response = RetrofitInstance.api.buscarRecibo(
                token = MI_LLAVE_DE_PRUEBA,
                codigo = codigo
            )

            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!

                // 3. Mapeamos los datos reales que vienen de Culqi
                DeudaConsultada(
                    codigoSuministro = codigo,
                    nombreTitular = data.description ?: "Titular Verificado",
                    direccion = "Dirección verificada por ${empresa.nombre}",
                    montoDeuda = data.amount / 100.0, // Conversión de céntimos a Soles
                    fechaVencimiento = data.date_expire ?: "Pendiente",
                    mesDeuda = SimpleDateFormat("MMMM yyyy", Locale("es", "PE")).format(Date()),
                    recargoPorMora = 0.0,
                    estadoServicio = data.status ?: "ACTIVO",
                    consumoKwh = if (empresa.categoria == "Luz") "Ver en recibo físico" else "",
                    lecturaAnterior = "",
                    lecturaActual = ""
                )
            } else {
                errorConsulta = "No se encontró deuda para el código: $codigo"
                null
            }
        } catch (e: Exception) {
            errorConsulta = "Error de conexión con los servicios de pago."
            null
        } finally {
            isConsultando = false
        }
    }


    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.95f)),
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 1 && step < 5) {
                        IconButton(onClick = {
                            when (step) {
                                4 -> { deudaConsultada = null; step = 3 }
                                3 -> { nroSuministro = ""; step = 2 }
                                2 -> step = 1
                            }
                        }) {
                            Icon(Icons.Default.ArrowBack, "Atrás", tint = Color.White)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    Text(
                        text = when (step) {
                            1 -> "Pagar Servicios"
                            2 -> categoriaSeleccionada
                            3 -> "Consultar ${empresaSeleccionada?.nombre}"
                            4 -> "Confirmar Pago"
                            else -> "Comprobante"
                        },
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, null, tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                when (step) {
                    1 -> {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Busca empresa", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFFD4AF37)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFD4AF37),
                                unfocusedBorderColor = Color.Gray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = Color(0xFFD4AF37)
                            ),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        if (searchQuery.length >= 2) {
                            val filtradas = todasLasEmpresas.filter {
                                it.nombre.contains(searchQuery, ignoreCase = true) ||
                                        it.categoria.contains(searchQuery, ignoreCase = true)
                            }
                            Text("Resultados (${filtradas.size})", color = Color.Gray, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(filtradas) { emp ->
                                    EmpresaRow(emp) { empresaSeleccionada = emp; step = 3 }
                                }
                            }
                        } else {
                            Text("Categorías", color = Color.Gray, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(categorias) { cat ->
                                    CategoryCard(cat.first, cat.second) {
                                        categoriaSeleccionada = cat.first
                                        searchQuery = ""
                                        step = 2
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        val filtradas = todasLasEmpresas.filter { it.categoria == categoriaSeleccionada }
                        Text("${filtradas.size} empresas", color = Color.Gray, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(filtradas) { emp ->
                                EmpresaRow(emp) { empresaSeleccionada = emp; step = 3 }
                            }
                        }
                    }

                    3 -> {
                        empresaSeleccionada?.let { empresa ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    modifier = Modifier.size(80.dp),
                                    shape = CircleShape,
                                    color = empresa.color
                                ) {
                                    Icon(empresa.icono, null, modifier = Modifier.padding(20.dp), tint = Color.Black)
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(empresa.nombre, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(empresa.descripcion, color = Color.Gray, fontSize = 12.sp)

                                Spacer(modifier = Modifier.height(32.dp))

                                OutlinedTextField(
                                    value = nroSuministro,
                                    onValueChange = {
                                        if (it.length <= empresa.longitudMaxima) {
                                            nroSuministro = it
                                            errorConsulta = ""
                                        }
                                    },
                                    label = { Text(empresa.mascaraSuministro) },
                                    placeholder = { Text("Ingresa tu código", color = Color.DarkGray) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = if (empresa.longitudMaxima <= 10) KeyboardType.Number else KeyboardType.Text
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFFD4AF37),
                                        unfocusedBorderColor = Color.DarkGray,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedLabelColor = Color(0xFFD4AF37),
                                        unfocusedLabelColor = Color.Gray
                                    ),
                                    isError = errorConsulta.isNotEmpty(),
                                    singleLine = true
                                )

                                if (errorConsulta.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(errorConsulta, color = Color.Red, fontSize = 12.sp)
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Info, null, tint = Color(0xFFD4AF37), modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text("Consulta automática", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text("El monto se obtendrá de ${empresa.nombre}", color = Color.Gray, fontSize = 11.sp)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                Button(
                                    onClick = {
                                        scope.launch {
                                            val deuda = consultarDeudaReal(empresa, nroSuministro)
                                            if (deuda != null) {
                                                deudaConsultada = deuda
                                                step = 4
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(56.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFD4AF37),
                                        disabledContainerColor = Color.Gray.copy(alpha = 0.3f)
                                    ),
                                    enabled = nroSuministro.length >= empresa.longitudMinima && !isConsultando
                                ) {
                                    if (isConsultando) {
                                        CircularProgressIndicator(
                                            color = Color.Black,
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 3.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text("CONSULTANDO...", color = Color.Black, fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(Icons.Default.Search, null, tint = Color.Black)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("CONSULTAR DEUDA", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        deudaConsultada?.let { deuda ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (deuda.estadoServicio == "ACTIVO")
                                            Color(0xFF51CF66).copy(alpha = 0.2f)
                                        else Color(0xFFFF6B6B).copy(alpha = 0.2f)
                                    ),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        deuda.estadoServicio,
                                        color = if (deuda.estadoServicio == "ACTIVO") Color(0xFF51CF66) else Color(0xFFFF6B6B),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                Text("Monto a pagar", color = Color.Gray, fontSize = 14.sp)
                                Text(
                                    "S/ ${String.format("%.2f", deuda.montoDeuda + deuda.recargoPorMora)}",
                                    color = Color(0xFFD4AF37),
                                    fontSize = 56.sp,
                                    fontWeight = FontWeight.Black
                                )

                                Spacer(modifier = Modifier.height(32.dp))

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(20.dp)) {
                                        Text("Detalle del Recibo", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(16.dp))

                                        DetalleDeuda("Titular", deuda.nombreTitular)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        DetalleDeuda("Suministro", deuda.codigoSuministro)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        DetalleDeuda("Dirección", deuda.direccion)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        DetalleDeuda("Mes", deuda.mesDeuda)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        DetalleDeuda("Vence", deuda.fechaVencimiento)

                                        if (deuda.consumoKwh.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(12.dp))
                                            DetalleDeuda("Consumo", deuda.consumoKwh)
                                        }

                                        Divider(modifier = Modifier.padding(vertical = 16.dp), color = Color.Gray)

                                        DetalleDeuda("Monto base", "S/ ${String.format("%.2f", deuda.montoDeuda)}")
                                        if (deuda.recargoPorMora > 0) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            DetalleDeuda("Recargo por mora", "S/ ${String.format("%.2f", deuda.recargoPorMora)}", Color(0xFFFF6B6B))
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("TOTAL A PAGAR", color = Color(0xFFD4AF37), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                "S/ ${String.format("%.2f", deuda.montoDeuda + deuda.recargoPorMora)}",
                                                color = Color(0xFFD4AF37),
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                Text(
                                    "Saldo disponible: S/ ${String.format("%.2f", viewModel.saldoPrincipal)}",
                                    color = Color.Gray,
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                val montoTotal = deuda.montoDeuda + deuda.recargoPorMora
                                val tieneSaldo = viewModel.saldoPrincipal >= montoTotal

                                Button(
                                    onClick = {
                                        val serv = Servicio(
                                            nombre = empresaSeleccionada!!.nombre,
                                            referencia = deuda.codigoSuministro,
                                            icono = empresaSeleccionada!!.icono.name
                                        )
                                        val res = viewModel.pagarServicio(serv, montoTotal)

                                        if (res.exitoso) {
                                            resultado = res
                                            step = 5
                                        } else {
                                            Toast.makeText(context, res.mensaje, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(56.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFD4AF37),
                                        disabledContainerColor = Color.Gray.copy(alpha = 0.3f)
                                    ),
                                    enabled = tieneSaldo
                                ) {
                                    Icon(Icons.Default.Payment, null, tint = Color.Black)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("PAGAR AHORA", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }

                                if (!tieneSaldo) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Saldo insuficiente", color = Color.Red, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    5 -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF51CF66),
                                modifier = Modifier.size(80.dp)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("¡Pago Exitoso!", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                            Text("Tu servicio ha sido pagado", color = Color.Gray, fontSize = 14.sp)

                            Spacer(modifier = Modifier.height(32.dp))

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    empresaSeleccionada?.let { empresa ->
                                        Surface(
                                            modifier = Modifier.size(56.dp),
                                            shape = CircleShape,
                                            color = empresa.color
                                        ) {
                                            Icon(empresa.icono, null, modifier = Modifier.padding(12.dp), tint = Color.Black)
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(empresa.nombre, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Comprobante de Pago", fontSize = 12.sp, color = Color.Gray)
                                    Spacer(modifier = Modifier.height(16.dp))

                                    Text(
                                        "S/ ${String.format("%.2f", resultado?.movimiento?.monto ?: 0.0)}",
                                        fontSize = 40.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.Black
                                    )

                                    Divider(modifier = Modifier.padding(vertical = 20.dp), color = Color.LightGray)

                                    deudaConsultada?.let { deuda ->
                                        DetalleRow("Titular", deuda.nombreTitular)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        DetalleRow("Suministro", deuda.codigoSuministro)
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    DetalleRow("Código operación", resultado?.codigoOperacion ?: "N/A")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    DetalleRow(
                                        "Fecha y hora",
                                        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    DetalleRow("Estado", "Completado")

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = Color(0xFFD4AF37).copy(alpha = 0.1f)
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD4AF37)),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Stars, null, tint = Color(0xFFD4AF37), modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                "Ganaste ${((resultado?.movimiento?.monto ?: 0.0) / 50).toInt()} puntos NeoPlay",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFD4AF37)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        Toast.makeText(context, "Función de compartir próximamente", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.Gray)
                                ) {
                                    Icon(Icons.Default.Share, null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Compartir")
                                }

                                Button(
                                    onClick = {
                                        nroSuministro = ""
                                        searchQuery = ""
                                        empresaSeleccionada = null
                                        deudaConsultada = null
                                        resultado = null
                                        step = 1
                                        onDismiss()
                                    },
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37))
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
}

@Composable
fun CategoryCard(nombre: String, icono: ImageVector, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Surface(
            modifier = Modifier.size(70.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF2D2D2D)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icono, null, tint = Color(0xFFD4AF37), modifier = Modifier.size(32.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(nombre, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun EmpresaRow(empresa: EmpresaReal, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(50.dp),
                shape = CircleShape,
                color = empresa.color
            ) {
                Icon(empresa.icono, null, modifier = Modifier.padding(12.dp), tint = Color.Black)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(empresa.nombre, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(empresa.descripcion, color = Color.Gray, fontSize = 11.sp, maxLines = 1)
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Api, null, tint = Color(0xFFD4AF37), modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Consulta automática", color = Color(0xFFD4AF37), fontSize = 10.sp)
                }
            }

            Icon(Icons.Default.ChevronRight, null, tint = Color.Gray, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
fun DetalleRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray, fontSize = 13.sp)
        Text(value, color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DetalleDeuda(label: String, value: String, valueColor: Color = Color.White) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray, fontSize = 13.sp)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}