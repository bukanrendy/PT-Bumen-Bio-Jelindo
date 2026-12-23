package com.example.data

import com.example.BuildConfig

object AppConfig {
    val mapsApiKey: String
        get() = try { BuildConfig.MAPS_API_KEY.trim() } catch (_: Exception) { "" }

    val supabaseUrl: String
        get() = try { BuildConfig.SUPABASE_URL.trim().trimEnd('/') } catch (_: Exception) { "" }

    val supabaseAnonKey: String
        get() = try { BuildConfig.SUPABASE_ANON_KEY.trim() } catch (_: Exception) { "" }

    val isMapsConfigured: Boolean
        get() = mapsApiKey.isNotBlank() &&
            !mapsApiKey.startsWith("YOUR_", ignoreCase = true) &&
            !mapsApiKey.startsWith("MY_", ignoreCase = true)

    val isSupabaseConfigured: Boolean
        get() = supabaseUrl.startsWith("https://") &&
            !supabaseUrl.contains("YOUR_PROJECT_REF", ignoreCase = true) &&
            supabaseAnonKey.isNotBlank() &&
            !supabaseAnonKey.startsWith("YOUR_", ignoreCase = true)
}
