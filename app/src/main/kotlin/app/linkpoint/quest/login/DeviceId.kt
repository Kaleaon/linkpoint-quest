package app.linkpoint.quest.login

import android.content.Context
import java.util.UUID

/**
 * Per-install identity for the login binding (M1).
 *
 * A random UUID generated once and kept in this app's private
 * preferences. It is the `deviceId` the trunk's `LoginRequest`
 * documents: hashed into the login `id0` / `mac` fields, never
 * sent raw — and it is NOT the Android ID, so no device
 * identifier ever leaves the app. The MFA hash is the same kind
 * of install-local secret: stored here, sent only to the grid
 * the user is logging in to, never logged.
 */
private const val PREFS_NAME = "linkpoint-quest"
private const val KEY_DEVICE_ID = "device-id"
private const val KEY_MFA_HASH = "mfa-hash"

fun questDeviceId(context: Context): String {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val existing = prefs.getString(KEY_DEVICE_ID, null)
    if (!existing.isNullOrBlank()) return existing
    val created = UUID.randomUUID().toString()
    prefs.edit().putString(KEY_DEVICE_ID, created).apply()
    return created
}

fun loadQuestMfaHash(context: Context): String =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_MFA_HASH, null).orEmpty()

fun saveQuestMfaHash(context: Context, hash: String) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit().putString(KEY_MFA_HASH, hash).apply()
}
