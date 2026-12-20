package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaYuvPlane
import app.linkpoint.quest.session.packArgbMediaFrame
import app.linkpoint.quest.session.packYuv420MediaFrame
import java.io.File

/**
 * ProbeHarness section 613 (M6 step 559)
 * lives in its own file, like sections
 * 332-612. UNVERIFIED-ON-DEVICE.
 *
 * The media frame packers sized their
 * output in Int arithmetic: width *
 * height wrapped (65536 x 65536 read as
 * zero pixels, so an empty pixel array
 * passed and an empty rgba shipped under
 * a huge dirty rect), width * height * 4
 * wrapped negative past Int.MAX_VALUE /
 * 4 pixels, the YUV plane-fit offset
 * wrapped negative for a stride near
 * Int.MAX_VALUE (fit passed, packing
 * indexed past the plane), and the
 * chroma halving (width + 1) / 2 wrapped
 * at Int.MAX_VALUE. All size arithmetic
 * is Long now and oversize shapes refuse
 * with null, the packers' standing
 * contract; ordinary frames pack
 * bit-for-bit.
 * Docs: docs/M6-MEDIA-FRAME-PACK-SIZE.md.
 */
internal fun mediaFramePackSizeChecks(
    seed: File,
) {
    // --- 613. M6, media frame pack size,
    // step 559
    // (docs/M6-MEDIA-FRAME-PACK-SIZE.md).
    check("ordinary ARGB frame packs bit-for-bit") {
        val frame = packArgbMediaFrame(
            intArrayOf(
                0xFF112233.toInt(),
                0x80445566.toInt(),
            ),
            2, 1, 4, 4,
        )
        frame != null && frame.isValid &&
            frame.textureWidth == 4 &&
            frame.textureHeight == 4 &&
            frame.dirtyWidth == 2 &&
            frame.dirtyHeight == 1 &&
            frame.rgba.contentEquals(
                byteArrayOf(
                    0x11, 0x22, 0x33, 0xFF.toByte(),
                    0x44, 0x55, 0x66, 0x80.toByte(),
                ),
            )
    }
    check("wrapping 65536x65536 ARGB refuses") {
        packArgbMediaFrame(
            IntArray(0), 65536, 65536, 65536, 65536,
        ) == null
    }
    check("byte-count boundary refuses") {
        // 16384 x 32768 = 2^29 pixels, one
        // past Int.MAX_VALUE / 4: the RGBA8
        // byte count cannot stand in an Int.
        packArgbMediaFrame(
            IntArray(0), 16384, 32768, 16384, 32768,
        ) == null &&
            packYuv420MediaFrame(
                MediaYuvPlane(ByteArray(4), 2, 1),
                MediaYuvPlane(ByteArray(1), 1, 1),
                MediaYuvPlane(ByteArray(1), 1, 1),
                16384, 32768, 16384, 32768,
            ) == null
    }
    check("short, oversize and non-positive ARGB refuse") {
        packArgbMediaFrame(
            intArrayOf(0), 2, 2, 4, 4,
        ) == null &&
            packArgbMediaFrame(
                IntArray(16), 4, 4, 2, 4,
            ) == null &&
            packArgbMediaFrame(
                IntArray(0), 0, 1, 4, 4,
            ) == null &&
            packArgbMediaFrame(
                intArrayOf(0xFF000000.toInt()),
                1, 1, 1, 1,
            )?.rgba?.size == 4
    }
    check("ordinary YUV frame packs bit-for-bit") {
        val frame = packYuv420MediaFrame(
            MediaYuvPlane(
                byteArrayOf(
                    16, 235.toByte(), 16, 235.toByte(),
                ), 2, 1,
            ),
            MediaYuvPlane(byteArrayOf(128.toByte()), 1, 1),
            MediaYuvPlane(byteArrayOf(128.toByte()), 1, 1),
            2, 2, 2, 2,
        )
        frame != null && frame.isValid &&
            frame.rgba.contentEquals(
                byteArrayOf(
                    0, 0, 0, 0xFF.toByte(),
                    0xFF.toByte(), 0xFF.toByte(),
                    0xFF.toByte(), 0xFF.toByte(),
                    0, 0, 0, 0xFF.toByte(),
                    0xFF.toByte(), 0xFF.toByte(),
                    0xFF.toByte(), 0xFF.toByte(),
                ),
            )
    }
    check("wrapping plane stride refuses, no crash") {
        packYuv420MediaFrame(
            MediaYuvPlane(
                ByteArray(4), Int.MAX_VALUE, 2,
            ),
            MediaYuvPlane(byteArrayOf(128.toByte()), 1, 1),
            MediaYuvPlane(byteArrayOf(128.toByte()), 1, 1),
            2, 2, 2, 2,
        ) == null
    }
    check("huge YUV dimensions refuse, no crash") {
        packYuv420MediaFrame(
            MediaYuvPlane(ByteArray(4), 2, 1),
            MediaYuvPlane(ByteArray(1), 1, 1),
            MediaYuvPlane(ByteArray(1), 1, 1),
            Int.MAX_VALUE, 1, Int.MAX_VALUE, 1,
        ) == null &&
            packArgbMediaFrame(
                IntArray(0),
                Int.MAX_VALUE, Int.MAX_VALUE,
                Int.MAX_VALUE, Int.MAX_VALUE,
            ) == null
    }
    check("odd YUV dimensions share edge chroma") {
        val frame = packYuv420MediaFrame(
            MediaYuvPlane(ByteArray(9) { 16 }, 3, 1),
            MediaYuvPlane(
                ByteArray(4) { 128.toByte() }, 2, 1,
            ),
            MediaYuvPlane(
                ByteArray(4) { 128.toByte() }, 2, 1,
            ),
            3, 3, 4, 4,
        )
        frame != null && frame.isValid &&
            frame.dirtyWidth == 3 &&
            frame.dirtyHeight == 3 &&
            frame.rgba.size == 36 &&
            frame.rgba.all {
                it == 0.toByte() || it == 0xFF.toByte()
            }
    }
}
