package com.unruffled.unruffledtryon_1.fragments
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.Path
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object FashionAIApiClient {
    private const val BASE_URL = "https://api.fashn.ai/v1/" // Change to correct URL
    private const val API_KEY="fa-vSgT65GRMdDL-D21Da0F4OMXDeflkG2uVQmF3"
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS) // increase connect timeout
        .readTimeout(60, TimeUnit.SECONDS)    // increase read timeout
        .writeTimeout(60, TimeUnit.SECONDS)   // increase write timeout
        .build()

    val api: FashnaiApi by lazy {

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FashnaiApi::class.java)
    }
    interface FashnaiApi{
        @Headers(
            "Authorization: Bearer $API_KEY",
            "Content-Type: application/json"
        )
        @GET("status/{prediction_id_1}")
        suspend fun getResponse(@Path("prediction_id_1") predictionId: String): Response<ApiGenResponse>

        @Headers(
            "Authorization: Bearer $API_KEY",
            "Accept: application/json"
        )
        @POST("run")
        suspend fun sendFashionAIPost(@Body apiRequest: APIRequest): Response<ApiResponse>
    }
}
//{
//    "id": "123a87r9-4129-4bb3-be18-9c9fb5bd7fc1-u1",
//    "status": "processing",
//    "error": null
//}
//{
//    "id": "123a87r9-4129-4bb3-be18-9c9fb5bd7fc1-u1",
//    "status": "completed",
//    "output": [
//    "https://cdn.staging.fashn.ai/123a87r9-4129-4bb3-be18-9c9fb5bd7fc1-u1/output_0.png"
//    ],
//    "error": null
//}

data class APIRequest(
    val model_name:String,
    val inputs: RequestInput

)

data class RequestInput(
    val model_image: String,
    val garment_image: String,
    val category: String
)
data class ApiResponse(
    val id: String,
    val error: FashionAiApiError
)
data class ApiGenResponse(
    val id:String,
    val status:String,
    val output : MutableList<String>,
    val error: FashionAiApiError
)
data class FashionAiApiError(
    val name: String,
    val message:String
)