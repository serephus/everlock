package dev.serephus.everlock.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

interface TtlockApi {

    @FormUrlEncoded
    @POST("oauth2/token")
    suspend fun login(
        @Field("clientId") clientId: String,
        @Field("clientSecret") clientSecret: String,
        @Field("username") username: String,
        @Field("password") password: String,
    ): TokenResponse

    @GET("v3/key/list")
    suspend fun keyList(
        @Query("clientId") clientId: String,
        @Query("accessToken") accessToken: String,
        @Query("pageNo") pageNo: Int,
        @Query("pageSize") pageSize: Int,
        @Query("date") date: Long,
    ): KeyListResponse

    @FormUrlEncoded
    @POST("v3/lock/updateElectricQuantity")
    suspend fun updateElectricQuantity(
        @Field("clientId") clientId: String,
        @Field("accessToken") accessToken: String,
        @Field("lockId") lockId: Int,
        @Field("electricQuantity") electricQuantity: Int,
        @Field("date") date: Long,
    ): SimpleResponse

    @FormUrlEncoded
    @POST("v3/lockRecord/upload")
    suspend fun uploadRecords(
        @Field("clientId") clientId: String,
        @Field("accessToken") accessToken: String,
        @Field("lockId") lockId: Int,
        @Field("records") records: String,
        @Field("date") date: Long,
    ): SimpleResponse
}

object TtlockApiFactory {
    fun create(): TtlockApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(TtlockConfig.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TtlockApi::class.java)
    }
}

class TtlockException(message: String) : Exception(message)
