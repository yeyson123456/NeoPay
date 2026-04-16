package com.example.neopay

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.* // Soluciona error en HttpResponse
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.UUID // Soluciona error en UUID si lo usas

object OperadoraAPIService {

    private val httpClient = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private const val CLIENT_ID = "TU_CLIENT_ID"
    private const val CLIENT_SECRET = "TU_CLIENT_SECRET"

    private suspend fun obtenerTokenReloadly(): String {
        return try {
            val response: HttpResponse = httpClient.post("https://auth.reloadly.com/oauth/token") {
                contentType(ContentType.Application.Json)
                // Usamos setBody directamente
                setBody(mapOf(
                    "client_id" to CLIENT_ID,
                    "client_secret" to CLIENT_SECRET,
                    "grant_type" to "client_credentials",
                    "audience" to "https://topups.reloadly.com"
                ))
            }
            val data: Map<String, String> = response.body()
            data["access_token"] ?: ""
        } catch (e: Exception) { "" }
    }

    suspend fun consultarNumero(numero: String): ConsultaNumeroResponse = withContext(Dispatchers.IO) {
        return@withContext try {
            val token = obtenerTokenReloadly()
            if (token.isEmpty()) throw Exception("No se pudo obtener el token")

            val response: HttpResponse = httpClient.get("https://topups.reloadly.com/operators/auto-detect/phone/$numero/countries/PE") {
                headers {
                    append("Authorization", "Bearer $token")
                    append("Accept", "application/com.reloadly.topups-v1+json")
                }
            }

            if (response.status == HttpStatusCode.OK) {
                val operatorData: ReloadlyOperator = response.body()

                // IMPORTANTE: Aquí llenamos TODOS los campos que tu clase exige
                ConsultaNumeroResponse(
                    exito = true,
                    mensaje = "Operadora detectada: ${operatorData.name}",
                    esPrepago = true,
                    esPostpago = false,
                    deudaPendiente = null,
                    nombreTitular = null,
                    planActual = "Prepago ${operatorData.name}",
                    operadoraId = operatorData.operatorId
                )
            } else {
                ConsultaNumeroResponse(
                    exito = false,
                    mensaje = "Número no soportado",
                    esPrepago = false,
                    esPostpago = false
                )
            }
        } catch (e: Exception) {
            ConsultaNumeroResponse(
                exito = false,
                mensaje = "Error: ${e.localizedMessage}",
                esPrepago = false,
                esPostpago = false
            )
        }
    }

    // Función para procesar la recarga (Faltaba para que RechargePanel no de error)
    suspend fun procesarRecarga(numero: String, monto: Double, operadoraId: Int): ResultadoTransaccion = withContext(Dispatchers.IO) {
        try {
            // Aquí iría la lógica de pago real de Reloadly
            kotlinx.coroutines.delay(1500)
            ResultadoTransaccion(
                exitoso = true,
                mensaje = "Recarga enviada",
                codigoOperacion = "REC-${UUID.randomUUID().toString().take(8).uppercase()}"
            )
        } catch (e: Exception) {
            ResultadoTransaccion(exitoso = false, mensaje = e.message ?: "Error")
        }
    }
}