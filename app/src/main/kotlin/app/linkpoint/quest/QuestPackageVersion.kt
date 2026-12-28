package app.linkpoint.quest

import android.content.Context
import android.content.pm.PackageManager

/**
 * The installed package's versionName (M6 step 908,
 * docs/M6-BUILD-VERSION.md) — the value AGP stamped from
 * `app/build.gradle.kts`, read back so login reports the
 * package's own identity instead of a hand-synced constant.
 * Falls back to [QuestBuildInfo.VERSION_NAME] if the query
 * fails or reports nothing. Android-side file, kept out of
 * the harness pure list; compile-checked against
 * android.jar in verify.sh. UNVERIFIED-ON-DEVICE.
 */
fun questPackageVersionName(context: Context): String {
    val reported = try {
        @Suppress("DEPRECATION")
        context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
    return QuestBuildInfo.resolve(reported)
}
