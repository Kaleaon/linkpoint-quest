package app.linkpoint.quest.tools

import app.linkpoint.core.image.TextureData
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.quest.xr.FirstLifePicturePick
import app.linkpoint.quest.xr.FirstLifePictureTap
import app.linkpoint.quest.xr.ProfilePicturePick
import app.linkpoint.quest.xr.ProfilePictureTap
import app.linkpoint.quest.xr.SoundPreviewPhase
import app.linkpoint.quest.xr.SoundPreviewState
import app.linkpoint.quest.xr.SoundPreviewTap
import app.linkpoint.quest.xr.VrProfilePictures
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 581 (M6 step 527)
 * lives in its own file, like sections
 * 332-580. UNVERIFIED-ON-DEVICE.
 *
 * The picture-pick / sound-preview /
 * object-notice survey found the two
 * picture picks, the profile-picture
 * cache, the sound preview state and
 * its start tap still printing names
 * (and decoded pictures) whole; the
 * object notices were already redacted
 * at step 513. All five now stand
 * redacted; the fields still carry the
 * real values. No check claims a
 * picture or sound ran on a headset.
 * Docs:
 * docs/M6-PICTURE-SOUND-SECRET-TOSTRING.md.
 */
internal fun pictureSoundSecretToStringChecks(
    seed: File,
) {
    // --- 581. M6, picture / sound
    // secret toString, step 527
    // (docs/M6-PICTURE-SOUND-SECRET-TOSTRING.md).
    val secret = "Secret527"
    val profilePick = ProfilePicturePick(
        UUID(0L, 5271L), UUID(0L, 5272L),
        "$secret Profile Texture",
    )
    check("profile picture pick hides its name") {
        val word = profilePick.toString()
        !word.contains(secret) &&
            word.contains("itemName=<redacted>") &&
            word.contains("itemId=") &&
            profilePick.itemName ==
            "$secret Profile Texture" &&
            profilePick.assetId == UUID(0L, 5272L)
    }
    val firstLifePick = FirstLifePicturePick(
        UUID(0L, 5273L), UUID(0L, 5274L),
        "$secret First Life Texture",
    )
    check("first-life picture pick hides its name") {
        val word = firstLifePick.toString()
        !word.contains(secret) &&
            word.contains("itemName=<redacted>") &&
            word.contains("assetId=") &&
            firstLifePick.itemName ==
            "$secret First Life Texture"
    }
    check("picture tap words inherit the redaction") {
        val word = listOf(
            ProfilePictureTap.Picture(profilePick),
            FirstLifePictureTap.Picture(firstLifePick),
        ).toString()
        !word.contains(secret) &&
            word.contains("itemName=<redacted>")
    }
    val cache = VrProfilePictures(
        pictures = mapOf(
            UUID(0L, 5275L) to TextureData(
                1, 1, false,
                listOf(byteArrayOf(1, 2, 3, 4)),
            ),
        ),
        failed = setOf(UUID(0L, 5276L)),
    )
    check("profile picture cache hides its pictures") {
        val word = cache.toString()
        word.contains("pictures=<redacted:1>") &&
            word.contains("failed=") &&
            cache.pictures.size == 1 &&
            cache.hasFailed(UUID(0L, 5276L))
    }
    val sound = SoundPreviewState(
        itemId = UUID(0L, 5277L),
        name = "$secret Sound",
        phase = SoundPreviewPhase.PLAYING,
    )
    check("sound preview state hides its name") {
        val word = sound.toString()
        !word.contains(secret) &&
            word.contains("name=<redacted>") &&
            word.contains("phase=PLAYING") &&
            sound.name == "$secret Sound" &&
            sound.isPlaying
    }
    val item = InventoryItem(
        id = UUID(0L, 5278L),
        parentId = UUID(0L, 5279L),
        name = "$secret Sound Item",
        assetType = 1,
        invType = 1,
        description = "$secret description",
        assetId = UUID(0L, 5280L),
    )
    val start = SoundPreviewTap.Start(item)
    check("sound start tap hides the whole item") {
        val word = start.toString()
        !word.contains(secret) &&
            word.contains("item=<redacted>") &&
            word.contains("itemId=") &&
            start.item.name == "$secret Sound Item" &&
            start.item.description ==
            "$secret description"
    }
    check("a list of the words hides every name") {
        val word = listOf(
            profilePick, firstLifePick, cache,
            sound, start,
        ).toString()
        !word.contains(secret) &&
            word.contains("<redacted")
    }
    check("all five words are overridden") {
        val xr =
            "app/src/main/kotlin/app/linkpoint/quest/xr/"
        fun overrides(path: String): Int =
            File(seed, xr + path).readText()
                .split("override fun toString")
                .size - 1
        // Five new overrides this step
        // (picture cache, profile pick,
        // first-life pick, sound state,
        // sound start tap).
        overrides("VrProfilePicture.kt") == 2 &&
            overrides("VrFirstLifePicture.kt") == 1 &&
            overrides("VrSoundPreview.kt") == 2
    }
}
