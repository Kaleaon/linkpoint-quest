package app.linkpoint.quest.tools

import app.linkpoint.core.net.eventQueueFailureWord
import java.io.File

/**
 * ProbeHarness section 542 (M6 step 488)
 * lives in its own file, like sections
 * 332-541. UNVERIFIED-ON-DEVICE.
 *
 * The vendored EventQueue surfaced the
 * caught exception's own message after
 * five failures — text that can carry
 * the EventQueueGet capability address
 * itself (the HTTP layer rethrows a URI
 * parse failure holding the parser's
 * message, which names its input). A
 * capability address is a bearer
 * secret, never surfaced. The pure
 * failure word is built from the
 * failure count alone. No check claims
 * a queue polled.
 * Docs: docs/M6-EVENT-QUEUE-FAILURE-WORD.md.
 */
internal fun eventQueueFailureWordChecks(seed: File) {
    // --- 542. M6, event queue failure
    // word never carries the capability
    // address, step 488
    // (docs/M6-EVENT-QUEUE-FAILURE-WORD.md).
    check("failure word carries the count") {
        eventQueueFailureWord(5) ==
            "The event queue keeps failing (5 attempts)"
    }
    check("failure word is count only, no address slot") {
        eventQueueFailureWord(5) ==
            "The event queue keeps failing (5 attempts)" &&
            !eventQueueFailureWord(5).contains("://")
    }
    check("larger counts word verbatim") {
        eventQueueFailureWord(12) ==
            "The event queue keeps failing (12 attempts)"
    }
    check("zero and negative counts clamp to one") {
        eventQueueFailureWord(0) ==
            "The event queue keeps failing (1 attempts)" &&
            eventQueueFailureWord(-3) ==
            "The event queue keeps failing (1 attempts)"
    }
    val source = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/core/net/" +
            "Caps.kt",
    ).readText()
    check("no error word interpolates exception text") {
        !source.contains("e.message")
    }
    check("five failures report through the pure rule") {
        source.contains(
            "onError(eventQueueFailureWord(failures))",
        )
    }
    check("the failure threshold stays five") {
        source.contains("if (failures >= 5)")
    }
    check("the gone word stays fixed and address-free") {
        source.contains(
            "onError(\"The event queue is gone (HTTP 404)\")",
        )
    }
    check("address still reaches the poll itself") {
        source.contains("http.post(url,")
    }
    check("cancellation still rethrows, never worded") {
        source.contains(
            "catch (e: kotlinx.coroutines." +
                "CancellationException)",
        )
    }
    check("the rule is pure in the caps file") {
        source.contains("fun eventQueueFailureWord(")
    }
    check("the rule takes no address or text") {
        val body = source.substringAfter(
            "fun eventQueueFailureWord(",
        ).substringBefore("Long-polls")
        !body.contains("url") &&
            !body.contains("message")
    }
    check("seam records the divergence and new blob") {
        val seam = File(seed, "docs/SEAM.md").readText()
        seam.contains("M6 step 488") &&
            seam.contains(
                "failure-word-never-carries-the-address",
            ) &&
            seam.contains(
                "89c7b7a171e7dc6729c327b720f35657f6e24965",
            )
    }
}
