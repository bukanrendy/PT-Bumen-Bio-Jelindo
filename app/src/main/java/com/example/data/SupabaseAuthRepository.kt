package com.example.data

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val Context.supabaseDataStore by preferencesDataStore(name = "bumen_supabase_session")

data class SupabaseSession(
    val userId: String,
    val email: String,
    val displayName: String,
    val role: AppRole,
    val accessToken: String,
    val refreshToken: String
)

class SupabaseAuthRepository(private val context: Context) {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val ROLE = stringPreferencesKey("role")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    }

    val sessionFlow: Flow<SupabaseSession?> = context.applicationContext.supabaseDataStore.data.map { prefs ->
        val uid = prefs[Keys.USER_ID]
        val token = prefs[Keys.ACCESS_TOKEN]
        if (uid.isNullOrBlank() || token.isNullOrBlank()) null
        else SupabaseSession(
            userId = uid,
            email = prefs[Keys.EMAIL].orEmpty(),
            displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
            role = AppRole.fromRaw(prefs[Keys.ROLE]),
            accessToken = token,
            refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty()
        )
    }

    private fun unconfiguredFailure(): Result<Nothing> =
        Result.failure(
            IllegalStateException(
                "Supabase belum dikonfigurasi. Tambahkan SUPABASE_URL dan SUPABASE_ANON_KEY di panel Secrets AI Studio."
            )
        )

    private fun requireConfigured(): Pair<String, String> =
        AppConfig.supabaseUrl to AppConfig.supabaseAnonKey

    private suspend fun persistSession(session: SupabaseSession) {
        context.applicationContext.supabaseDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.DISPLAY_NAME] = session.displayName
            prefs[Keys.ROLE] = session.role.raw
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
        }
    }

    private suspend fun clearSession() {
        context.applicationContext.supabaseDataStore.edit { it.clear() }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<SupabaseSession> =
        withContext(Dispatchers.IO) {
            if (!AppConfig.isSupabaseConfigured) return@withContext unconfiguredFailure()
            try {
                val (baseUrl, anonKey) = requireConfigured()
                val bodyJson = JSONObject().apply {
                    put("email", email.trim())
                    put("password", password)
                }
                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/token?grant_type=password")
                    .addHeader("apikey", anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(bodyJson.toString().toRequestBody(jsonMedia))
                    .build()

                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val msg = parseSupabaseError(raw, "Email atau kata sandi salah.")
                        return@withContext Result.failure(IllegalStateException(msg))
                    }
                    val session = parseSessionResponse(raw, baseUrl, anonKey)
                        ?: return@withContext Result.failure(IllegalStateException("Respons login Supabase tidak lengkap."))
                    persistSession(session)
                    Result.success(session)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SupabaseAuth", "signIn failed", e)
                Result.failure(e)
            }
        }

    suspend fun signUpWithEmail(
        email: String,
        password: String,
        fullName: String,
        requestedRole: AppRole
    ): Result<SupabaseSignUpOutcome> = withContext(Dispatchers.IO) {
        if (!AppConfig.isSupabaseConfigured) return@withContext unconfiguredFailure()
        try {
            val (baseUrl, anonKey) = requireConfigured()
            // Prevent client self-assigning admin role; admin is assigned in Supabase DB/trigger.
            val safeRole = if (requestedRole == AppRole.DRIVER) AppRole.DRIVER else AppRole.CUSTOMER
            val bodyJson = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
                put(
                    "data",
                    JSONObject().apply {
                        put("full_name", fullName.trim().ifBlank { email.substringBefore("@") })
                        put("role", safeRole.raw)
                    }
                )
            }
            val req = Request.Builder()
                .url("$baseUrl/auth/v1/signup")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonMedia))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = parseSupabaseError(raw, "Gagal mendaftarkan akun.")
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val parsed = parseSessionResponse(raw, baseUrl, anonKey)
                if (parsed != null) {
                    persistSession(parsed)
                    Result.success(SupabaseSignUpOutcome.SignedIn(parsed))
                } else {
                    Result.success(
                        SupabaseSignUpOutcome.ConfirmationRequired(
                            "Pendaftaran berhasil! Silakan verifikasi email Anda melalui tautan dari Supabase lalu masuk."
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("SupabaseAuth", "signUp failed", e)
            Result.failure(e)
        }
    }

    suspend fun refreshIfNeeded(): SupabaseSession? = withContext(Dispatchers.IO) {
        val current = sessionFlow.first() ?: return@withContext null
        if (!AppConfig.isSupabaseConfigured || current.refreshToken.isBlank()) return@withContext current
        try {
            val (baseUrl, anonKey) = requireConfigured()
            val bodyJson = JSONObject().apply { put("refresh_token", current.refreshToken) }
            val req = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=refresh_token")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    if (resp.code == 400 || resp.code == 401) clearSession()
                    return@withContext null
                }
                val raw = resp.body?.string().orEmpty()
                val updated = parseSessionResponse(raw, baseUrl, anonKey) ?: return@withContext current
                persistSession(updated)
                updated
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            current
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (!AppConfig.isSupabaseConfigured) return@withContext unconfiguredFailure()
        try {
            val (baseUrl, anonKey) = requireConfigured()
            val bodyJson = JSONObject().apply { put("email", email.trim()) }
            val req = Request.Builder()
                .url("$baseUrl/auth/v1/recover")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException(parseSupabaseError(raw, "Gagal mengirim email reset kata sandi."))
                    )
                }
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateLocalRole(role: AppRole) {
        context.applicationContext.supabaseDataStore.edit { prefs ->
            prefs[Keys.ROLE] = role.raw
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val current = sessionFlow.first()
        if (current != null && AppConfig.isSupabaseConfigured) {
            try {
                val (baseUrl, anonKey) = requireConfigured()
                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/logout")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer ${current.accessToken}")
                    .post("{}".toRequestBody(jsonMedia))
                    .build()
                client.newCall(req).execute().close()
            } catch (_: Exception) {
                // Always clear local session even if offline
            }
        }
        clearSession()
    }

    private fun parseSessionResponse(raw: String, baseUrl: String, anonKey: String): SupabaseSession? {
        val json = try { JSONObject(raw) } catch (_: Exception) { return null }
        val accessToken = json.optString("access_token")
        val refreshToken = json.optString("refresh_token")
        val userObj = json.optJSONObject("user") ?: return null
        if (accessToken.isBlank()) return null

        val userId = userObj.optString("id")
        val email = userObj.optString("email")
        val userMeta = userObj.optJSONObject("user_metadata")
        val appMeta = userObj.optJSONObject("app_metadata")
        val displayName = userMeta?.optString("full_name")
            ?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").ifBlank { "Pengguna BBJ" }

        // Resolve role from Supabase profiles table first, then app_metadata, then user_metadata
        val profileRole = fetchProfileRole(baseUrl, anonKey, accessToken, userId)
        val rawRole = profileRole
            ?: appMeta?.optString("role")?.takeIf { it.isNotBlank() }
            ?: userMeta?.optString("role")?.takeIf { it.isNotBlank() }
            ?: if (email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) AppRole.ADMIN.raw else AppRole.CUSTOMER.raw

        return SupabaseSession(
            userId = userId,
            email = email,
            displayName = displayName,
            role = AppRole.fromRaw(rawRole),
            accessToken = accessToken,
            refreshToken = refreshToken
        )
    }

    private fun fetchProfileRole(baseUrl: String, anonKey: String, accessToken: String, userId: String): String? {
        return try {
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/profiles?id=eq.$userId&select=role&limit=1")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.string().orEmpty()
                val arr = JSONArray(raw)
                if (arr.length() > 0) arr.getJSONObject(0).optString("role").takeIf { it.isNotBlank() }
                else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseSupabaseError(raw: String, fallback: String): String {
        return try {
            val json = JSONObject(raw)
            json.optString("msg")
                .ifBlank { json.optString("error_description") }
                .ifBlank { json.optString("message") }
                .ifBlank { fallback }
        } catch (_: Exception) {
            fallback
        }
    }
}

sealed interface SupabaseSignUpOutcome {
    data class SignedIn(val session: SupabaseSession) : SupabaseSignUpOutcome
    data class ConfirmationRequired(val message: String) : SupabaseSignUpOutcome
}
