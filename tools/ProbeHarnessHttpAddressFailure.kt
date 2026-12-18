package app.linkpoint.quest.tools

import app.linkpoint.core.net.httpAddressFailureWord
import java.io.File

/**
 * ProbeHarness section 543 (M6 step 489)
 * lives in its own file, like sections
 * 332-542. UNVERIFIED-ON-DEVICE.
 *
 * The HTTP layer rethrew the URI
 * parser's own text, which names the
 * address it refused, and kept the
 * parser failure as the cause — so any
 * caller surfacing the failure could
 * leak a capability address. The pure
 * failure word is fixed and takes
 * neither address nor parser text.
 * No check claims a request ran.
 * Docs: docs/M6-HTTP-ADDRESS-FAILURE.md.
 */
internal fun httpAddressFailureChecks(seed: File) {
    // --- 543. M6, HTTP address parse
    // failure never carries the address,
    // step 489
    // (docs/M6-HTTP-ADDRESS-FAILURE.md).
    check("failure word is the fixed line") {
        httpAddressFailureWord() ==
            "The address could not be read"
    }
    check("failure word carries no address shape") {
        !httpAddressFailureWord().contains("://") &&
            !httpAddressFailureWord().contains("?")
    }
    check("failure word is stable across calls") {
        httpAddressFailureWord() == httpAddressFailureWord()
    }
    val source = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/core/net/" +
            "Http.kt",
    ).readText()
    check("no failure interpolates parser text") {
        !source.contains("e.message")
    }
    check("no failure attaches the parser as cause") {
        !source.contains("initCause")
    }
    check("both parse arms throw the fixed word") {
        source.split(
            "throw MalformedURLException(" +
                "httpAddressFailureWord())",
        ).size == 3
    }
    check("syntax arm still caught") {
        source.contains("catch (_: URISyntaxException)")
    }
    check("illegal-argument arm still caught") {
        source.contains(
            "catch (_: IllegalArgumentException)",
        )
    }
    check("address still reaches the parser") {
        source.contains("URI(url).toURL()")
    }
    check("parsed address still opens the connection") {
        source.contains("u.openConnection()")
    }
    check("protocol gate still refuses non-http") {
        source.contains(
            "Only http(s) URLs are supported",
        )
    }
    check("the rule takes no address or text") {
        val body = source.substringAfter(
            "fun httpAddressFailureWord(",
        ).substringBefore("UrlConnectionHttp")
        !body.contains("url") &&
            !body.contains("message")
    }
    check("seam records the divergence") {
        val seam = File(seed, "docs/SEAM.md").readText()
        seam.contains("M6 step 489") &&
            seam.contains(
                "address-parse-failure-never-" +
                    "carries-the-address",
            )
    }
}
