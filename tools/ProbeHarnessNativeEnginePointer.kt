package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.XrFilamentEngineKind
import app.linkpoint.quest.xr.parseNativeFilamentEngine
import app.linkpoint.quest.xr.parseNativeFilamentEngineSwapchain
import java.io.File

/**
 * ProbeHarness section 609 (M6 step 555)
 * lives in its own file, like sections
 * 332-608. UNVERIFIED-ON-DEVICE.
 *
 * The native Filament Engine / SwapChain
 * parsers refused a READY fact only for a
 * missing or zero pointer: a negative
 * pointer parsed into READY facts and
 * reached the Filament wraps downstream
 * as a wild address. The native side
 * prints the pointer as an unsigned
 * decimal, so a negative value is a wire
 * value no honest native side sent; it
 * now refuses on the existing malformed
 * path, ordinary pointers bit-for-bit.
 * Docs: docs/M6-NATIVE-ENGINE-POINTER.md.
 */
internal fun nativeEnginePointerChecks(
    seed: File,
) {
    // --- 609. M6, native engine pointer
    // numbers, step 555
    // (docs/M6-NATIVE-ENGINE-POINTER.md).
    fun engineRefused(value: String): Boolean {
        val facts = parseNativeFilamentEngine(
            arrayOf("READY", "", "", value),
        )
        return facts.kind == XrFilamentEngineKind.ERROR &&
            facts.enginePtr == 0L &&
            facts.xrResult == null &&
            facts.reason.contains("no Engine pointer")
    }
    fun swapchainRefused(value: String): Boolean {
        val facts = parseNativeFilamentEngineSwapchain(
            arrayOf("READY", "", "", value),
        )
        return facts.kind == XrFilamentEngineKind.ERROR &&
            facts.swapchainPtr == 0L &&
            facts.reason.contains("no SwapChain pointer")
    }
    check("ordinary engine pointer parses bit-for-bit") {
        val facts = parseNativeFilamentEngine(
            arrayOf("READY", "", "", "140736951234560"),
        )
        facts.kind == XrFilamentEngineKind.READY &&
            facts.enginePtr == 140736951234560L &&
            facts.reason == "" && facts.xrResult == null
    }
    check("ordinary swapchain pointer parses bit-for-bit") {
        val facts = parseNativeFilamentEngineSwapchain(
            arrayOf("READY", "", "", "987654321"),
        )
        facts.kind == XrFilamentEngineKind.READY &&
            facts.swapchainPtr == 987654321L &&
            facts.reason == ""
    }
    check("negative engine pointer refuses READY") {
        engineRefused("-1") && engineRefused("-140736951234560")
    }
    check("engine pointer at Long floor refuses READY") {
        engineRefused(Long.MIN_VALUE.toString())
    }
    check("negative swapchain pointer refuses READY") {
        swapchainRefused("-1") && swapchainRefused("-987654321")
    }
    check("swapchain pointer at Long floor refuses READY") {
        swapchainRefused(Long.MIN_VALUE.toString())
    }
    check("pointer boundary exact, zero still refused") {
        val engine = parseNativeFilamentEngine(
            arrayOf("READY", "", "", "1"),
        )
        val swapchain = parseNativeFilamentEngineSwapchain(
            arrayOf("READY", "", "", "1"),
        )
        val max = parseNativeFilamentEngine(
            arrayOf("READY", "", "", Long.MAX_VALUE.toString()),
        )
        engine.kind == XrFilamentEngineKind.READY &&
            engine.enginePtr == 1L &&
            swapchain.kind == XrFilamentEngineKind.READY &&
            swapchain.swapchainPtr == 1L &&
            max.kind == XrFilamentEngineKind.READY &&
            max.enginePtr == Long.MAX_VALUE &&
            engineRefused("0") && swapchainRefused("0")
    }
    check("refused pointer never reaches the wrap gate") {
        // Downstream builds the zero-copy
        // session only on READY facts; a
        // refused pointer must not stand as
        // one, and non-READY facts are
        // unchanged ordinary values.
        val absent = parseNativeFilamentEngine(
            arrayOf("ABSENT", "no platform", "", "0"),
        )
        val error = parseNativeFilamentEngine(
            arrayOf("ERROR", "boom", "-7", "0"),
        )
        engineRefused("-1") && swapchainRefused("-1") &&
            absent.kind == XrFilamentEngineKind.ABSENT &&
            absent.enginePtr == 0L &&
            error.kind == XrFilamentEngineKind.ERROR &&
            error.xrResult == -7 && error.enginePtr == 0L
    }
}
