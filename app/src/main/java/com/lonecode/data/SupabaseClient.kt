package com.lonecode.data


import com.russhwolf.settings.BuildConfig
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage


object SupabaseClient {

    private const val SUPABASE_URL = com.lonecode.BuildConfig.SUPABASE_URL
    private const val SUPABASE_API_KEY = com.lonecode.BuildConfig.SUPABASE_ANON_KEY

    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_API_KEY
    ) {
        install(Auth){
            autoLoadFromStorage = true
            alwaysAutoRefresh = true
        }
        install(Postgrest)
        install(Storage)
    }


    val auth = client.auth
    val database = client.postgrest
    val storage = client.storage


}
