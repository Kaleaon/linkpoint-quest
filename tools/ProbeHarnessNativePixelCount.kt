package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.NativeXrCopy
import app.linkpoint.quest.xr.NativeXrQuad
import app.linkpoint.quest.xr.XrCopyBridge
import app.linkpoint.quest.xr.XrCopyFacts
import app.linkpoint.quest.xr.XrCopyKind
import app.linkpoint.quest.xr.XrQuadBridge
import app.linkpoint.quest.xr.XrQuadCallFacts
import app.linkpoint.quest.xr.XrQuadFacts
import app.linkpoint.quest.xr.XrQuadKind
import java.io.File
import java.nio.ByteBuffer

/**
 * ProbeHarness section 615 (M6 step 561)
 * lives in its own file, like sections
 * 332-614. UNVERIFIED-ON-DEVICE.
 *
 * NativeXrCopy and NativeXrQuad sized
 * their pixel buffers in Int arithmetic:
 * a 65536 x 65536 extent's byte count
 * wrapped to zero, so a short copy buffer
 * and an empty quad buffer passed to the
 * native upload; the first extent past
 * Int.MAX_VALUE bytes wrapped negative.
 * Both counts are Long now and refuse on
 * the existing ERROR paths; ordinary
 * extents are bit-for-bit.
 * Docs: docs/M6-NATIVE-PIXEL-COUNT.md.
 */
private class PixelCountCopyBridge : XrCopyBridge {
    var calls = 0
    override fun copy(
        viewIndex: Int,
        imageIndex: Int,
        pixels: ByteBuffer,
        width: Int,
        height: Int,
        dstFormat: Long,
    ): XrCopyFacts {
        calls++
        return XrCopyFacts(true, XrCopyKind.COPIED, "", null)
    }
}

private class PixelCountQuadBridge(
    private val createdWidth: Int,
    private val createdHeight: Int,
) : XrQuadBridge {
    var pixelCalls = 0
    override fun create(width: Int, height: Int): XrQuadFacts =
        XrQuadFacts(
            XrQuadKind.CREATED, createdWidth,
            createdHeight, 43, 3, "", null,
        )
    override fun destroy(): XrQuadCallFacts =
        XrQuadCallFacts(true, "", null, null, null)
    override fun acquireFilledImage(): XrQuadCallFacts =
        XrQuadCallFacts(true, "", 1, null, null)
    override fun acquireFilledImageWithPixels(
        pixels: ByteArray,
    ): XrQuadCallFacts {
        pixelCalls++
        return XrQuadCallFacts(true, "", 1, null, null)
    }
    override fun swapchainHandle(): Long = 0L
}

