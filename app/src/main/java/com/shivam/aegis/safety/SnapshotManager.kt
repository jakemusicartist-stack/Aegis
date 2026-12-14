package com.shivam.aegis.safety

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class BaselineSnapshot(
    val createdAtEpochMs: Long,
    val oemProfileId: String,
    val originallyDisabledPackages: Set<String>,
    val assistStructureEnabled: String,
    val assistScreenshotEnabled: String,
    val privateDnsMode: String,
    val privateDnsSpecifier: String,
    val windowAnimScale: String,
    val transitionAnimScale: String,
    val animatorDurationScale: String,
    val hotwordAppOpMode: String,
    val enabledNotificationListeners: String,
    val revokedPermissions: Map<String, List<String>>
)

/**
 * Persists a baseline device snapshot in app-private storage before mutating any state,
 * guaranteeing 1-tap restoration back to original device settings.
 */
class SnapshotManager(private val context: Context) {

    private val snapshotFile: File
        get() = File(context.filesDir, "aegis_baseline_snapshot.json")

    fun hasSnapshot(): Boolean = snapshotFile.exists()

    fun loadSnapshot(): BaselineSnapshot? {
        if (!snapshotFile.exists()) return null
        return try {
            val json = JSONObject(snapshotFile.readText())
            val disabledArr = json.optJSONArray("originallyDisabledPackages") ?: JSONArray()
            val disabledSet = buildSet {
                for (i in 0 until disabledArr.length()) {
                    add(disabledArr.getString(i))
                }
            }
            val revObj = json.optJSONObject("revokedPermissions") ?: JSONObject()
            val revMap = buildMap<String, List<String>> {
                val keys = revObj.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next()
                    val permsArr = revObj.optJSONArray(pkg) ?: JSONArray()
                    val perms = buildList {
                        for (i in 0 until permsArr.length()) add(permsArr.getString(i))
                    }
                    put(pkg, perms)
                }
            }
            BaselineSnapshot(
                createdAtEpochMs = json.optLong("createdAtEpochMs", 0L),
                oemProfileId = json.optString("oemProfileId", OemProfile.PIXEL_AOSP.id),
                originallyDisabledPackages = disabledSet,
                assistStructureEnabled = json.optString("assistStructureEnabled", "1"),
                assistScreenshotEnabled = json.optString("assistScreenshotEnabled", "1"),
                privateDnsMode = json.optString("privateDnsMode", "opportunistic"),
                privateDnsSpecifier = json.optString("privateDnsSpecifier", ""),
                windowAnimScale = json.optString("windowAnimScale", "1.0"),
                transitionAnimScale = json.optString("transitionAnimScale", "1.0"),
                animatorDurationScale = json.optString("animatorDurationScale", "1.0"),
                hotwordAppOpMode = json.optString("hotwordAppOpMode", "allow"),
                enabledNotificationListeners = json.optString("enabledNotificationListeners", ""),
                revokedPermissions = revMap
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun saveIfAbsent(snapshot: BaselineSnapshot) {
        if (snapshotFile.exists()) return
        writeSnapshot(snapshot)
    }

    fun recordRevokedPermission(packageName: String, permission: String) {
        val current = loadSnapshot() ?: return
        val updated = current.revokedPermissions.toMutableMap()
        val list = (updated[packageName] ?: emptyList()).toMutableSet()
        list.add(permission)
        updated[packageName] = list.toList()
        writeSnapshot(current.copy(revokedPermissions = updated))
    }

    fun clearSnapshot() {
        if (snapshotFile.exists()) {
            snapshotFile.delete()
        }
    }

    private fun writeSnapshot(snapshot: BaselineSnapshot) {
        val json = JSONObject().apply {
            put("createdAtEpochMs", snapshot.createdAtEpochMs)
            put("oemProfileId", snapshot.oemProfileId)
            put("originallyDisabledPackages", JSONArray(snapshot.originallyDisabledPackages.toList()))
            put("assistStructureEnabled", snapshot.assistStructureEnabled)
            put("assistScreenshotEnabled", snapshot.assistScreenshotEnabled)
            put("privateDnsMode", snapshot.privateDnsMode)
            put("privateDnsSpecifier", snapshot.privateDnsSpecifier)
            put("windowAnimScale", snapshot.windowAnimScale)
            put("transitionAnimScale", snapshot.transitionAnimScale)
            put("animatorDurationScale", snapshot.animatorDurationScale)
            put("hotwordAppOpMode", snapshot.hotwordAppOpMode)
            put("enabledNotificationListeners", snapshot.enabledNotificationListeners)
            val revObj = JSONObject()
            snapshot.revokedPermissions.forEach { (pkg, perms) ->
                revObj.put(pkg, JSONArray(perms))
            }
            put("revokedPermissions", revObj)
        }
        val tmpFile = File(context.filesDir, "aegis_baseline_snapshot.json.tmp")
        val bytes = json.toString(2).toByteArray(Charsets.UTF_8)
        java.io.FileOutputStream(tmpFile).use { fos ->
            fos.write(bytes)
            fos.flush()
            fos.fd.sync()
        }
        if (snapshotFile.exists() && !tmpFile.renameTo(snapshotFile)) {
            snapshotFile.delete()
        }
        if (tmpFile.exists()) {
            tmpFile.renameTo(snapshotFile)
        }
    }
}
