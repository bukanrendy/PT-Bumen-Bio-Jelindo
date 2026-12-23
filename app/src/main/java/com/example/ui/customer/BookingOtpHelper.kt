package com.example.ui.customer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import com.example.data.buildWhatsAppUrl
import com.example.data.normalizeCustomerPhone
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

private val REF_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
private val secureRandom = SecureRandom()

fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Generates a non-predictable session reference code (e.g. WA-4K8M2P) for
 * user-initiated WhatsApp verification with PT Bumen Bio Jelindo admin.
 */
fun generateWhatsAppVerificationRef(): String {
    val code = buildString {
        repeat(6) {
            append(REF_ALPHABET[secureRandom.nextInt(REF_ALPHABET.length)])
        }
    }
    return "WA-$code"
}

/**
 * Opens WhatsApp with a pre-filled verification request to PT Bumen Bio Jelindo admin
 * without displaying the admin phone number in the app UI.
 */
fun launchWhatsAppVerificationRequest(
    context: Context,
    adminWhatsapp: String,
    customerName: String,
    customerWhatsapp: String,
    refCode: String
): Boolean {
    val safeName = customerName.trim().ifBlank { "Pelanggan" }
    val safePhone = customerWhatsapp.trim()
    val message = buildString {
        appendLine("Halo Admin PT Bumen Bio Jelindo,")
        appendLine("Saya ingin verifikasi nomor WhatsApp untuk pemesanan penjemputan minyak jelantah.")
        appendLine("• Nama: $safeName")
        appendLine("• Nomor WA: $safePhone")
        appendLine("• Kode Ref: $refCode")
        append("Mohon bantu konfirmasi verifikasi akun saya. Terima kasih.")
    }
    val url = buildWhatsAppUrl(adminWhatsapp, message)
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        true
    } catch (_: Exception) {
        false
    }
}

internal const val OTP_UNAVAILABLE_MESSAGE =
    "OTP SMS belum aktif di server saat ini. Gunakan Verifikasi via WhatsApp di atas — admin akan memverifikasi nomor Anda dengan cepat."

@Volatile
private var phoneAuthProviderUnavailable: Boolean = false

fun isPhoneAuthUnavailable(): Boolean = phoneAuthProviderUnavailable

/**
 * Sends a real SMS OTP via Firebase Phone Auth.
 * Never fabricates a mock OTP code; if Phone Auth or reCAPTCHA is not configured on Firebase Console
 * (e.g. status 17006 / ERROR_OPERATION_NOT_ALLOWED), reports an honest status and suppresses repeat
 * failed requests for the current app session so the order safely proceeds to manual admin verification.
 */
fun sendPhoneOtp(
    activity: Activity,
    rawWhatsapp: String,
    onCodeSent: (verificationId: String) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (message: String, isServiceUnavailable: Boolean) -> Unit
) {
    val digits = normalizeCustomerPhone(rawWhatsapp)
    if (digits.length < 10) {
        onError("Masukkan nomor WhatsApp aktif yang valid terlebih dahulu.", false)
        return
    }
    if (phoneAuthProviderUnavailable) {
        onError(OTP_UNAVAILABLE_MESSAGE, true)
        return
    }
    val e164 = "+$digits"
    try {
        val options = PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
            .setPhoneNumber(e164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    onAutoVerified()
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    val errorCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
                    val msg = e.message.orEmpty()
                    val isConfigUnavailable = errorCode in listOf(
                        "ERROR_OPERATION_NOT_ALLOWED",
                        "ERROR_BILLING_NOT_ENABLED",
                        "ERROR_APP_NOT_AUTHORIZED",
                        "ERROR_INVALID_APP_CREDENTIAL",
                        "ERROR_CAPTCHA_CHECK_FAILED",
                        "ERROR_MISSING_CLIENT_IDENTIFIER"
                    ) || listOf(
                        "17006",
                        "operation is not allowed",
                        "not enabled",
                        "billing",
                        "recaptcha",
                        "captcha",
                        "not authorized",
                        "sms unable to be sent"
                    ).any { token -> msg.contains(token, ignoreCase = true) }

                    if (isConfigUnavailable) {
                        phoneAuthProviderUnavailable = true
                        onError(OTP_UNAVAILABLE_MESSAGE, true)
                    } else {
                        onError(
                            "OTP gagal dikirim. Periksa koneksi internet Anda, atau lanjutkan dengan verifikasi manual admin.",
                            false
                        )
                    }
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    onCodeSent(verificationId)
                }
            })
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    } catch (_: Exception) {
        phoneAuthProviderUnavailable = true
        onError(OTP_UNAVAILABLE_MESSAGE, true)
    }
}

fun verifyPhoneOtpCode(
    verificationId: String,
    smsCode: String,
    onResult: (verified: Boolean, message: String) -> Unit
) {
    val cleanCode = smsCode.filter(Char::isDigit)
    if (cleanCode.length < 6) {
        onResult(false, "Masukkan 6 digit kode OTP dari SMS.")
        return
    }
    val auth = FirebaseAuth.getInstance()
    val user = auth.currentUser
    if (user == null) {
        onResult(false, "Sesi login berakhir. Silakan masuk kembali.")
        return
    }
    try {
        val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
        // Link phone credential without disturbing the active Google sign-in session
        user.linkWithCredential(credential)
            .addOnSuccessListener {
                onResult(true, "Nomor WhatsApp berhasil terverifikasi OTP!")
            }
            .addOnFailureListener { e ->
                val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
                if (code == "ERROR_PROVIDER_ALREADY_LINKED" || code == "ERROR_CREDENTIAL_ALREADY_IN_USE") {
                    onResult(true, "Nomor telepon terkonfirmasi pada akun Firebase.")
                } else {
                    onResult(false, "Kode OTP tidak cocok atau kedaluwarsa. Periksa kembali SMS Anda.")
                }
            }
    } catch (_: Exception) {
        onResult(false, "Gagal memvalidasi kode OTP.")
    }
}
