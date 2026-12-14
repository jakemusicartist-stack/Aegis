package com.shivam.aegis.safety

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import com.shivam.aegis.shizuku.ShizukuShellExecutor

data class TelemetryPackageStatus(
    val packageName: String,
    val isInstalled: Boolean,
    val isSuspendedOrDisabled: Boolean
)

data class VerificationReport(
    val listeningShieldActive: Boolean,
    val hotwordIgnored: Boolean,
    val assistScreenOff: Boolean,
    val listenerRemoved: Boolean,
    val telemetryBlocked: Boolean,
    val installedTelemetryCount: Int,
    val suspendedTelemetryCount: Int,
    val telemetryDetails: List<TelemetryPackageStatus>,
    val adGuardDnsActive: Boolean,
    val currentDnsSpecifier: String,
    val speedOptimized: Boolean,
    val animScaleLabel: String,
    val riskyPermissionCount: Int
) {
    val activeModuleCount: Int
        get() = listOf(
            listeningShieldActive,
            telemetryBlocked,
            adGuardDnsActive,
            speedOptimized,
            riskyPermissionCount == 0
        ).count { it }

    val shieldScore: Int
        get() = (activeModuleCount * 20).coerceIn(0, 100)
}

/**
 * Verifies live system state via Shizuku when available, or standard Android read APIs
 * during Audit-Only fallback mode.
 */
class CommandVerifier(
    private val context: Context,
    private val shell: ShizukuShellExecutor
) {
    companion object {
        const val GSA_PACKAGE = "com.google.android.googlequicksearchbox"
        const val GSA_LISTENER =
            "com.google.android.googlequicksearchbox/com.google.android.apps.gsa.notificationlistener.GsaNotificationListenerService"
        const val ADGUARD_DNS = "dns.adguard-dns.com"
    }

    fun inspectSystemState(
        profile: OemProfile,
        riskyAppsCount: Int
    ): VerificationReport {
        val shizukuReady = shell.isReady()

        val assistStruct = readSecureSetting("assist_structure_enabled", shizukuReady)
        val assistScreen = readSecureSetting("assist_screenshot_enabled", shizukuReady)
        val assistScreenOff = assistStruct == "0" && assistScreen == "0"

        val listeners = readSecureSetting("enabled_notification_listeners", shizukuReady)
        val listenerRemoved = !listeners.contains(GSA_LISTENER)

        val hotwordIgnored = if (shizukuReady) {
            val res = shell.run("appops get $GSA_PACKAGE RECORD_AUDIO_HOTWORD")
            res.stdout.contains("ignore", ignoreCase = true) ||
                res.stdout.contains("deny", ignoreCase = true)
        } else {
            false
        }

        val listeningShieldActive = assistScreenOff && listenerRemoved &&
            (!shizukuReady || hotwordIgnored)

        val dnsMode = readGlobalSetting("private_dns_mode", shizukuReady)
        val dnsSpec = readGlobalSetting("private_dns_specifier", shizukuReady)
        val adGuardDnsActive = dnsMode == "hostname" && dnsSpec.equals(ADGUARD_DNS, ignoreCase = true)

        val winScale = readGlobalSetting("window_animation_scale", shizukuReady).toFloatOrNull() ?: 1f
        val transScale = readGlobalSetting("transition_animation_scale", shizukuReady).toFloatOrNull() ?: 1f
        val animScale = readGlobalSetting("animator_duration_scale", shizukuReady).toFloatOrNull() ?: 1f
        val speedOptimized = winScale <= 0.51f && transScale <= 0.51f && animScale <= 0.51f
        val animLabel = "${trimScale(winScale)}x / ${trimScale(transScale)}x / ${trimScale(animScale)}x"

        val targetPkgs = OemTelemetryCatalog.getTargetsForProfile(profile)
        val disabledSet = if (shizukuReady) {
            shell.run("pm list packages -d").stdout
                .lineSequence()
                .map { it.trim().removePrefix("package:") }
                .filter { it.isNotEmpty() }
                .toSet()
        } else {
            emptySet()
        }

        val installedMap = queryAllPackageStates()
        val details = targetPkgs.mapNotNull { pkg ->
            val info = installedMap[pkg]
            if (info == null) {
                null
            } else {
                val isDisabled = disabledSet.contains(pkg) || !info.enabled
                TelemetryPackageStatus(
                    packageName = pkg,
                    isInstalled = true,
                    isSuspendedOrDisabled = isDisabled
                )
            }
        }

        val installedCount = details.size
        val suspendedCount = details.count { it.isSuspendedOrDisabled }
        val telemetryBlocked = installedCount == 0 || suspendedCount >= (installedCount * 0.7f).toInt().coerceAtLeast(1)

        return VerificationReport(
            listeningShieldActive = listeningShieldActive,
            hotwordIgnored = hotwordIgnored,
            assistScreenOff = assistScreenOff,
            listenerRemoved = listenerRemoved,
            telemetryBlocked = telemetryBlocked,
            installedTelemetryCount = installedCount,
            suspendedTelemetryCount = suspendedCount,
            telemetryDetails = details,
            adGuardDnsActive = adGuardDnsActive,
            currentDnsSpecifier = if (dnsSpec.isNotBlank()) dnsSpec else dnsMode.ifBlank { "auto" },
            speedOptimized = speedOptimized,
            animScaleLabel = animLabel,
            riskyPermissionCount = riskyAppsCount
        )
    }

    @Suppress("DEPRECATION")
    private fun queryAllPackageStates(): Map<String, android.content.pm.ApplicationInfo> {
        return try {
            context.packageManager
                .getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS)
                .associateBy { it.packageName }
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    fun readSecureSetting(key: String, useShell: Boolean): String {
        if (useShell) {
            val out = shell.run("settings get secure $key").stdout.trim()
            if (out.isNotEmpty() && out != "null") return out
        }
        return try {
            Settings.Secure.getString(context.contentResolver, key) ?: ""
        } catch (_: Throwable) {
            ""
        }
    }

    fun readGlobalSetting(key: String, useShell: Boolean): String {
        if (useShell) {
            val out = shell.run("settings get global $key").stdout.trim()
            if (out.isNotEmpty() && out != "null") return out
        }
        return try {
            Settings.Global.getString(context.contentResolver, key) ?: ""
        } catch (_: Throwable) {
            ""
        }
    }

    private fun trimScale(v: Float): String {
        return if (v % 1f == 0f) v.toInt().toString() else String.format("%.1f", v)
    }
}
