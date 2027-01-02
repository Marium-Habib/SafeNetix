
package com.safenetix.parent.data.network

import com.safenetix.parent.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {

    private const val BASE_URL = BuildConfig.BACKEND_URL

    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val parentApi: ParentApi by lazy {
        retrofit.create(ParentApi::class.java)
    }
}
