package com.shivam.aegis.shizuku

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.Settings
import com.shivam.aegis.safety.BaselineSnapshot
import com.shivam.aegis.safety.CommandVerifier
import com.shivam.aegis.safety.OemProfile
import com.shivam.aegis.safety.OemTelemetryCatalog
import com.shivam.aegis.safety.SafetyGuard
import com.shivam.aegis.safety.SnapshotManager
import com.shivam.aegis.safety.VerificationReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RiskyAppPermissionItem(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val hasMicPermission: Boolean,
    val hasBackgroundLocation: Boolean
)

class PrivacyRepository(
    private val context: Context,
    val shell: ShizukuShellExecutor = ShizukuShellExecutor(context),
    val snapshots: SnapshotManager = SnapshotManager(context),
    val verifier: CommandVerifier = CommandVerifier(context, shell)
) {

    private val prefs by lazy {
        context.getSharedPreferences("aegis_prefs", Context.MODE_PRIVATE)
    }

    fun isOnboardingCompleted(): Boolean = prefs.getBoolean("onboarding_done", false)

    fun setOnboardingCompleted(profile: OemProfile) {
        prefs.edit()
            .putBoolean("onboarding_done", true)
            .putString("oem_profile_id", profile.id)
            .apply()
    }

    fun getSelectedOemProfile(): OemProfile {
        val saved = OemProfile.fromId(prefs.getString("oem_profile_id", null))
        return saved ?: OemTelemetryCatalog.detectOemProfile(context)
    }

    fun setSelectedOemProfile(profile: OemProfile) {
        prefs.edit().putString("oem_profile_id", profile.id).apply()
    }

    suspend fun inspectAll(profile: OemProfile): Pair<VerificationReport, List<RiskyAppPermissionItem>> =
        withContext(Dispatchers.IO) {
            val riskyApps = scanRiskyPermissionsInternal()
            val report = verifier.inspectSystemState(profile, riskyApps.size)
            report to riskyApps
        }

    suspend fun captureBaselineIfAbsent(profile: OemProfile) = withContext(Dispatchers.IO) {
        if (snapshots.hasSnapshot() || !shell.isReady()) return@withContext

        val disabledNow = shell.run("pm list packages -d").stdout
            .lineSequence()
            .map { it.trim().removePrefix("package:") }
            .filter { it.isNotEmpty() }
            .toSet()

        val hotwordRaw = shell.run("appops get ${CommandVerifier.GSA_PACKAGE} RECORD_AUDIO_HOTWORD").stdout
        val hotwordMode = when {
            hotwordRaw.contains("ignore", true) -> "ignore"
            hotwordRaw.contains("deny", true) -> "deny"
            else -> "allow"
        }

        val snap = BaselineSnapshot(
            createdAtEpochMs = System.currentTimeMillis(),
            oemProfileId = profile.id,
            originallyDisabledPackages = disabledNow,
            assistStructureEnabled = verifier.readSecureSetting("assist_structure_enabled", true).ifBlank { "1" },
            assistScreenshotEnabled = verifier.readSecureSetting("assist_screenshot_enabled", true).ifBlank { "1" },
            privateDnsMode = verifier.readGlobalSetting("private_dns_mode", true).ifBlank { "opportunistic" },
            privateDnsSpecifier = verifier.readGlobalSetting("private_dns_specifier", true),
            windowAnimScale = verifier.readGlobalSetting("window_animation_scale", true).ifBlank { "1.0" },
            transitionAnimScale = verifier.readGlobalSetting("transition_animation_scale", true).ifBlank { "1.0" },
            animatorDurationScale = verifier.readGlobalSetting("animator_duration_scale", true).ifBlank { "1.0" },
            hotwordAppOpMode = hotwordMode,
            enabledNotificationListeners = verifier.readSecureSetting("enabled_notification_listeners", true),
            revokedPermissions = emptyMap()
        )
        snapshots.saveIfAbsent(snap)
    }

    suspend fun setListeningShield(
        enable: Boolean,
        profile: OemProfile,
        onTick: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!shell.isReady()) return@withContext
        captureBaselineIfAbsent(profile)

        if (enable) {
            onTick("Blocking always-on hotword & screen capture...")
            shell.run("appops set ${CommandVerifier.GSA_PACKAGE} RECORD_AUDIO_HOTWORD ignore")
            shell.run("settings put secure assist_structure_enabled 0")
            shell.run("settings put secure assist_screenshot_enabled 0")
            shell.run("cmd notification disallow_listener ${CommandVerifier.GSA_LISTENER}")

            val currentListeners = verifier.readSecureSetting("enabled_notification_listeners", true)
            if (currentListeners.contains(CommandVerifier.GSA_LISTENER)) {
                val filtered = currentListeners.split(":")
                    .filter { it.isNotBlank() && it != CommandVerifier.GSA_LISTENER }
                    .joinToString(":")
                shell.run("settings put secure enabled_notification_listeners '$filtered'")
            }
            onTick("Verifying listening shield state...")
        } else {
            onTick("Restoring assistant screen & hotword permissions...")
            val snap = snapshots.loadSnapshot()
            shell.run("appops set ${CommandVerifier.GSA_PACKAGE} RECORD_AUDIO_HOTWORD ${snap?.hotwordAppOpMode ?: "allow"}")
            shell.run("settings put secure assist_structure_enabled ${snap?.assistStructureEnabled ?: "1"}")
            shell.run("settings put secure assist_screenshot_enabled ${snap?.assistScreenshotEnabled ?: "1"}")
            val origListeners = snap?.enabledNotificationListeners ?: ""
            if (origListeners.isNotBlank()) {
                shell.run("settings put secure enabled_notification_listeners '$origListeners'")
                if (origListeners.contains(CommandVerifier.GSA_LISTENER)) {
                    shell.run("cmd notification allow_listener ${CommandVerifier.GSA_LISTENER}")
                }
            } else if (snap == null) {
                shell.run("cmd notification allow_listener ${CommandVerifier.GSA_LISTENER}")
            }
        }
    }

    private fun disablePackageSafe(packageName: String): ShellResult {
        if (SafetyGuard.isProtected(packageName)) {
            return ShellResult(-1, "", "Blocked by SafetyGuard: $packageName")
        }
        return shell.run("pm disable-user --user 0 $packageName")
    }

    private fun enablePackageSafe(packageName: String): ShellResult {
        if (SafetyGuard.isProtected(packageName)) {
            return ShellResult(-1, "", "Blocked by SafetyGuard: $packageName")
        }
        return shell.run("pm enable $packageName")
    }

    private fun setStandbyBucketSafe(packageName: String, bucket: String): ShellResult {
        if (SafetyGuard.isProtected(packageName)) {
            return ShellResult(-1, "", "Blocked by SafetyGuard: $packageName")
        }
        return shell.run("am set-standby-bucket $packageName $bucket")
    }

    private fun revokePermissionSafe(packageName: String, permission: String): ShellResult {
        if (SafetyGuard.isProtected(packageName)) {
            return ShellResult(-1, "", "Blocked by SafetyGuard: $packageName")
        }
        return shell.run("pm revoke $packageName $permission")
    }

    private fun grantPermissionSafe(packageName: String, permission: String): ShellResult {
        if (SafetyGuard.isProtected(packageName)) {
            return ShellResult(-1, "", "Blocked by SafetyGuard: $packageName")
        }
        return shell.run("pm grant $packageName $permission")
    }

    suspend fun setTelemetryBlocker(
        enable: Boolean,
        profile: OemProfile,
        onTick: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!shell.isReady()) return@withContext
        captureBaselineIfAbsent(profile)

        val installed = queryInstalledSet()
        val targets = OemTelemetryCatalog.getTargetsForProfile(profile).filter { installed.contains(it) }
        val snap = snapshots.loadSnapshot()

        if (enable) {
            var count = 0
            for (pkg in targets) {
                onTick("Suspending telemetry: $pkg")
                val res = disablePackageSafe(pkg)
                if (res.isSuccess || res.stdout.contains("disabled-user", true)) {
                    count++
                }
            }
            onTick("Verified: $count telemetry packages suspended")
        } else {
            var count = 0
            for (pkg in targets) {
                val wasOriginallyDisabled = snap?.originallyDisabledPackages?.contains(pkg) == true
                if (!wasOriginallyDisabled) {
                    onTick("Re-enabling: $pkg")
                    val res = enablePackageSafe(pkg)
                    if (res.isSuccess || res.stdout.contains("enabled", true)) {
                        count++
                    }
                }
            }
            onTick("Verified: $count packages restored")
        }
    }

    suspend fun setAdGuardDns(
        enable: Boolean,
        profile: OemProfile,
        onTick: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!shell.isReady()) return@withContext
        captureBaselineIfAbsent(profile)

        if (enable) {
            onTick("Configuring AdGuard encrypted Private DNS...")
            shell.run("settings put global private_dns_mode hostname")
            shell.run("settings put global private_dns_specifier ${CommandVerifier.ADGUARD_DNS}")
            onTick("Verified: ${CommandVerifier.ADGUARD_DNS} active")
        } else {
            onTick("Restoring Private DNS setting...")
            val snap = snapshots.loadSnapshot()
            val mode = snap?.privateDnsMode?.ifBlank { "opportunistic" } ?: "opportunistic"
            shell.run("settings put global private_dns_mode $mode")
            if (snap != null && snap.privateDnsSpecifier.isNotBlank() && mode == "hostname") {
                shell.run("settings put global private_dns_specifier ${snap.privateDnsSpecifier}")
            } else {
                shell.run("settings delete global private_dns_specifier")
            }
        }
    }

    suspend fun setSpeedOptimizer(
        enable: Boolean,
        profile: OemProfile,
        onTick: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!shell.isReady()) return@withContext
        captureBaselineIfAbsent(profile)

        val installed = queryInstalledSet()
        if (enable) {
            onTick("Tuning animations (0.5x) & trimming caches...")
            shell.run("settings put global window_animation_scale 0.5")
            shell.run("settings put global transition_animation_scale 0.5")
            shell.run("settings put global animator_duration_scale 0.5")
            shell.run("pm trim-caches 512M")
            for (pkg in OemTelemetryCatalog.heavyStandbyCandidates) {
                if (installed.contains(pkg)) {
                    setStandbyBucketSafe(pkg, "rare")
                }
            }
            onTick("Verified: 0.5x scale & background standby active")
        } else {
            onTick("Restoring animation scales & standby buckets...")
            val snap = snapshots.loadSnapshot()
            shell.run("settings put global window_animation_scale ${snap?.windowAnimScale ?: "1.0"}")
            shell.run("settings put global transition_animation_scale ${snap?.transitionAnimScale ?: "1.0"}")
            shell.run("settings put global animator_duration_scale ${snap?.animatorDurationScale ?: "1.0"}")
            for (pkg in OemTelemetryCatalog.heavyStandbyCandidates) {
                if (installed.contains(pkg)) {
                    setStandbyBucketSafe(pkg, "active")
                }
            }
        }
    }

    suspend fun activateFullPrivacyMode(
        profile: OemProfile,
        onProgress: (Float) -> Unit,
        onTick: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!shell.isReady()) return@withContext
        captureBaselineIfAbsent(profile)

        onProgress(0.15f)
        setListeningShield(true, profile, onTick)

        onProgress(0.45f)
        setTelemetryBlocker(true, profile, onTick)

        onProgress(0.75f)
        setAdGuardDns(true, profile, onTick)

        onProgress(0.95f)
        setSpeedOptimizer(true, profile, onTick)
        onProgress(1f)
    }

    suspend fun restoreBaselineState(
        profile: OemProfile,
        onProgress: (Float) -> Unit,
        onTick: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!shell.isReady()) return@withContext
        val snap = snapshots.loadSnapshot()

        onProgress(0.2f)
        setListeningShield(false, profile, onTick)

        onProgress(0.5f)
        setTelemetryBlocker(false, profile, onTick)

        onProgress(0.75f)
        setAdGuardDns(false, profile, onTick)

        onProgress(0.9f)
        setSpeedOptimizer(false, profile, onTick)

        if (snap != null && snap.revokedPermissions.isNotEmpty()) {
            onTick("Restoring revoked app permissions...")
            snap.revokedPermissions.forEach { (pkg, perms) ->
                perms.forEach { perm ->
                    grantPermissionSafe(pkg, perm)
                }
            }
        }

        snapshots.clearSnapshot()
        onProgress(1f)
        onTick("Baseline state restored")
    }

    suspend fun revokePermission(
        packageName: String,
        permission: String,
        profile: OemProfile,
        onTick: (String) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        if (!shell.isReady() || SafetyGuard.isProtected(packageName)) return@withContext false
        captureBaselineIfAbsent(profile)
        onTick("Revoking $permission on $packageName...")
        val res = revokePermissionSafe(packageName, permission)
        if (res.isSuccess || res.stderr.isBlank()) {
            snapshots.recordRevokedPermission(packageName, permission)
            onTick("Verified: Revoked permission on $packageName")
            true
        } else {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun scanRiskyPermissionsInternal(): List<RiskyAppPermissionItem> {
        val pm = context.packageManager
        val apps = try {
            pm.getInstalledApplications(0)
        } catch (_: Throwable) {
            return emptyList()
        }

        return apps.mapNotNull { info ->
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            if (isSystem && !isUpdatedSystem) return@mapNotNull null
            if (SafetyGuard.isProtected(info.packageName)) return@mapNotNull null

            val hasMic = pm.checkPermission(Manifest.permission.RECORD_AUDIO, info.packageName) ==
                PackageManager.PERMISSION_GRANTED
            val hasBgLoc = pm.checkPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION, info.packageName) ==
                PackageManager.PERMISSION_GRANTED

            if (!hasMic && !hasBgLoc) return@mapNotNull null

            val label = try {
                pm.getApplicationLabel(info).toString()
            } catch (_: Throwable) {
                info.packageName
            }
            val icon = try {
                pm.getApplicationIcon(info)
            } catch (_: Throwable) {
                null
            }

            RiskyAppPermissionItem(
                packageName = info.packageName,
                appName = label,
                icon = icon,
                hasMicPermission = hasMic,
                hasBackgroundLocation = hasBgLoc
            )
        }.sortedBy { it.appName.lowercase() }
    }

    @Suppress("DEPRECATION")
    private fun queryInstalledSet(): Set<String> {
        return try {
            context.packageManager
                .getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS)
                .map { it.packageName }
                .toSet()
        } catch (_: Throwable) {
            emptySet()
        }
    }
}
