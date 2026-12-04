package app.linkpoint.quest.xr

import app.linkpoint.core.xr.XrProbeResult

/**
 * The platform half of [QuestProbe]: headset identity from the OS,
 * eye-tracking facts from the native loader when one is linked.
 *
 * M1 honesty: there is no JNI OpenXR loader in this skeleton yet, so
 * [extensionPresent] and [permissionGranted] default to null — "the
 * probe has not run", which [resolveEyeTracking] reports as ABSENT
 * with a detail that says exactly that. They are constructor
 * parameters (not hardcoded answers) so the loader step fills them
 * in without touching this file's logic. Nothing here invents a
 * capability the runtime never reported.
 */
class AndroidQuestProbe(
    private val extensionPresent: Boolean? = null,
    private val permissionGranted: Boolean? = null,
) : QuestProbe {

    override fun probe(runtime: XrProbeResult): QuestProbeReport =
        buildReport(
            model = android.os.Build.MODEL ?: "",
            manufacturer = android.os.Build.MANUFACTURER ?: "",
            runtime = runtime,
            extensionPresent = extensionPresent,
            permissionGranted = permissionGranted,
        )
}
