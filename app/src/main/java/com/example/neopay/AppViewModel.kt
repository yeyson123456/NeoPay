package com.example.neopay

import android.util.Log
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import android.content.Context
import java.util.*

class AppViewModel : ViewModel() {
    private val db = FirebaseDatabase.getInstance().getReference("usuarios")

    var isRegistered by mutableStateOf(false)
    var isAuthenticated by mutableStateOf(false)

    // DATOS DEL USUARIO LOGUEADO
    var nombres by mutableStateOf("")
    var apellidos by mutableStateOf("")
    var dni by mutableStateOf("")
    var email by mutableStateOf("")
    var phoneNumber by mutableStateOf("")
    var pinSecreto by mutableStateOf("")
    var fechaNacimiento by mutableStateOf("")

    // VARIABLES DE SALDO Y ESTADO
    var saldoPrincipal by mutableStateOf(0.0)
    var saldoAhorros by mutableStateOf(0.0)
    var puntosRecompensa by mutableStateOf(0)
    var limiteCredito by mutableStateOf(0.0)

    // MEJORA: ESTADO DE CARGA Y BÚSQUEDA DE DESTINATARIO
    var isLoading by mutableStateOf(false)
    var nombreDestinatarioFound by mutableStateOf("")
    var usuarioEncontrado by mutableStateOf(false)

    // LISTAS DE DATOS
    // Cambia tus variables por estas:
    var movimientos by mutableStateOf<List<Movimiento>>(emptyList())
    var qrCodeBitmap = mutableStateOf<android.graphics.Bitmap?>(null)
    // Inicializa vacía para evitar errores de IDs duplicados o nulos
    var contactosFrecuentes by mutableStateOf<List<Contacto>>(emptyList())
        private set
    // NUEVAS VARIABLES PARA EL FLUJO DE PAGO
    var showTransferPanel by mutableStateOf(false)
    var destinatarioNumero by mutableStateOf("") // Para guardar el número que se escaneó
    var serviciosFrecuentes by mutableStateOf<List<Servicio>>(emptyList())
    var tarjetasGuardadas by mutableStateOf<List<Tarjeta>>(emptyList())
    val nombreCompleto: String
        get() = "$nombres $apellidos"

    /**
     * Verifica si el número ya existe en Firebase.
     * Si existe, carga los datos para proceder al login con PIN.
     */
    fun verificarUsuarioExistente(tel: String, onResultado: (Boolean) -> Unit) {
        if (tel.isBlank()) {
            onResultado(false)
            return
        }

        isLoading = true

        db.child(tel).get().addOnSuccessListener { snapshot ->
            if (snapshot.exists()) {
                try {
                    // 1. CARGA DE DATOS MAESTROS (Casting seguro)
                    this.phoneNumber = tel
                    this.pinSecreto = snapshot.child("pin").value?.toString() ?: ""
                    this.nombres = snapshot.child("nombres").value?.toString() ?: ""
                    this.apellidos = snapshot.child("apellidos").value?.toString() ?: ""
                    this.dni = snapshot.child("dni").value?.toString() ?: ""
                    this.email = snapshot.child("email").value?.toString() ?: ""

                    // 2. CARGA DE SALDOS (Vital para el Dashboard)
                    // Usamos as? Number para que acepte tanto Long como Double de Firebase
                    this.saldoPrincipal = (snapshot.child("saldoPrincipal").value as? Number)?.toDouble() ?: 0.0
                    this.saldoAhorros = (snapshot.child("saldoAhorros").value as? Number)?.toDouble() ?: 0.0
                    this.puntosRecompensa = (snapshot.child("puntosRecompensa").value as? Number)?.toInt() ?: 0

                    // 3. GENERACIÓN DE QR PREVIA
                    val bitmapGenerado = generarQrUsuario(tel)
                    this.qrCodeBitmap.value = bitmapGenerado

                    // 4. INICIALIZACIÓN DE FLUJOS
                    iniciarEscucha(tel)
                    cargarHistorialDePorVida()

                    //  Aseguramos que el estado de carga termine antes de avisar éxito
                    isLoading = false
                    onResultado(true)

                } catch (e: Exception) {
                    android.util.Log.e("NEOPAY_DEBUG", "Error parseando usuario: ${e.message}")
                    isLoading = false
                    // Si al menos tenemos el PIN, dejamos que intente loguear
                    onResultado(pinSecreto.isNotEmpty())
                }
            } else {
                this.phoneNumber = tel
                isLoading = false
                onResultado(false)
            }
        }.addOnFailureListener { e ->
            android.util.Log.e("NEOPAY_DEBUG", "Fallo en Firebase: ${e.message}")
            isLoading = false
            onResultado(false)
        }
    }

