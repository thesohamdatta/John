package com.john.voiceagent.api

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

/**
 * Token API Response
 */
data class TokenResponse(
    @SerializedName("token") val token: String,
    @SerializedName("url") val url: String,
    @SerializedName("roomName") val roomName: String,
    @SerializedName("expiresIn") val expiresIn: Int,
    @SerializedName("issuedAt") val issuedAt: String
)

/**
 * Token Request
 */
data class TokenRequest(
    @SerializedName("userId") val userId: String,
    @SerializedName("roomName") val roomName: String? = null,
    @SerializedName("userName") val userName: String? = null
)

/**
 * Token API Interface
 */
interface TokenApi {
    @POST("token")
    suspend fun getToken(@Body request: TokenRequest): TokenResponse

    @POST("token/refresh")
    suspend fun refreshToken(@Body request: TokenRequest): TokenResponse
}

/**
 * Token Service
 * Handles token fetching and refresh from backend
 */
class TokenService {
    companion object {
        // TODO: Replace with your actual server URL
        // For local development: use your computer's IP address (not localhost)
        // Example: "http://192.168.1.100:3000/"
        private const val BASE_URL = "http://10.0.2.2:3000/" // Android emulator localhost
    }

    private val api: TokenApi

    init {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        api = retrofit.create(TokenApi::class.java)
    }

    /**
     * Get a new token for joining a room
     */
    suspend fun getToken(
        userId: String,
        roomName: String? = null,
        userName: String? = null
    ): TokenResponse {
        return api.getToken(
            TokenRequest(
                userId = userId,
                roomName = roomName,
                userName = userName
            )
        )
    }

    /**
     * Refresh an existing token
     */
    suspend fun refreshToken(
        userId: String,
        roomName: String
    ): TokenResponse {
        return api.refreshToken(
            TokenRequest(
                userId = userId,
                roomName = roomName
            )
        )
    }
}
