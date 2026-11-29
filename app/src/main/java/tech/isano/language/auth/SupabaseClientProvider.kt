package tech.isano.language.auth

import tech.isano.language.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

/**
 * Single Supabase client for app authentication and user-scoped services.
 *
 * Configuration is supplied through local Gradle properties or CI secrets:
 * SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY. Never put a service-role key here.
 */
object SupabaseClientProvider {
    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.isNotBlank() &&
            BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    val client: SupabaseClient? by lazy {
        if (!isConfigured) {
            null
        } else {
            createSupabaseClient(
                supabaseUrl = BuildConfig.SUPABASE_URL,
                supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
            ) {
                install(Auth) {
                    host = "login-callback"
                    scheme = "p2planguage"
                }
                install(Realtime)
                install(Storage)
                install(Functions)
                install(Postgrest)
            }
        }
    }
}