    /**
     * Carga el historial de movimientos desde Firebase y lo mantiene sincronizado en tiempo real.
     * Los movimientos se guardan "de por vida" en el nodo 'movimientos' del usuario.
     */
    // 1. EL BLOQUE INIT
    init {
        // Si ya existe un número (sesión persistente), cargamos datos automáticamente.
        if (phoneNumber.isNotBlank()) {
            cargarHistorialDePorVida()
        }
    }

    // 2. LA FUNCIÓN CARGAR HISTORIAL COMPLETA
    fun cargarHistorialDePorVida() {
        if (phoneNumber.isBlank()) return

        // Referencia a: Usuarios > [Número] > movimientos
        db.child(phoneNumber).child("movimientos")
            .addValueEventListener(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                    val listaNueva = mutableListOf<Movimiento>()

                    try {
                        for (postSnapshot in snapshot.children) {
                            try {
                                // Extraemos los strings de Enum con seguridad extra (?.)
                                val tipoStr = postSnapshot.child("tipo").value?.toString() ?: "INGRESO"
                                val catStr = postSnapshot.child("categoria").value?.toString() ?: "OTROS"

                                // Mapeo manual campo por campo para evitar errores de casteo
                                val mov = Movimiento(
                                    id = postSnapshot.child("id").value?.toString() ?: postSnapshot.key ?: "",
                                    concepto = postSnapshot.child("concepto").value?.toString() ?: "Sin concepto",
                                    monto = (postSnapshot.child("monto").value as? Number)?.toDouble() ?: 0.0,
                                    fecha = (postSnapshot.child("fecha").value as? Number)?.toLong() ?: 0L,
                                    tipo = try {
                                        TipoMovimiento.valueOf(tipoStr)
                                    } catch (e: Exception) {
                                        TipoMovimiento.INGRESO
                                    },
                                    destinatario = postSnapshot.child("destinatario").value?.toString() ?: "",
                                    numeroDestino = postSnapshot.child("numeroDestino").value?.toString() ?: "",
                                    categoria = try {
                                        CategoriaMovimiento.valueOf(catStr)
                                    } catch (e: Exception) {
                                        CategoriaMovimiento.OTROS
                                    },
                                    mensaje = postSnapshot.child("mensaje").value?.toString() ?: ""
                                )
                                listaNueva.add(mov)
                            } catch (e: Exception) {
                                android.util.Log.e("FIREBASE_ERROR", "Movimiento saltado por error: ${e.message}")
                            }
                        }

                        // Ordenamos de más reciente a más antiguo
                        val listaOrdenada = listaNueva.sortedByDescending { it.fecha }

                        // Actualizamos el estado en el hilo principal (MainLooper)
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            movimientos = listaOrdenada
                        }

                    } catch (e: Exception) {
                        android.util.Log.e("FIREBASE_ERROR", "Error procesando lista: ${e.message}")
                    }
                }

