package com.example.neopay

import java.util.*
import kotlinx.serialization.Serializable

// ==========================================
// ENUMS PRINCIPALES
// ==========================================

enum class TipoMovimiento {
    INGRESO,
    EGRESO
}

enum class CategoriaMovimiento {
    TRANSFERENCIA,
    SERVICIOS,
    RECARGAS,
    PRESTAMO,
    COMPRAS,
    OTROS
}

enum class TipoTarjeta {
    DEBITO,
    CREDITO,
    PREPAGO
}

// ==========================================
// MODELOS PARA RECARGAS (RELOADLY)
// ==========================================

data class ConsultaNumeroResponse(
    val exito: Boolean,
    val mensaje: String,
    val esPrepago: Boolean = true,
    val esPostpago: Boolean = false,
    val deudaPendiente: Double? = null,
    val nombreTitular: String? = null,
    val planActual: String? = null,
    val operadoraId: Int? = null
)

@Serializable
data class ReloadlyOperator(
    val operatorId: Int,
    val name: String,
    val bundle: Boolean,
    val data: Boolean,
    val pin: Boolean,
    val country: ReloadlyCountry
)

@Serializable
data class ReloadlyCountry(
    val isoName: String,
    val name: String
)

@Serializable
data class ReloadlyTopupResponse(
    val transactionId: Long,
    val status: String,
    val transactionDate: String,
    val deliveredAmount: Double,
    val deliveredAmountCurrencyCode: String,
    val operatorName: String
)

// ==========================================
// MODELOS DE NEGOCIO (NEOPAY)
// ==========================================

data class Movimiento(
    val id: String = "",
    val concepto: String = "",
    val monto: Double = 0.0,
    val fecha: Long = 0L, // Representa el timestamp (System.currentTimeMillis())
    val tipo: TipoMovimiento = TipoMovimiento.INGRESO,
    val destinatario: String = "",
    val numeroDestino: String = "",
    val categoria: CategoriaMovimiento = CategoriaMovimiento.OTROS,
    val mensaje: String = ""
)

data class Contacto(
    val telefono: String,
    val nombre: String,
    val inicial: String = if (nombre.isNotEmpty()) nombre.take(1).uppercase() else "?",
    val esFavorito: Boolean = false
)

data class Servicio(
    val nombre: String,
    val referencia: String,
    val icono: String,
    val montoSugerido: Double = 0.0
)

data class Tarjeta(
    val numeroTarjeta: String,
    val tipo: TipoTarjeta,
    val nombreTitular: String,
    val fechaVencimiento: String,
    val cvv: String = "",
    val bancoEmisor: String
)

data class ResultadoTransaccion(
    val exitoso: Boolean,
    val mensaje: String,
    val codigoOperacion: String = UUID.randomUUID().toString().take(8).uppercase(),
    val movimiento: Movimiento? = null
) {
    // Alias para mantener compatibilidad con llamadas a .exito
    val exito: Boolean get() = exitoso
}