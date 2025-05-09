package com.lonecode.data

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {
    private const val BASE_URL = "http://192.168.174.27:5000/" // Flask local IP

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // Use Level.BASIC or Level.NONE for production
        level = HttpLoggingInterceptor.Level.BODY // Use BODY for debugging ONLY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        // --- Increase Timeouts ---
        .connectTimeout(30, TimeUnit.SECONDS)    // Time to establish connection (default is 10s)
        .readTimeout(180, TimeUnit.SECONDS)   // *** Time waiting for data AFTER connection (Increase significantly - e.g., 2 minutes) ***
        .writeTimeout(60, TimeUnit.SECONDS)   // Time waiting to send data (Increase if sending large files/requests)
        // -------------------------
        .build()


    val api: TimetableApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient) // Use the client with custom timeouts
            .addConverterFactory(GsonConverterFactory.create()) // Use Gson converter
            .build()
            .create(TimetableApi::class.java)
    }

}
