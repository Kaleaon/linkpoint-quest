package app.linkpoint.quest.tools

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * ProbeHarness section 957 (M6 step 903)
 * lives in its own file, like sections
 * 332-956. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 902 exhausted the
 * transient status-arm family, so the
 * next genuinely workable piece was a
 * first-run blocker — the manifest
 * declared only the four capture
 * permissions, no INTERNET anywhere,
 * and no cleartext opt-in at
 * targetSdk 35, so login, the UDP
 * circuit, caps fetches and parcel
 * streams would all fail at first use
 * on a real Quest, and the http
 * OpenSim grids (OSgrid, Kitely,
 * custom) would stay blocked even
 * with INTERNET alone. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MANIFEST-NETWORK.md.
 */
internal fun manifestNetworkChecks(seed: File) {
    val manifestFile = File(
        seed,
        "app/src/main/AndroidManifest.xml",
    )
    val manifest = manifestFile.readText()
    fun count(needle: String): Int =
        manifest.split(needle).size - 1
    fun read(path: String): String =
        File(seed, path).readText()

    // --- 957. M6, manifest network
    // declarations, step 903
    // (docs/M6-MANIFEST-NETWORK.md).
    check("manifest network: doc referenced") {
        manifest.contains("M6-MANIFEST-NETWORK.md")
    }
    check("manifest network: well-formed xml") {
        runCatching {
            DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(manifestFile)
                .documentElement.tagName == "manifest"
        }.getOrDefault(false)
    }
    check("manifest network: internet declared once") {
        count(
            "<uses-permission " +
                "android:name=\"android.permission.INTERNET\" />",
        ) == 1
    }
    check("manifest network: internet install-time") {
        val at = manifest.indexOf("android.permission.INTERNET")
        val app = manifest.indexOf("<application")
        at >= 0 && app > at &&
            !manifest.contains("maxSdkVersion")
    }
    check("manifest network: cleartext true once") {
        count("android:usesCleartextTraffic=\"true\"") == 1 &&
            manifest.substring(
                manifest.indexOf("<application"),
            ).contains("android:usesCleartextTraffic=\"true\"")
    }
    check("manifest network: no cleartext contradiction") {
        count("usesCleartextTraffic=\"false\"") == 0 &&
            !manifest.contains("networkSecurityConfig")
    }
    check("manifest network: capture permissions stand") {
        listOf(
            "com.oculus.permission.EYE_TRACKING",
            "com.oculus.permission.HAND_TRACKING",
            "com.oculus.permission.BODY_TRACKING",
            "com.oculus.permission.FACE_TRACKING",
        ).all { count("android:name=\"$it\"") == 1 }
    }
    check("manifest network: capture features optional") {
        listOf(
            "oculus.software.eye_tracking",
            "oculus.software.handtracking",
            "com.oculus.software.body_tracking",
            "oculus.software.face_tracking",
        ).all { feature ->
            manifest.contains(
                "android:name=\"$feature\" " +
                    "android:required=\"false\"",
            )
        }
    }
    check("manifest network: http grids still need it") {
        read(
            "app/src/main/kotlin/app/linkpoint/" +
                "core/login/Login.kt",
        ).let {
            it.contains("http://login.osgrid.org/") &&
                it.contains("http://login.kitely.com/")
        }
    }
    check("manifest network: sockets need it, no creep") {
        read(
            "app/src/main/kotlin/app/linkpoint/" +
                "core/net/Circuit.kt",
        ).contains("DatagramSocket()") &&
            read(
                "app/src/main/kotlin/app/linkpoint/" +
                    "core/net/Http.kt",
            ).contains("HttpURLConnection") &&
            // Step 923: the consumer landed,
            // so the permission is declared
            // exactly once.
            manifest.split(
                "android:name=\"android.permission." +
                    "ACCESS_NETWORK_STATE\"",
            ).size - 1 == 1
    }
    manifestVrChecks(seed)
}
