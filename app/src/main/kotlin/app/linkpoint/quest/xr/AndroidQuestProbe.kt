package app.linkpoint.quest.xr

import app.linkpoint.core.xr.XrProbeResult

/**
 * The platform half of [QuestProbe]: headset identity from the OS,
 * eye-tracking facts from the native loader when one is linked.
 *
 * The facts arrive as suppliers, evaluated inside [probe] — the
 * native probe runs once per run (the [QuestVrSession] rule) and
 * the suppliers read the facts it cached, so no second native call
 * happens. Before the loader landed they defaulted to null —
 * "the probe has not run", which [resolveEyeTracking] reports as
 * ABSENT with a detail that says exactly that. They are suppliers
 * (not hardcoded answers) so the loader step fills them in without
 * touching this file's logic. Nothing here invents a capability
 * the runtime never reported.
 */
class AndroidQuestProbe(
    private val extensionPresent: () -> Boolean? = { null },
    private val permissionGranted: () -> Boolean? = { null },
) : QuestProbe {

    /** Convenience constructor for fixed facts (tests, non-native builds). */
    constructor(
        extensionPresent: Boolean?,
        permissionGranted: Boolean?,
    ) : this({ extensionPresent }, { permissionGranted })

    override fun probe(runtime: XrProbeResult): QuestProbeReport =
        buildReport(
            model = android.os.Build.MODEL ?: "",
            manufacturer = android.os.Build.MANUFACTURER ?: "",
            runtime = runtime,
            extensionPresent = extensionPresent(),
            permissionGranted = permissionGranted(),
        )
}
