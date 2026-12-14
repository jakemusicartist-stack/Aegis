package com.shivam.aegis.shizuku

import android.content.Context
import android.content.pm.PackageManager
import android.os.DeadObjectException
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val binderDied: Boolean = false
) {
    val isSuccess: Boolean get() = exitCode == 0
}

enum class ShizukuStatus {
    READY_UID_2000,
    PERMISSION_REQUIRED,
    NOT_RUNNING,
    NOT_INSTALLED
}

/**
 * Executes ADB-level (UID 2000) shell commands through Shizuku when connected and authorized,
 * catches DeadObjectException / IllegalStateException gracefully if Shizuku stops mid-session,
 * and falls back cleanly to Audit-Only mode.
 */
class ShizukuShellExecutor(
    private val context: Context,
    var onBinderDiedMidSession: (() -> Unit)? = null
) {

    private val newProcessMethod: Method? by lazy {
        try {
            Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
        } catch (_: Throwable) {
            null
        }
    }

    @Suppress("DEPRECATION")
    fun isShizukuAppInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(ShizukuInstaller.SHIZUKU_PACKAGE, 0)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun getStatus(): ShizukuStatus {
        return try {
            when {
                Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED ->
                    ShizukuStatus.READY_UID_2000
                Shizuku.pingBinder() ->
                    ShizukuStatus.PERMISSION_REQUIRED
                !isShizukuAppInstalled() ->
                    ShizukuStatus.NOT_INSTALLED
                else ->
                    ShizukuStatus.NOT_RUNNING
            }
        } catch (_: DeadObjectException) {
            onBinderDiedMidSession?.invoke()
            if (isShizukuAppInstalled()) ShizukuStatus.NOT_RUNNING else ShizukuStatus.NOT_INSTALLED
        } catch (_: IllegalStateException) {
            onBinderDiedMidSession?.invoke()
            if (isShizukuAppInstalled()) ShizukuStatus.NOT_RUNNING else ShizukuStatus.NOT_INSTALLED
        } catch (_: Throwable) {
            if (isShizukuAppInstalled()) ShizukuStatus.NOT_RUNNING else ShizukuStatus.NOT_INSTALLED
        }
    }

    fun isReady(): Boolean = getStatus() == ShizukuStatus.READY_UID_2000

    fun requestPermission(requestCode: Int = 2000) {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(requestCode)
            }
        } catch (_: DeadObjectException) {
            onBinderDiedMidSession?.invoke()
        } catch (_: IllegalStateException) {
            onBinderDiedMidSession?.invoke()
        } catch (_: Throwable) {
        }
    }

    fun run(command: String): ShellResult {
        if (!isReady()) {
            return ShellResult(-1, "", "Shizuku UID 2000 bridge is not connected")
        }
        return try {
            val method = newProcessMethod ?: return ShellResult(-1, "", "Shizuku newProcess unavailable")
            val proc = method.invoke(
                null,
                arrayOf("sh", "-c", command),
                null,
                null
            ) as Process

            val stdout = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            val stderr = BufferedReader(InputStreamReader(proc.errorStream)).use { it.readText() }
            val exitCode = proc.waitFor()
            ShellResult(exitCode, stdout, stderr)
        } catch (ite: InvocationTargetException) {
            val cause = ite.cause
            if (cause is DeadObjectException || cause is IllegalStateException) {
                onBinderDiedMidSession?.invoke()
                ShellResult(-1, "", "Shizuku service disconnected mid-session", binderDied = true)
            } else {
                ShellResult(-1, "", cause?.message ?: "Shell execution error")
            }
        } catch (_: DeadObjectException) {
            onBinderDiedMidSession?.invoke()
            ShellResult(-1, "", "Shizuku service disconnected mid-session", binderDied = true)
        } catch (_: IllegalStateException) {
            onBinderDiedMidSession?.invoke()
            ShellResult(-1, "", "Shizuku service disconnected mid-session", binderDied = true)
        } catch (t: Throwable) {
            ShellResult(-1, "", t.message ?: "Shell execution error")
        }
    }
}
