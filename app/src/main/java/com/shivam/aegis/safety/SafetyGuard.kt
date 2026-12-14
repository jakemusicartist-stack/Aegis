package com.shivam.aegis.safety

import android.util.Log

/**
 * Immutable safety barrier ensuring core Android, OEM launchers/frameworks,
 * telephony/SMS/OTP, biometrics, Play Services, Gemini, and Banking/UPI apps
 * can never be disabled or revoked by any module.
 */
object SafetyGuard {

    private const val TAG = "AegisSafetyGuard"

    private val exactProtectedPackages = setOf(
        // Self & Shizuku
        "com.shivam.aegis",
        "moe.shizuku.privileged.api",

        // Core Android & UI
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.bluetooth",
        "com.android.nfc",
        "com.android.webview",
        "com.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.android.se",
        "com.android.shell",

        // Google Core & User-Kept AI (Gemini)
        "com.android.vending",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.google.android.webview",
        "com.google.android.packageinstaller",
        "com.google.android.permissioncontroller",
        "com.google.android.apps.bard",
        "com.google.android.apps.messaging",
        "com.google.android.dialer",
        "com.google.android.contacts",

        // Samsung One UI Core (anti-bootloop & essentials)
        "com.sec.android.app.launcher",
        "com.sec.android.app.camera",
        "com.samsung.android.dialer",
        "com.samsung.android.messaging",
        "com.samsung.android.app.contacts",
        "com.samsung.android.lool",
        "com.osp.app.signin",
        "com.samsung.knox.securefolder",

        // Xiaomi / POCO / Redmi Core (anti-bootloop)
        "com.miui.home",
        "com.mi.android.globallauncher",
        "com.miui.securitycenter",
        "com.xiaomi.finddevice",
        "com.xiaomi.account",

        // OnePlus / OPPO / Realme / Vivo / Pixel Launchers & Cameras
        "com.android.launcher",
        "com.oppo.launcher",
        "com.oplus.camera",
        "com.bbk.launcher2",
        "com.google.android.apps.nexuslauncher",
        "com.google.android.GoogleCamera",

        // Indian Banking, UPI & Government Essentials
        "com.sbi.lotusintouch",
        "com.phonepe.app",
        "com.digilocker.android",
        "com.google.android.apps.nbu.paisa.user",
        "net.one97.paytm",
        "in.org.npci.upiapp",
        "com.dreamplug.androidapp",
        "com.whatsapp"
    )

    private val protectedPrefixes = listOf(
        "com.android.providers.",
        "com.android.inputmethod.",
        "com.android.wifi."
    )

    private val protectedKeywords = listOf(
        "phone",
        "telecom",
        "telephony",
        "carrier",
        "ims",
        "stk",
        "mms",
        "biometric",
        "fingerprint",
        "face",
        "keystore",
        "gatekeeper",
        "weaver",
        "safetycenter",
        "playprotect",
        "upi",
        "bank",
        "pay",
        "bhim",
        "cred",
        "wallet",
        "launcher",
        "dialer"
    )

    fun isProtected(packageName: String): Boolean {
        val pkg = packageName.trim().lowercase()
        if (pkg.isEmpty()) return true
        if (exactProtectedPackages.contains(pkg)) return true
        if (protectedPrefixes.any { pkg.startsWith(it) }) return true

        val protectedByKeyword = protectedKeywords.any { kw ->
            pkg.contains(kw)
        }
        if (protectedByKeyword) {
            Log.w(TAG, "SafetyGuard blocked protected package: $packageName")
            return true
        }
        return false
    }

    fun filterSafeTargets(candidates: List<String>): List<String> {
        return candidates.filterNot { isProtected(it) }.distinct()
    }
}
