package com.example.project.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

data class LoginRequest(val email: String, val password: String)

data class RegisterRequest(
    val email: String,
    val password: String,
    val confirm_password: String,
    val telephone: String
)

data class GameRequest(val student_id: String, val puzzle_state: String, val history: String)

data class ApiResponse(val status: String?, val message: String)

interface ApiService {
    @POST("/api/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse>

    @POST("/api/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse>

    @POST("/api/sendendgame")
    suspend fun submitGame(@Body request: GameRequest): Response<ApiResponse>
}
