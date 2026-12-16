package app.linkpoint.quest.session

import app.linkpoint.core.net.Incoming
import app.linkpoint.core.scene.SceneStore
import java.util.UUID

/**
 * Avatar appearance / animation state dispatch (M6
 * step 385 — docs/M6-AVATAR-STATE-DISPATCH.md).
 *
 * The gap: `AvatarAppearance` (Low 158) sat decoded in
 * the vendored trunk and [SceneStore.applyAvatarAppearance]
 * sat ready beside it, but the region connect's message
 * dispatch had no arm for it, so every appearance the
 * grid sent fell into the else-drop. The baked-texture
 * and attachment-face readers
 * ([BakedTextures] / [AttachmentFaceTextures]) read
 * exactly this store state, so they only ever saw what
 * an avatar object's own TextureEntry carried — never
 * the authoritative baked entry, visual params, or
 * hover height the grid sends in `AvatarAppearance`.
 * `AvatarAnimation` (High 20) reached its listener
 * (the sit confirmation) but likewise never reached
 * [SceneStore.applyAvatarAnimation], so the store's
 * per-avatar animation set stayed empty forever.
 *
 * These two functions are the whole dispatch rule,
 * kept pure of the circuit so the harness can drive
 * them against a bare store: a message naming the
 * zero UUID names nobody and touches nothing (false);
 * any other message lands in the store whole (true) —
 * the store owns the merge (authoritative TextureEntry
 * merge, empty visual params keep the previous set,
 * an unchanged animation set bumps no version).
 * Nothing is sent back: appearance and animation are
 * the grid telling us, never a question to answer.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The zero UUID: a message naming it names nobody. */
val AVATAR_STATE_ZERO_UUID: UUID = UUID(0, 0)

/**
 * Land one decoded `AvatarAppearance` in [store].
 * Returns false, store untouched, when the message
 * names the zero UUID.
 */
fun applyAvatarAppearanceMessage(
    store: SceneStore,
    message: Incoming.AvatarAppearance,
): Boolean {
    if (message.avatarId == AVATAR_STATE_ZERO_UUID) return false
    store.applyAvatarAppearance(
        avatarId = message.avatarId,
        textureEntryBytes = message.textureEntry,
        visualParams = message.visualParams,
        appearanceVersion = message.appearanceVersion,
        cofVersion = message.cofVersion,
        hoverHeight = message.hoverHeight,
    )
    return true
}

/**
 * Land one decoded `AvatarAnimation` in [store].
 * Returns false, store untouched, when the message
 * names the zero UUID. An empty animation list is a
 * real answer — the avatar stopped everything — and
 * clears the stored set.
 */
fun applyAvatarAnimationMessage(
    store: SceneStore,
    message: Incoming.AvatarAnimation,
): Boolean {
    if (message.avatarId == AVATAR_STATE_ZERO_UUID) return false
    store.applyAvatarAnimation(message.avatarId, message.animations)
    return true
}
