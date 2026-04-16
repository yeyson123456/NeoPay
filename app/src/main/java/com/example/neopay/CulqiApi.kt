import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

// Esta es la estructura real de un recibo en Perú según las pasarelas
data class CulqiResponse(
    val amount: Int,          // Monto en céntimos (ej: 10500 = S/ 105.00)
    val description: String,  // Ej: "Pago de Luz - Enel"
    val date_expire: String,  // Fecha real de vencimiento
    val status: String        // "PENDING" o "PAID"
)

interface CulqiApi {
    @GET("v1/services/search")
    suspend fun buscarRecibo(
        @Header("Authorization") token: String,
        @Query("query") codigo: String
    ): Response<CulqiResponse>
}