package com.example.pruebaaplicacion1

import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Modelos para el Login
data class LoginRequest(val Usuario: String, val Password: String)
data class LoginResponse(val acceso: Boolean)

interface ApiService {
    @GET("api/clientes")
    fun getClientes(): Call<List<Cliente>>

    @GET("api/clientes/{clave}")
    fun getCliente(@Path("clave") clave: String): Call<Cliente>

    @POST("api/clientes")
    fun insertCliente(@Body cliente: Cliente): Call<Void>

    @PUT("api/clientes/{clave}")
    fun updateCliente(@Path("clave") clave: String, @Body cliente: Cliente): Call<Void>

    @DELETE("api/clientes/{clave}")
    fun deleteCliente(@Path("clave") clave: String): Call<Void>

    // Nuevo endpoint para el Login
    @POST("api/login")
    fun login(@Body request: LoginRequest): Call<LoginResponse>
}