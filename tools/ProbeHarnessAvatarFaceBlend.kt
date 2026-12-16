package app.linkpoint.quest.tools

import app.linkpoint.quest.render.attachmentFaceBlend
import app.linkpoint.quest.render.bakedFaceBlend

/**
 * ProbeHarness section 447 (M6 step 393) lives in
 * its own file, like sections 332-446:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 391 gave prim faces the
 * texture-alpha blend switch, but the wearer's own
 * faces kept the old rule — attachment faces blended
 * by colour alpha alone, baked body faces never —
 * so sheer attachment textures and alpha layers
 * (system body and Bakes-on-Mesh) drew opaque with
 * the alpha ignored. Now attachmentFaceBlend /
 * bakedFaceBlend decide at build, where both draws
 * already rebuild on texture change.
 * Docs: docs/M6-ATTACHMENT-BAKED-ALPHA-BLEND.md.
 */
internal fun avatarFaceBlendChecks() {
    // --- 447. M6, attachment/baked alpha blend, step
    // 393 (docs/M6-ATTACHMENT-BAKED-ALPHA-BLEND.md).
    check("attachment face blends when its bound texture carries alpha") {
        attachmentFaceBlend(colorAlpha = 1f, boundHasAlpha = true)
    }
    check("attachment face stays opaque on an opaque texture") {
        !attachmentFaceBlend(colorAlpha = 1f, boundHasAlpha = false)
    }
    check("unbound attachment face falls back to colour alone") {
        // Still downloading, failed, or no resolved id:
        // the placeholder appearance decides, and the
        // arrival rebuild switches.
        !attachmentFaceBlend(colorAlpha = 1f, boundHasAlpha = null) &&
            attachmentFaceBlend(colorAlpha = 0.5f, boundHasAlpha = null)
    }
    check("attachment colour alpha blends whatever the texture does") {
        attachmentFaceBlend(colorAlpha = 0.5f, boundHasAlpha = false) &&
            attachmentFaceBlend(colorAlpha = 0f, boundHasAlpha = true)
    }
    check("attachment colour threshold is the standing 0.99 rule") {
        // The pre-393 colour rule, unchanged at its
        // boundary: 0.99 itself is opaque, below blends.
        !attachmentFaceBlend(colorAlpha = 0.99f, boundHasAlpha = false) &&
            attachmentFaceBlend(colorAlpha = 0.989f, boundHasAlpha = false)
    }
    check("baked face blends when the baked texture carries alpha") {
        // An alpha layer bakes its cut-out into the
        // baked alpha; the face must not draw solid.
        bakedFaceBlend(boundHasAlpha = true)
    }
    check("baked face stays opaque on an opaque baked texture") {
        !bakedFaceBlend(boundHasAlpha = false)
    }
    check("unbound baked face stays opaque on the placeholder") {
        !bakedFaceBlend(boundHasAlpha = null)
    }
    check("attachment and baked agree where their inputs agree") {
        // Same legacy diffuse rule, two base choices:
        // opaque colour attachment == baked, for every
        // alpha presence.
        listOf(true, false, null).all { hasAlpha ->
            attachmentFaceBlend(1f, hasAlpha) == bakedFaceBlend(hasAlpha)
        }
    }
    check("texture alpha alone never un-blends a face") {
        // Monotone in both inputs: adding alpha (colour
        // or texture) can only switch blend on.
        attachmentFaceBlend(0.5f, true) &&
            attachmentFaceBlend(1f, true) &&
            !attachmentFaceBlend(1f, false) &&
            bakedFaceBlend(true) && !bakedFaceBlend(false)
    }
}
