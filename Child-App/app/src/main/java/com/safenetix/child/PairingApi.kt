
package com.safenetix.child

import com.safenetix.child.BuildConfig
import retrofit2.http.Header
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.Path

interface PairingApi {

    @POST("api/devices/pair/")
    suspend fun pairDevice(
        @Body request: DevicePairRequest
    ): Response<DevicePairResponse>
}

interface CommunicationApi {

    @POST("api/communications/")
    suspend fun sendCommunication(
        @Header("Authorization") authorization: String,
        @Header("X-Device-ID") deviceId: String,
        @Body request: CommunicationCreateRequest
    ): Response<CommunicationCreateResponse>
}

interface ChildDetailsApi {

    @GET("api/devices/children/{child_id}/")
    suspend fun getPairedChildDetails(
        @Header("Authorization") authorization: String,
        @Header("X-Device-ID") deviceId: String,
        @Path("child_id") childId: Int
    ): Response<ChildDetailsResponse>
}

object ApiClient {

    private const val BASE_URL = BuildConfig.BACKEND_URL

    val pairingApi: PairingApi by lazy {
        retrofit2.Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(
                retrofit2.converter.gson.GsonConverterFactory.create()
            )
            .build()
            .create(PairingApi::class.java)
    }

    val communicationApi: CommunicationApi by lazy {
        retrofit2.Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(
                retrofit2.converter.gson.GsonConverterFactory.create()
            )
            .build()
            .create(CommunicationApi::class.java)
    }

    val childDetailsApi: ChildDetailsApi by lazy {
        retrofit2.Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(
                retrofit2.converter.gson.GsonConverterFactory.create()
            )
            .build()
            .create(ChildDetailsApi::class.java)
    }
}
