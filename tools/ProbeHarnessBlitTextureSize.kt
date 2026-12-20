package app.linkpoint.quest.tools

import app.linkpoint.core.image.TextureData
import app.linkpoint.quest.xr.blitTextureData
import java.io.File

/**
 * ProbeHarness section 614 (M6 step 560)
 * lives in its own file, like sections
 * 332-613. UNVERIFIED-ON-DEVICE.
 *
 * blitTextureData sized its level-0 check
 * in Int arithmetic: a 65536 x 65536
 * texture's byte count wrapped to zero,
 * so a short level 0 passed and the blit
 * indexed past it; the panel buffer's
 * size was never checked at all, so a
 * short destination was written past;
 * the nearest-neighbour index products
 * overflowed Int for huge extents; and a
 * huge off-panel box looped over every
 * cell of the box. Size and index
 * arithmetic is Long now, the panel
 * buffer is checked, and the box is
 * clipped to the panel before looping;
 * ordinary blits are bit-for-bit.
 * Docs: docs/M6-BLIT-TEXTURE-SIZE.md.
 */
internal fun blitTextureSizeChecks(
    seed: File,
) {
    // --- 614. M6, blit texture size,
    // step 560
    // (docs/M6-BLIT-TEXTURE-SIZE.md).
    fun refuses(block: () -> Unit): Boolean =
        try {
            block()
            false
        } catch (e: IllegalArgumentException) {
            true
        }
    val twoByTwo = TextureData(
        2, 2, false,
        listOf(
            byteArrayOf(
                255.toByte(), 0, 0, 255.toByte(),
                0, 255.toByte(), 0, 255.toByte(),
                0, 0, 255.toByte(), 255.toByte(),
                255.toByte(), 255.toByte(),
                255.toByte(), 255.toByte(),
            ),
        ),
    )
    check("ordinary blit flips and scales bit-for-bit") {
        val buf = ByteArray(4 * 4 * 4)
        blitTextureData(buf, 4, 4, twoByTwo, 0, 0, 4, 4)
        // Top row reads the texture's top row
        // (blue, white); bottom row its
        // bottom (red, green).
        buf[0] == 0.toByte() &&
            buf[2] == 255.toByte() &&
            buf[(3 * 4) * 4] == 255.toByte() &&
            buf[(3 * 4 + 3) * 4 + 1] ==
            255.toByte()
    }
    check("wrapping 65536x65536 texture refuses") {
        refuses {
            blitTextureData(
                ByteArray(16), 2, 2,
                TextureData(
                    65536, 65536, false,
                    listOf(ByteArray(16)),
                ),
                0, 0, 2, 2,
            )
        }
    }
    check("wrapping panel extent refuses") {
        refuses {
            blitTextureData(
                ByteArray(16), 65536, 65536,
                twoByTwo, 0, 0, 2, 2,
            )
        }
    }
    check("short panel buffer refuses") {
        refuses {
            blitTextureData(
                ByteArray(15), 2, 2,
                twoByTwo, 0, 0, 2, 2,
            )
        }
    }
    check("exact-fit buffers stand, one short refuses") {
        val buf = ByteArray(16)
        blitTextureData(buf, 2, 2, twoByTwo, 0, 0, 2, 2)
        buf[2] == 255.toByte() && refuses {
            blitTextureData(
                ByteArray(16), 2, 2,
                TextureData(
                    2, 2, false,
                    listOf(ByteArray(15)),
                ),
                0, 0, 2, 2,
            )
        }
    }
    check("huge off-panel box clips, writes nothing") {
        val buf = ByteArray(16) { 7 }
        blitTextureData(
            buf, 2, 2, twoByTwo,
            Int.MAX_VALUE, Int.MAX_VALUE,
            Int.MAX_VALUE, Int.MAX_VALUE,
        )
        buf.all { it == 7.toByte() }
    }
    check("partly off-panel box draws the visible part") {
        val buf = ByteArray(2 * 2 * 4)
        blitTextureData(buf, 2, 2, twoByTwo, -1, -1, 2, 2)
        // Only panel (0,0) is covered, by the
        // box's bottom-right cell: the
        // texture's bottom-right, green.
        buf[1] == 255.toByte() &&
            buf[4] == 0.toByte() &&
            buf[8] == 0.toByte()
    }
    check("blend and transparent pixels unchanged") {
        val blend = ByteArray(4)
        blend[0] = 10; blend[1] = 20
        blend[2] = 30; blend[3] = 255.toByte()
        blitTextureData(
            blend, 1, 1,
            TextureData(
                1, 1, true,
                listOf(
                    byteArrayOf(
                        200.toByte(), 100, 50,
                        128.toByte(),
                    ),
                ),
            ),
            0, 0, 1, 1,
        )
        val clear = ByteArray(4)
        clear[0] = 10; clear[1] = 20
        clear[2] = 30; clear[3] = 255.toByte()
        blitTextureData(
            clear, 1, 1,
            TextureData(
                1, 1, true,
                listOf(
                    byteArrayOf(
                        200.toByte(), 100, 50, 0,
                    ),
                ),
            ),
            0, 0, 1, 1,
        )
        blend[0] == 105.toByte() &&
            blend[1] == 60.toByte() &&
            blend[2] == 40.toByte() &&
            clear[0] == 10.toByte() &&
            clear[1] == 20.toByte() &&
            clear[2] == 30.toByte()
    }
}
