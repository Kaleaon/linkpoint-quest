package app.linkpoint.quest.tools

import app.linkpoint.core.net.Incoming
import app.linkpoint.core.scene.AvatarAppearanceResolver
import app.linkpoint.core.scene.AvatarTextureSlots
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.SceneStore
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.session.applyAvatarAnimationMessage
import app.linkpoint.quest.session.applyAvatarAppearanceMessage
import java.util.UUID

/**
 * ProbeHarness section 439 (M6 step 385) lives in
 * its own file, like sections 332-438:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: AvatarAppearance (Low 158) sat decoded in
 * the trunk and SceneStore.applyAvatarAppearance sat
 * ready, but RegionConnect had no dispatch arm for
 * it, so the authoritative baked entry, visual
 * params and hover height were dropped on arrival
 * and the baked-texture readers only ever saw an
 * avatar object's own TextureEntry. AvatarAnimation
 * reached its sit listener but never the store.
 * Now both land in the session store through the
 * pure dispatch in AvatarStateDispatch.kt; a
 * zero-UUID message touches nothing.
 * Docs: docs/M6-AVATAR-STATE-DISPATCH.md.
 */
internal fun avatarStateDispatchChecks() {
    val avatar = UUID.randomUUID()
    val other = UUID.randomUUID()
    val bakedHead = UUID.randomUUID()
    fun face(id: UUID) = FaceAppearance(id, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f)
    fun appearance(
        id: UUID = avatar,
        params: ByteArray = byteArrayOf(10, 20, 30),
        version: Int = 7,
        hover: Vec3 = Vec3(0f, 0f, 0.25f),
    ) = Incoming.AvatarAppearance(
        avatarId = id,
        isTrial = false,
        textureEntry = TextureEntry(
            face(FaceAppearance.NULL_ID),
            mapOf(AvatarTextureSlots.HEAD_BAKED to face(bakedHead)),
        ).serialize(),
        visualParams = params,
        appearanceVersion = version,
        cofVersion = 3,
        hoverHeight = hover,
    )

    // --- 439. M6, avatar appearance + animation
    // store dispatch, step 385
    // (docs/M6-AVATAR-STATE-DISPATCH.md).
    check("appearance lands whole: baked entry, params, versions, hover") {
        val store = SceneStore()
        val before = store.version
        val landed = applyAvatarAppearanceMessage(store, appearance())
        val state = store.avatarAppearance(avatar)
        landed && state != null && store.version > before &&
            state.textures?.face(AvatarTextureSlots.HEAD_BAKED)?.textureId == bakedHead &&
            state.visualParams.contentEquals(byteArrayOf(10, 20, 30)) &&
            state.appearanceVersion == 7 && state.cofVersion == 3 &&
            state.hoverHeight == Vec3(0f, 0f, 0.25f)
    }
    check("baked slot resolves from the dispatched state, the reader path") {
        val store = SceneStore()
        applyAvatarAppearanceMessage(store, appearance())
        AvatarAppearanceResolver.bakedTextureFor(
            AvatarTextureSlots.HEAD_BAKED,
            store.avatarAppearance(avatar),
            null,
        ) == bakedHead
    }
    check("zero-UUID appearance touches nothing") {
        val store = SceneStore()
        val before = store.version
        !applyAvatarAppearanceMessage(store, appearance(id = UUID(0, 0))) &&
            store.avatarAppearance(UUID(0, 0)) == null &&
            store.version == before
    }
    check("zero-UUID animation touches nothing") {
        val store = SceneStore()
        val before = store.version
        !applyAvatarAnimationMessage(
            store,
            Incoming.AvatarAnimation(UUID(0, 0), listOf(UUID.randomUUID())),
        ) && store.avatarAppearance(UUID(0, 0)) == null &&
            store.version == before
    }
    check("animation set lands in the store") {
        val store = SceneStore()
        val anims = listOf(UUID.randomUUID(), UUID.randomUUID())
        applyAvatarAnimationMessage(store, Incoming.AvatarAnimation(avatar, anims)) &&
            store.avatarAppearance(avatar)?.animations == anims
    }
    check("unchanged animation set bumps no version") {
        val store = SceneStore()
        val anims = listOf(UUID.randomUUID())
        applyAvatarAnimationMessage(store, Incoming.AvatarAnimation(avatar, anims))
        val before = store.version
        applyAvatarAnimationMessage(store, Incoming.AvatarAnimation(avatar, anims)) &&
            store.version == before &&
            store.avatarAppearance(avatar)?.animations == anims
    }
    check("empty animation list clears the stored set") {
        val store = SceneStore()
        applyAvatarAnimationMessage(
            store,
            Incoming.AvatarAnimation(avatar, listOf(UUID.randomUUID())),
        )
        applyAvatarAnimationMessage(store, Incoming.AvatarAnimation(avatar, emptyList())) &&
            store.avatarAppearance(avatar)?.animations?.isEmpty() == true
    }
    check("appearance after animation keeps the animation set") {
        val store = SceneStore()
        val anims = listOf(UUID.randomUUID())
        applyAvatarAnimationMessage(store, Incoming.AvatarAnimation(avatar, anims))
        applyAvatarAppearanceMessage(store, appearance())
        val state = store.avatarAppearance(avatar)
        state?.animations == anims && state.appearanceVersion == 7
    }
    check("animation after appearance keeps entry and params") {
        val store = SceneStore()
        applyAvatarAppearanceMessage(store, appearance())
        applyAvatarAnimationMessage(
            store,
            Incoming.AvatarAnimation(avatar, listOf(UUID.randomUUID())),
        )
        val state = store.avatarAppearance(avatar)
        state?.textures?.face(AvatarTextureSlots.HEAD_BAKED)?.textureId == bakedHead &&
            state.visualParams.contentEquals(byteArrayOf(10, 20, 30))
    }
    check("empty visual params keep the previous set, version still moves") {
        val store = SceneStore()
        applyAvatarAppearanceMessage(store, appearance())
        applyAvatarAppearanceMessage(
            store,
            appearance(params = ByteArray(0), version = 8, hover = Vec3.ZERO),
        )
        val state = store.avatarAppearance(avatar)
        state?.visualParams?.contentEquals(byteArrayOf(10, 20, 30)) == true &&
            state.appearanceVersion == 8 && state.hoverHeight == Vec3.ZERO
    }
    check("unparseable texture entry still lands versions, never crashes") {
        val store = SceneStore()
        val landed = applyAvatarAppearanceMessage(
            store,
            appearance().copy(textureEntry = byteArrayOf(1, 2, 3)),
        )
        landed && store.avatarAppearance(avatar)?.appearanceVersion == 7
    }
    check("two avatars keep independent state") {
        val store = SceneStore()
        applyAvatarAppearanceMessage(store, appearance())
        applyAvatarAnimationMessage(
            store,
            Incoming.AvatarAnimation(other, listOf(UUID.randomUUID())),
        )
        store.avatarAppearance(avatar)?.appearanceVersion == 7 &&
            store.avatarAppearance(other)?.appearanceVersion == 0 &&
            store.avatarAppearance(other)?.animations?.size == 1
    }
    check("revision moves on each appearance") {
        val store = SceneStore()
        applyAvatarAppearanceMessage(store, appearance())
        val first = store.avatarAppearance(avatar)?.revision ?: -1
        applyAvatarAppearanceMessage(store, appearance(version = 8))
        (store.avatarAppearance(avatar)?.revision ?: -1) > first
    }
    check("store clear drops dispatched state, region-change shape") {
        val store = SceneStore()
        applyAvatarAppearanceMessage(store, appearance())
        store.clear()
        store.avatarAppearance(avatar) == null
    }
    check("animation list is copied, source mutation does not leak") {
        val store = SceneStore()
        val anims = mutableListOf(UUID.randomUUID())
        applyAvatarAnimationMessage(store, Incoming.AvatarAnimation(avatar, anims))
        anims += UUID.randomUUID()
        store.avatarAppearance(avatar)?.animations?.size == 1
    }
    check("visual params are copied, source mutation does not leak") {
        val store = SceneStore()
        val params = byteArrayOf(10, 20, 30)
        applyAvatarAppearanceMessage(store, appearance(params = params))
        params[0] = 99
        store.avatarAppearance(avatar)?.visualParams?.contentEquals(
            byteArrayOf(10, 20, 30),
        ) == true
    }
}