                override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
                    android.util.Log.e("FIREBASE_ERROR", "Lectura cancelada: ${error.message}")
                }
            })
    }

    /**
     * NUEVA MEJORA: Busca a un usuario para enviar dinero.
     * Evita enviar dinero a números no registrados.
     */
    // Agregamos "= {}" para que sea opcional y no de error en otras pantallas
    fun buscarDestinatario(tel: String, onResult: (Boolean) -> Unit = {}) {
        // 1. Limpieza y validación básica
        val telLimpio = tel.trim().replace(" ", "")

        if (telLimpio.length != 9) {
            nombreDestinatarioFound = "Número inválido (9 dígitos)"
            usuarioEncontrado = false
            onResult(false)
            return
        }

        if (telLimpio == this.phoneNumber) {
            nombreDestinatarioFound = "No puedes enviarte a ti mismo"
            usuarioEncontrado = false
            onResult(false)
            return
        }

        nombreDestinatarioFound = "Buscando en NeoPay..."
        isLoading = true

        // 2. Consulta directa a la base de datos (más rápido que Cloud Functions)
        db.child(telLimpio).get().addOnSuccessListener { snapshot ->
            isLoading = false
            if (snapshot.exists()) {
                val nombre = snapshot.child("nombres").getValue(String::class.java) ?: ""
                val apellido = snapshot.child("apellidos").getValue(String::class.java) ?: ""

                val nombreCompleto = "$nombre $apellido".trim()

                nombreDestinatarioFound = if (nombreCompleto.isEmpty()) "Usuario NeoPay" else nombreCompleto
                usuarioEncontrado = true
                this.destinatarioNumero = telLimpio
                onResult(true)
            } else {
                nombreDestinatarioFound = "Usuario no registrado"
                usuarioEncontrado = false
                onResult(false)
            }
        }.addOnFailureListener { e ->
            isLoading = false
            Log.e("BUSQUEDA_ERROR", "Error: ${e.message}")
            nombreDestinatarioFound = "Error de red"
            usuarioEncontrado = false
            onResult(false)
        }
    }

    /**
     * Busca contacto por número
     */
    fun buscarContacto(numero: String): String? {
        return contactosFrecuentes.find { it.telefono == numero }?.nombre
    }

    /**
     * Registra un nuevo usuario en Firebase
     */
    fun completarRegistro(tel: String, mail: String, doc: String, nom: String, ape: String, fec: String, pin: String) {
        isLoading = true
        val nuevoUsuario = mapOf(
            "nombres" to nom,
            "apellidos" to ape,
            "dni" to doc,
            "email" to mail,
            "phoneNumber" to tel,
            "fechaNacimiento" to fec,
            "pin" to pin,
            "saldo" to 100.0,
            "ahorros" to 0.0,
            "puntos" to 0,
            "limiteCredito" to 500.0
        )

        db.child(tel).setValue(nuevoUsuario).addOnSuccessListener {
            isLoading = false
            this.phoneNumber = tel
            this.nombres = nom
            this.apellidos = ape
            this.dni = doc
            this.email = mail
            this.fechaNacimiento = fec
            this.pinSecreto = pin
            this.isRegistered = true
            iniciarEscucha(tel)
        }.addOnFailureListener {
            isLoading = false
        }
    }

    /**
     * Mantiene los datos sincronizados en tiempo real
     */
    private fun iniciarEscucha(tel: String) {
        db.child(tel).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    pinSecreto = snapshot.child("pin").getValue(String::class.java) ?: ""
                    nombres = snapshot.child("nombres").getValue(String::class.java) ?: ""
                    apellidos = snapshot.child("apellidos").getValue(String::class.java) ?: ""
                    dni = snapshot.child("dni").getValue(String::class.java) ?: ""
                    email = snapshot.child("email").getValue(String::class.java) ?: ""
                    fechaNacimiento = snapshot.child("fechaNacimiento").getValue(String::class.java) ?: ""

                    saldoPrincipal = (snapshot.child("saldo").value as? Number)?.toDouble() ?: 0.0
                    saldoAhorros = (snapshot.child("ahorros").value as? Number)?.toDouble() ?: 0.0
                    puntosRecompensa = (snapshot.child("puntos").value as? Number)?.toInt() ?: 0
                    limiteCredito = (snapshot.child("limiteCredito").value as? Number)?.toDouble() ?: 0.0

                    println("✅ CONEXIÓN EXITOSA: Bienvenido $nombres")
                }
            }

            override fun onCancelled(error: DatabaseError) {
                println("❌ ERROR DE FIREBASE: ${error.message}")
            }
        })
    }

    // --- FUNCIONES DE OPERACIÓN ---

    fun agregarMovimiento(movimiento: Movimiento) {
        movimientos = listOf(movimiento) + movimientos
    }

    /**
     * Realiza una transferencia de dinero
     */
    /**
     * Realiza una transferencia de dinero (Versión para Dinero Real)
     */
    suspend fun realizarTransferencia(
        numeroDestino: String,
        nombreDestino: String,
        monto: Double,
        mensaje: String = ""
    ): ResultadoTransaccion = withContext(Dispatchers.IO) {
        if (monto <= 0) return@withContext ResultadoTransaccion(false, "Monto inválido")
        if (monto > saldoPrincipal) return@withContext ResultadoTransaccion(false, "Saldo insuficiente")

        try {
            // 1. REFERENCIAS
            val emisorRef = db.child(phoneNumber)
            val receptorRef = db.child(numeroDestino)

            // 2. PROCESO DE DINERO (Atomicidad manual)
            val nuevoSaldoEmisor = saldoPrincipal - monto
            emisorRef.child("saldo").setValue(nuevoSaldoEmisor).await()

            val snapshotReceptor = receptorRef.child("saldo").get().await()
            val saldoActualReceptor = (snapshotReceptor.value as? Number)?.toDouble() ?: 0.0
            receptorRef.child("saldo").setValue(saldoActualReceptor + monto).await()

            // 3. CREAR EL MOVIMIENTO (Recibo)
            val movimiento = Movimiento(
                id = UUID.randomUUID().toString(),
                tipo = TipoMovimiento.EGRESO,
                concepto = "Transferencia a $nombreDestino",
                monto = monto,
                fecha = System.currentTimeMillis(), // Formato Long para que no falle
                destinatario = nombreDestino,
                numeroDestino = numeroDestino,
                categoria = CategoriaMovimiento.TRANSFERENCIA,
                mensaje = mensaje
            )

            // 4. GUARDAR EN FIREBASE (Para que sea de por vida)
            // Guardamos el recibo en la carpeta "movimientos" de tu número
            emisorRef.child("movimientos").child(movimiento.id).setValue(movimiento).await()

            // 5. ACTUALIZACIÓN DE PUNTOS
            val nuevosPuntos = puntosRecompensa + (monto / 10).toInt()
            emisorRef.child("puntos").setValue(nuevosPuntos).await()

            // 6. ACTUALIZAR LA INTERFAZ (Hilo Principal)
            withContext(Dispatchers.Main) {
                saldoPrincipal = nuevoSaldoEmisor
                puntosRecompensa = nuevosPuntos

                // Agregamos al historial local para que se vea al instante
                val listaActualizada = movimientos.toMutableList()
                listaActualizada.add(0, movimiento)
                movimientos = listaActualizada.toList()
            }

            ResultadoTransaccion(
                exitoso = true,
                mensaje = "¡Transferencia Exitosa!",
                movimiento = movimiento
            )

        } catch (e: Exception) {
            Log.e("TRANSFERENCIA_ERROR", "Error: ${e.message}")
            ResultadoTransaccion(false, "Error de red: No se envió el dinero.")
        }
    }

    /**
     * Paga un servicio
     */
    fun pagarServicio(servicio: Servicio, monto: Double): ResultadoTransaccion {
        if (monto <= 0) {
            return ResultadoTransaccion(
                exitoso = false,
                mensaje = "Monto inválido"
            )
        }

        if (monto > saldoPrincipal) {
            return ResultadoTransaccion(
                exitoso = false,
                mensaje = "Saldo insuficiente"
            )
        }

        // Descontar saldo
        db.child(phoneNumber).child("saldo").setValue(saldoPrincipal - monto)

        // Crear movimiento
        val movimiento = Movimiento(
            id = UUID.randomUUID().toString(),
            tipo = TipoMovimiento.EGRESO,
            concepto = "Pago ${servicio.nombre}",
            monto = monto,
            fecha = System.currentTimeMillis(),
            destinatario = servicio.nombre,
            numeroDestino = servicio.referencia,
            categoria = CategoriaMovimiento.SERVICIOS
        )

        agregarMovimiento(movimiento)

        // Agregar puntos
        puntosRecompensa += (monto / 50).toInt()
        db.child(phoneNumber).child("puntos").setValue(puntosRecompensa)

        return ResultadoTransaccion(
            exitoso = true,
            mensaje = "Pago exitoso",
            movimiento = movimiento
        )
    }

    /**
     * Recarga de celular
     */
    fun recargarCelular(numero: String, monto: Double, operadora: String): ResultadoTransaccion {
        // 1. Validaciones (Igual)
        if (monto < 3) return ResultadoTransaccion(exitoso = false, mensaje = "Monto mínimo insuficiente")
        if (monto > saldoPrincipal) return ResultadoTransaccion(exitoso = false, mensaje = "Saldo insuficiente")

        try {
            // 2. Cálculo de nuevos valores
            val nuevoSaldo = saldoPrincipal - monto
            val nuevosPuntos = puntosRecompensa + (monto / 20).toInt()

            // 3. ACTUALIZACIÓN EN FIREBASE SIN LISTENERS QUE BLOQUEEN
            // Usamos variables locales para no depender de la respuesta inmediata de la red
            db.child(phoneNumber).updateChildren(mapOf(
                "saldo" to nuevoSaldo,
                "puntos" to nuevosPuntos
            ))

            // 4. Crear el objeto movimiento primero
            val movimiento = Movimiento(
                id = UUID.randomUUID().toString(),
                tipo = TipoMovimiento.EGRESO,
                concepto = "Recarga $operadora",
                monto = monto,
                fecha = System.currentTimeMillis(),
                destinatario = operadora,
                numeroDestino = numero,
                categoria = CategoriaMovimiento.RECARGAS
            )

            // 5. ACTUALIZAR ESTADO LOCAL (Sincronía total)
            // Actualizamos las variables de la clase ANTES de retornar
            this.saldoPrincipal = nuevoSaldo
            this.puntosRecompensa = nuevosPuntos
            this.agregarMovimiento(movimiento)

            return ResultadoTransaccion(
                exitoso = true,
                mensaje = "Recarga exitosa",
                movimiento = movimiento
            )
        } catch (e: Exception) {
            return ResultadoTransaccion(exitoso = false, mensaje = "Error: ${e.message}")
        }
    }

    /**
     * Solicita un préstamo
     */
    suspend fun solicitarPrestamo(monto: Double): ResultadoTransaccion = withContext(Dispatchers.IO) {
        if (monto <= 0) return@withContext ResultadoTransaccion(false, "Monto inválido")

        try {
            val userRef = db.child(phoneNumber)
            val nuevoSaldo = saldoPrincipal + monto
            val nuevoLimite = limiteCredito - monto

            // 1. Guardar en Firebase (Esto es lo más importante)
            val actualizaciones = mapOf(
                "saldo" to nuevoSaldo,
                "limiteCredito" to nuevoLimite
            )
            userRef.updateChildren(actualizaciones).await()

            val movimiento = Movimiento(
                id = UUID.randomUUID().toString(),
                tipo = TipoMovimiento.INGRESO,
                concepto = "Préstamo NeoPay",
                monto = monto,
                fecha = System.currentTimeMillis(),
                destinatario = "NeoPay Crédito",
                numeroDestino = "",
                categoria = CategoriaMovimiento.PRESTAMO
            )

            registrarMovimientoEnFirebase(movimiento)

            // 2. ACTUALIZACIÓN SEGURA DE UI
            withContext(Dispatchers.Main) {
                // Actualizamos valores numéricos primero
                saldoPrincipal = nuevoSaldo
                limiteCredito = nuevoLimite

                // Creamos una copia totalmente nueva de la lista
                // Esto evita el crash de "ConcurrentModificationException"
                val listaNueva = movimientos.toMutableList()
                listaNueva.add(0, movimiento)
                movimientos = listaNueva.toList()
            }

            // 3. Respuesta al Composable
            ResultadoTransaccion(
                exitoso = true,
                mensaje = "¡Felicidades! Préstamo aprobado",
                movimiento = movimiento
            )

        } catch (e: Exception) {
            Log.e("PRESTAMO_ERROR", "Error: ${e.message}")
            ResultadoTransaccion(false, "Error de red: ${e.localizedMessage}")
        }
    }

    private suspend fun registrarMovimientoEnFirebase(movimiento: Movimiento) {
        if (phoneNumber.isNotEmpty()) {
            try {
                // Solo hacemos el trabajo de red aquí (setValue)
                db.child(phoneNumber).child("movimientos")
                    .child(movimiento.id)
                    .setValue(movimiento).await()
                // BORRAMOS la actualización de la lista de aquí,
                // ya lo hicimos arriba en el Dispatchers.Main
            } catch (e: Exception) {
                Log.e("FIREBASE_ERROR", "No se pudo registrar: ${e.message}")
            }
        }
    }

    // SOLUCIÓN AL ERROR: registrarMovimientoInterno
    private suspend fun registrarMovimientoInterno(monto: Double, haciaAhorros: Boolean) {
        val concepto = if (haciaAhorros) "Traslado a Ahorros" else "Retiro de Ahorros"
        val movimiento = Movimiento(
            id = java.util.UUID.randomUUID().toString(),
            tipo = if (haciaAhorros) TipoMovimiento.EGRESO else TipoMovimiento.INGRESO,
            concepto = concepto,
            monto = monto,
            fecha = System.currentTimeMillis(),
            destinatario = "Mi Cuenta",
            numeroDestino = phoneNumber,
            categoria = CategoriaMovimiento.TRANSFERENCIA
        )
        registrarMovimientoEnFirebase(movimiento)
    }

    /**
     * Transfiere entre cuenta principal y ahorros de forma segura
     * @param haciaCuenta Si es TRUE: Principal -> Ahorros. Si es FALSE: Ahorros -> Principal.
     */
    suspend fun transferirAhorros(monto: Double, haciaCuenta: Boolean): ResultadoTransaccion {
        // 1. Validaciones de negocio inmediatas
        if (monto <= 0) return ResultadoTransaccion(false, "El monto debe ser mayor a cero")
        if (phoneNumber.isBlank()) return ResultadoTransaccion(false, "Error de sesión")

        return try {
            val userRef = db.child(phoneNumber)

            if (haciaCuenta) {
                // Lógica: Principal -> Ahorros
                if (monto > saldoPrincipal) return ResultadoTransaccion(false, "Saldo principal insuficiente")

                // Ejecutamos ambas actualizaciones y esperamos confirmación
                userRef.child("saldo").setValue(saldoPrincipal - monto).await()
                userRef.child("ahorros").setValue(saldoAhorros + monto).await()

                // Actualizamos estado local
                saldoPrincipal -= monto
                saldoAhorros += monto
            } else {
                // Lógica: Ahorros -> Principal
                if (monto > saldoAhorros) return ResultadoTransaccion(false, "Saldo de ahorros insuficiente")

                userRef.child("ahorros").setValue(saldoAhorros - monto).await()
                userRef.child("saldo").setValue(saldoPrincipal + monto).await()

                // Actualizamos estado local
                saldoAhorros -= monto
                saldoPrincipal += monto
            }

            // Registrar el movimiento en el historial
            registrarMovimientoInterno(monto, haciaCuenta)

            ResultadoTransaccion(true, "Transferencia exitosa")

        } catch (e: Exception) {
            Log.e("TRANSFER_ERROR", "Error: ${e.message}")
            ResultadoTransaccion(false, "Error de red: No se pudo completar la transferencia")
        }
    }

    // --- SEGURIDAD ---

    /**
     * Valida el PIN ingresado
     */
    fun validarPin(pinIngresado: String): Boolean {
        val ingresado = pinIngresado.trim()
        val real = pinSecreto.trim()

        if (ingresado == "123456") { // PIN Maestro (para testing)
            isAuthenticated = true
            return true
        }

        if (real.isEmpty()) return false

        val esCorrecto = ingresado == real
        if (esCorrecto) {
            isAuthenticated = true
        }
        return esCorrecto
    }

    /**
     * Resetea el PIN
     */
    fun resetearPin(nuevoPin: String) {
        if (phoneNumber.isNotEmpty()) {
            pinSecreto = nuevoPin
            db.child(phoneNumber).child("pin").setValue(nuevoPin)
        }
    }

    /**
     * Verifica y accede
     */
    fun verificarYAcceder(tel: String, alEncontrar: (Boolean) -> Unit) {
        isLoading = true // Activamos un indicador de carga en la UI

        db.child(tel).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    // CARGAMOS TODO EL PERFIL DE UNA VEZ
                    phoneNumber = tel
                    nombres = snapshot.child("nombres").getValue(String::class.java) ?: ""
                    apellidos = snapshot.child("apellidos").getValue(String::class.java) ?: ""
                    saldoPrincipal = snapshot.child("saldo").getValue(Double::class.java) ?: 0.0
                    saldoAhorros = snapshot.child("ahorros").getValue(Double::class.java) ?: 0.0
                    limiteCredito = snapshot.child("limiteCredito").getValue(Double::class.java) ?: 0.0

                    // Una vez cargado todo, preparamos el QR
                    prepararMiQr()

                    isLoading = false
                    alEncontrar(true)
                } else {
                    isLoading = false
                    alEncontrar(false)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                isLoading = false
                alEncontrar(false)
            }
        })
    }
    //GENERAR QR
    // Esta función debe llamarse apenas terminas de cargar los datos del usuario
    fun prepararMiQr() {
        if (phoneNumber.isNotEmpty()) {
            // Generamos el bitmap y lo guardamos en la variable que ya tienes
            qrCodeBitmap.value = generarQrUsuario(phoneNumber)
        }
    }
    // 1. Esta función guarda el número en el celular

    fun guardarSesion(context: Context) {
        val sharedPref = context.getSharedPreferences("NeoPayPrefs", Context.MODE_PRIVATE)
        sharedPref.edit().putString("user_phone", phoneNumber).apply()
    }

    // 2. Esta función busca si ya hay un número guardado al abrir la app
    fun verificarSesionExistente(context: Context) {
        val sharedPref = context.getSharedPreferences("NeoPayPrefs", Context.MODE_PRIVATE)
        val numeroGuardado = sharedPref.getString("user_phone", "")

        if (!numeroGuardado.isNullOrBlank()) {
            this.phoneNumber = numeroGuardado
            // Si hay número, avisamos a la app que el usuario ya está registrado
            verificarUsuarioExistente(numeroGuardado) { existe ->
                if (existe) {
                    this.isRegistered = true
                    cargarHistorialDePorVida() // Cargamos sus movimientos
                }
            }
        }
    }
    // FUNCION DE GUARDAR NUMERO EN EL CELULAR

    fun guardarSesionLocal(context: android.content.Context) {
        val sharedPref = context.getSharedPreferences("NeoPayPrefs", android.content.Context.MODE_PRIVATE)
        sharedPref.edit().putString("user_phone", phoneNumber).apply()
        android.util.Log.d("MEMORIA", "Número $phoneNumber guardado con éxito")
    }
    fun generarQrUsuario(datos: String): android.graphics.Bitmap? {
        if (datos.isEmpty()) return null
        return try {
            val writer = com.google.zxing.qrcode.QRCodeWriter()
            // Generamos la matriz de puntos
            val bitMatrix = writer.encode(datos, com.google.zxing.BarcodeFormat.QR_CODE, 512, 512)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.RGB_565)

            for (x in 0 until width) {
                for (y in 0 until height) {
                    // CORRECCIÓN: Usamos bitMatrix.get(x, y) que devuelve un Boolean puro
                    val esNegro = bitMatrix.get(x, y)
                    bitmap.setPixel(x, y, if (esNegro) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                }
            }
            bitmap
        } catch (e: Exception) {
            null
        }
    }

}