internal fun nativePixelCountChecks(
    seed: File,
) {
    // --- 615. M6, native pixel count,
    // step 561
    // (docs/M6-NATIVE-PIXEL-COUNT.md).
    check("ordinary copy exact and larger buffers pass") {
        val bridge = PixelCountCopyBridge()
        val copy = NativeXrCopy(bridge)
        val exact = copy.copy(
            0, 1, ByteBuffer.allocateDirect(16), 2, 2, 43L,
        )
        val larger = copy.copy(
            1, 0, ByteBuffer.allocateDirect(64), 2, 2, 43L,
        )
        exact.ok && exact.kind == XrCopyKind.COPIED &&
            larger.ok && bridge.calls == 2 &&
            copy.lastCopy === larger
    }
    check("wrapping 65536x65536 copy refuses, no native call") {
        val bridge = PixelCountCopyBridge()
        val copy = NativeXrCopy(bridge)
        val facts = copy.copy(
            0, 0, ByteBuffer.allocateDirect(16),
            65536, 65536, 43L,
        )
        !facts.ok && facts.kind == XrCopyKind.ERROR &&
            "too small" in facts.reason &&
            "17179869184" in facts.reason &&
            bridge.calls == 0
    }
    check("copy first extent past Int.MAX_VALUE bytes refuses") {
        val bridge = PixelCountCopyBridge()
        val copy = NativeXrCopy(bridge)
        // 536870912 x 1 x 4 = 2147483648 bytes: in Int
        // the need wrapped to -2147483648 and any
        // buffer passed.
        val facts = copy.copy(
            0, 0, ByteBuffer.allocateDirect(16),
            536870912, 1, 43L,
        )
        !facts.ok && facts.kind == XrCopyKind.ERROR &&
            "needs 2147483648 bytes" in facts.reason &&
            bridge.calls == 0
    }
    check("copy largest Int-fitting byte count exact") {
        val bridge = PixelCountCopyBridge()
        val copy = NativeXrCopy(bridge)
        // 536870911 x 1 x 4 = 2147483644, the largest
        // multiple-of-4 byte count that fits Int.
        val facts = copy.copy(
            0, 0, ByteBuffer.allocateDirect(16),
            536870911, 1, 43L,
        )
        !facts.ok &&
            "needs 2147483644 bytes" in facts.reason &&
            bridge.calls == 0
    }
    check("ordinary quad exact passes, off-by-one refuses") {
        val bridge = PixelCountQuadBridge(2, 2)
        val quad = NativeXrQuad(bridge)
        quad.create(2, 2)
        val exact = quad.acquireFilledImageWithPixels(
            ByteArray(16),
        )
        val short = quad.acquireFilledImageWithPixels(
            ByteArray(15),
        )
        val long = quad.acquireFilledImageWithPixels(
            ByteArray(17),
        )
        exact.ok && exact.imageIndex == 1 &&
            !short.ok && !long.ok &&
            "expected 16 for 2x2" in short.reason &&
            bridge.pixelCalls == 1
    }
    check("wrapping 65536x65536 quad empty buffer refuses") {
        val bridge = PixelCountQuadBridge(65536, 65536)
        val quad = NativeXrQuad(bridge)
        quad.create(65536, 65536)
        val facts = quad.acquireFilledImageWithPixels(
            ByteArray(0),
        )
        !facts.ok &&
            "expected 17179869184 for 65536x65536" in
            facts.reason &&
            bridge.pixelCalls == 0
    }
    check("quad byte-count boundary exact both sides") {
        val pastBridge = PixelCountQuadBridge(536870912, 1)
        val past = NativeXrQuad(pastBridge)
        past.create(536870912, 1)
        val pastFacts = past.acquireFilledImageWithPixels(
            ByteArray(0),
        )
        val fitBridge = PixelCountQuadBridge(536870911, 1)
        val fit = NativeXrQuad(fitBridge)
        fit.create(536870911, 1)
        val fitFacts = fit.acquireFilledImageWithPixels(
            ByteArray(0),
        )
        !pastFacts.ok &&
            "expected 2147483648 for 536870912x1" in
            pastFacts.reason &&
            !fitFacts.ok &&
            "expected 2147483644 for 536870911x1" in
            fitFacts.reason &&
            pastBridge.pixelCalls == 0 &&
            fitBridge.pixelCalls == 0
    }
    check("copy and quad guards unchanged") {
        val copyBridge = PixelCountCopyBridge()
        val copy = NativeXrCopy(copyBridge)
        val direct = ByteBuffer.allocateDirect(16)
        val quadBridge = PixelCountQuadBridge(2, 2)
        val quad = NativeXrQuad(quadBridge)
        val uncreated = quad.acquireFilledImageWithPixels(
            ByteArray(16),
        )
        !copy.copy(-1, 0, direct, 2, 2, 43L).ok &&
            !copy.copy(0, 0, direct, 0, 2, 43L).ok &&
            !copy.copy(
                0, 0, ByteBuffer.allocate(16), 2, 2, 43L,
            ).ok &&
            "direct ByteBuffer" in
            copy.copy(
                0, 0, ByteBuffer.allocate(16), 2, 2, 43L,
            ).reason &&
            !uncreated.ok &&
            "create it first" in uncreated.reason &&
            copyBridge.calls == 0 &&
            quadBridge.pixelCalls == 0
    }
}
