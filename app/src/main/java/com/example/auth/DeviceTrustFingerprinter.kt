package com.example.auth

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import java.security.MessageDigest
import java.util.Locale

data class DeviceTrustSnapshot(
    val fingerprintHash: String,
    val deviceLabel: String,
    val networkSignature: String,
    val simCountryTag: String
)

/**
 * Play-Policy compliant privacy-safe device fingerprinting for promo-code abuse prevention.
 * Uses Android Settings.Secure.ANDROID_ID (app-scoped since Android 8.0), hardware build profile,
 * active transport signature, and non-privileged SIM ISO/operator tags hashed via SHA-256.
 * Never accesses restricted IMEI, IMSI, or READ_PHONE_STATE identifiers.
 */
object DeviceTrustFingerprinter {

    @SuppressLint("HardwareIds")
    fun capture(context: Context): DeviceTrustSnapshot {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "fallback_device" }

        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val deviceLabel = listOf(manufacturer, model)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "Android Device" }
            .take(48)

        val simCountryTag = runCatching {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val iso = tm?.simCountryIso?.uppercase(Locale.US).orEmpty()
            val operator = tm?.networkOperatorName?.trim().orEmpty()
            when {
                iso.isNotBlank() && operator.isNotBlank() -> "$iso • $operator"
                iso.isNotBlank() -> "SIM $iso"
                else -> "SIM IN-AUTO"
            }
        }.getOrDefault("SIM IN-AUTO").take(36)

        val transportLabel = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            when {
                caps == null -> "Offline/Unknown"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "4G/5G Cellular"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Mobile Net"
            }
        }.getOrDefault("Mobile Net")

        val rawSeed = listOf(
            "apnirasoi_fp_v1",
            androidId,
            Build.BRAND.orEmpty(),
            Build.DEVICE.orEmpty(),
            Build.HARDWARE.orEmpty(),
            Build.BOARD.orEmpty()
        ).joinToString("|")

        val digestHex = sha256Hex(rawSeed).take(32)
        val firestoreSafeId = "dev_$digestHex"

        return DeviceTrustSnapshot(
            fingerprintHash = firestoreSafeId,
            deviceLabel = deviceLabel,
            networkSignature = "$transportLabel • $simCountryTag".take(64),
            simCountryTag = simCountryTag
        )
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(String.format(Locale.US, "%02x", b))
        }
        return sb.toString()
    }
}
