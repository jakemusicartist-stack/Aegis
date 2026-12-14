package com.shivam.aegis.safety

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

enum class OemProfile(
    val id: String,
    val displayName: String,
    val uiSkinName: String,
    val subtitle: String
) {
    SAMSUNG(
        id = "samsung",
        displayName = "Samsung",
        uiSkinName = "One UI",
        subtitle = "Targets Samsung diagnostics, Push, GOS & Universal Google telemetry"
    ),
    XIAOMI(
        id = "xiaomi",
        displayName = "Xiaomi / POCO / Redmi",
        uiSkinName = "HyperOS / MIUI",
        subtitle = "Targets MSA ads, Analytics, Daemon, Joyose & Google telemetry"
    ),
    OPLUS(
        id = "oplus",
        displayName = "OnePlus / OPPO / Realme",
        uiSkinName = "OxygenOS / ColorOS",
        subtitle = "Targets HeyTap, Oplus LogKit, Glance & Universal Google telemetry"
    ),
    VIVO(
        id = "vivo",
        displayName = "Vivo / iQOO",
        uiSkinName = "Funtouch / OriginOS",
        subtitle = "Targets Vivo ABE, iQOO logsystem & Universal Google telemetry"
    ),
    PIXEL_AOSP(
        id = "aosp",
        displayName = "Pixel / Motorola / Nothing / AOSP",
        uiSkinName = "Stock Android",
        subtitle = "Targets Universal Google telemetry, Diagnostics & Partner bloat"
    );

    companion object {
        fun fromId(id: String?): OemProfile? = entries.firstOrNull { it.id == id }
    }
}

object OemTelemetryCatalog {

    private val universalGoogleTargets = listOf(
        "com.google.android.feedback",
        "com.google.android.gms.location.history",
        "com.google.android.devicediagnostics",
        "com.android.devicediagnostics",
        "com.google.android.as",
        "com.google.android.as.oss",
        "com.google.android.apps.turbo",
        "com.google.android.partnersetup",
        "com.google.mainline.telemetry",
        "com.google.android.adservices.api"
    )

    private val facebookStubTargets = listOf(
        "com.facebook.system",
        "com.facebook.appmanager",
        "com.facebook.services"
    )

    private val samsungTargets = listOf(
        "com.samsung.android.daagent",
        "com.samsung.android.da.daagent",
        "com.samsung.android.dsms",
        "com.sec.android.diagmonagent",
        "com.samsung.android.mobileservice",
        "com.samsung.android.scpm",
        "com.sec.android.iaft",
        "com.wssyncmldm",
        "com.sec.android.soagent",
        "com.samsung.android.dqagent",
        "com.sec.spp.push",
        "com.sec.android.CcInfo",
        "com.sec.android.app.setupindiaservicestnc",
        "com.samsung.android.setupindiaservicestnc",
        "com.samsung.android.samsungpositioning",
        "com.samsung.android.intellivoiceservice",
        "com.samsung.android.dynamiclock",
        "com.hiya.star",
        "com.samsung.android.app.storyservice",
        "com.samsung.storyservice",
        "com.samsung.android.game.gos",
        "com.samsung.android.app.dressroom",
        "com.samsung.android.app.parentalcare",
        "com.samsung.android.widget.pictureframe"
    )

    private val xiaomiTargets = listOf(
        "com.miui.analytics",
        "com.miui.msa.global",
        "com.miui.systemAdSolution",
        "com.miui.daemon",
        "com.xiaomi.joyose",
        "com.miui.bugreport",
        "com.miui.hybrid",
        "com.miui.yellowpage",
        "com.xiaomi.mipicks",
        "com.miui.miservice"
    ) + facebookStubTargets

    private val oplusTargets = listOf(
        "com.heytap.mcs",
        "com.oplus.logkit",
        "com.coloros.logkit",
        "com.oplus.crashbox",
        "com.heytap.browser",
        "com.glance.internet",
        "com.oppo.ota",
        "com.nearme.statistics.rom",
        "com.oplus.stdsp"
    ) + facebookStubTargets

    private val vivoTargets = listOf(
        "com.vivo.abe",
        "com.bbk.iqoo.logsystem",
        "com.vivo.daemonService",
        "com.vivo.appstore",
        "com.vivo.easyshare",
        "com.vivo.hiboard"
    ) + facebookStubTargets

    private val aospTargets = listOf(
        "com.android.traceur",
        "com.google.android.apps.pixel.health",
        "com.google.android.apps.diagnosticstool"
    ) + facebookStubTargets

    fun detectOemProfile(context: Context): OemProfile {
        val mfg = Build.MANUFACTURER.lowercase()
        val brand = Build.BRAND.lowercase()
        val combined = "$mfg $brand"

        return when {
            combined.contains("samsung") || hasPackage(context, "com.samsung.android.lool") -> OemProfile.SAMSUNG
            combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco") ||
                hasPackage(context, "com.miui.securitycenter") -> OemProfile.XIAOMI
            combined.contains("oneplus") || combined.contains("oppo") || combined.contains("realme") ||
                hasPackage(context, "com.oplus.camera") || hasPackage(context, "com.coloros.safecenter") -> OemProfile.OPLUS
            combined.contains("vivo") || combined.contains("iqoo") ||
                hasPackage(context, "com.vivo.abe") -> OemProfile.VIVO
            else -> OemProfile.PIXEL_AOSP
        }
    }

    fun getDeviceLabel(): String {
        val brand = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL
        return if (model.startsWith(brand, ignoreCase = true)) model else "$brand $model"
    }

    fun getTargetsForProfile(profile: OemProfile): List<String> {
        val raw = when (profile) {
            OemProfile.SAMSUNG -> samsungTargets + universalGoogleTargets
            OemProfile.XIAOMI -> xiaomiTargets + universalGoogleTargets
            OemProfile.OPLUS -> oplusTargets + universalGoogleTargets
            OemProfile.VIVO -> vivoTargets + universalGoogleTargets
            OemProfile.PIXEL_AOSP -> aospTargets + universalGoogleTargets
        }
        return SafetyGuard.filterSafeTargets(raw)
    }

    val heavyStandbyCandidates = SafetyGuard.filterSafeTargets(
        listOf(
            "com.instagram.android",
            "com.flipkart.android",
            "in.amazon.mShop.android.shopping",
            "com.spotify.music",
            "com.snapchat.android",
            "com.pinterest",
            "com.grofers.customerapp"
        )
    )

    @Suppress("DEPRECATION")
    private fun hasPackage(context: Context, pkg: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
