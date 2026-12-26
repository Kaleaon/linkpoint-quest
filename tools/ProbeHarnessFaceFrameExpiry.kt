package app.linkpoint.quest.tools

import app.linkpoint.core.tracking.FaceDataSource
import app.linkpoint.core.tracking.FaceExpression
import app.linkpoint.quest.xr.FACE_FRAME_MAX_AGE_NS
import app.linkpoint.quest.xr.FaceFrame
import app.linkpoint.quest.xr.FaceSampler
import app.linkpoint.quest.xr.NativeXrFace
import app.linkpoint.quest.xr.XrFaceBridge
import app.linkpoint.quest.xr.XrFaceCreateFacts
import app.linkpoint.quest.xr.XrFaceKind
import app.linkpoint.quest.xr.XrFaceSampleFacts
import app.linkpoint.quest.xr.XrFrameCallFacts
import app.linkpoint.quest.xr.faceFrameFresh
import java.io.File

/**
 * ProbeHarness section 892 (M6 step 838)
 * lives in its own file, like sections
 * 332-891. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the face feed kept the previous
 * face on every failed sample with no age
 * check anywhere — `sampledAtNs` was
 * written and never read — so a face the
 * cameras lost for good drove a frozen
 * expression indefinitely and the capture
 * indicator kept claiming face-live. The
 * posed AgentUpdate already refuses a
 * stale pose (2 s freshness); the face
 * had no equivalent. Step 838 expires a
 * standing face after
 * FACE_FRAME_MAX_AGE_NS, dropping the
 * smoothing state with it. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-FACE-FRAME-EXPIRY.md.
 */
private class ExpiryFaceBridge : XrFaceBridge {
    var sampleFacts: XrFaceSampleFacts = expiryFaceFacts()

    override fun create(): XrFaceCreateFacts =
        XrFaceCreateFacts(XrFaceKind.OK, "", null, true, true, "visual")

    override fun sample(displayTimeNs: Long): XrFaceSampleFacts = sampleFacts

    override fun destroy(): XrFrameCallFacts = XrFrameCallFacts(true, "", null)
}

private fun expiryFaceFacts(
    valid: Boolean = true,
    jaw: Float = 0f,
): XrFaceSampleFacts {
    val weights = FloatArray(FaceExpression.COUNT)
    weights[FaceExpression.JAW_DROP.index] = jaw
    return XrFaceSampleFacts(
        kind = XrFaceKind.OK,
        reason = "",
        xrResult = null,
        timestampNs = 123456789L,
        valid = valid,
        dataSource = FaceDataSource.VISUAL,
        weights = weights,
        confidences = floatArrayOf(0.9f, 0.8f),
    )
}

private fun expirySampler(bridge: ExpiryFaceBridge): FaceSampler {
    val native = NativeXrFace(bridge)
    native.create()
    return FaceSampler(native, smoothingAlpha = 0.5f)
}

internal fun faceFrameExpiryChecks(seed: File) {
    // --- 892. M6, face frame expiry, step 838
    // (docs/M6-FACE-FRAME-EXPIRY.md).
    check("face expiry: the freshness window is half a second") {
        FACE_FRAME_MAX_AGE_NS == 500_000_000L
    }
    check("face expiry: fresh at sample time and at the boundary") {
        val bridge = ExpiryFaceBridge()
        val sampler = expirySampler(bridge)
        val frame = sampler.sampleFrame(1_000_000_000L)
        frame != null &&
            faceFrameFresh(frame, 1_000_000_000L) &&
            faceFrameFresh(frame, 1_000_000_000L + FACE_FRAME_MAX_AGE_NS)
    }
    check("face expiry: stale one nanosecond past the boundary") {
        val bridge = ExpiryFaceBridge()
        val sampler = expirySampler(bridge)
        val frame = sampler.sampleFrame(1_000_000_000L)
        frame != null &&
            !faceFrameFresh(frame, 1_000_000_001L + FACE_FRAME_MAX_AGE_NS)
    }
    check("face expiry: a future-stamped frame is never fresh") {
        val bridge = ExpiryFaceBridge()
        val sampler = expirySampler(bridge)
        val frame = sampler.sampleFrame(1_000_000_000L)
        frame != null && !faceFrameFresh(frame, 999_999_999L)
    }
    check("face expiry: expiring with no face standing is a no-op") {
        val sampler = expirySampler(ExpiryFaceBridge())
        !sampler.expireStale(5_000_000_000L) &&
            sampler.lastFace == null && sampler.facesExpired == 0
    }
    check("face expiry: a brief dropout keeps the previous face") {
        val bridge = ExpiryFaceBridge()
        val sampler = expirySampler(bridge)
        bridge.sampleFacts = expiryFaceFacts(jaw = 1f)
        val first = sampler.sampleFrame(1_000_000_000L)
        bridge.sampleFacts = expiryFaceFacts(valid = false)
        val dropped = sampler.sampleFrame(1_013_888_000L)
        val expired = sampler.expireStale(1_013_888_000L)
        first != null && dropped == null && !expired &&
            sampler.lastFace == first && sampler.facesExpired == 0
    }
    check("face expiry: a lost face expires and is not a sample failure") {
        val bridge = ExpiryFaceBridge()
        val sampler = expirySampler(bridge)
        bridge.sampleFacts = expiryFaceFacts(jaw = 1f)
        sampler.sampleFrame(1_000_000_000L)
        bridge.sampleFacts = expiryFaceFacts(valid = false)
        sampler.sampleFrame(2_000_000_000L)
        val failedBefore = sampler.samplesFailed
        val expired = sampler.expireStale(2_000_000_000L)
        expired && sampler.lastFace == null &&
            sampler.facesExpired == 1 &&
            sampler.samplesFailed == failedBefore
    }
    check("face expiry: recovery seeds fresh, never blends the stale face") {
        val bridge = ExpiryFaceBridge()
        val sampler = expirySampler(bridge)
        bridge.sampleFacts = expiryFaceFacts(jaw = 0f)
        sampler.sampleFrame(1_000_000_000L)
        sampler.expireStale(2_000_000_000L)
        bridge.sampleFacts = expiryFaceFacts(jaw = 1f)
        val recovered: FaceFrame? = sampler.sampleFrame(2_013_888_000L)
        recovered != null &&
            recovered.weights.weight(FaceExpression.JAW_DROP) == 1f
    }
    check("face expiry: the frame loop expires before drive and indicator") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/FrameLoop.kt",
        ).readText()
        val expire = src.indexOf("face.expireStale(wait.predictedDisplayTimeNs)")
        val drive = src.indexOf("LocalAvatarDrive.drive(solvedThisFrame, lastFace, toggles)")
        val indicator = src.indexOf("faceLive = toggles.face && lastFace != null")
        expire >= 0 && drive > expire && indicator > expire &&
            src.contains("framesFaceExpired++")
    }
    check("face expiry: expiry drops the loop mirror with the sampler face") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/FrameLoop.kt",
        ).readText()
        src.contains(
            "if (face.expireStale(wait.predictedDisplayTimeNs)) {\n" +
                "                    framesFaceExpired++\n" +
                "                    lastFace = null\n" +
                "                }",
        )
    }
}
