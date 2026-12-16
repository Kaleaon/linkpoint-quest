package app.linkpoint.quest.render

/**
 * Texture-alpha blend for the wearer's own faces —
 * worn-mesh attachment faces and baked system-body
 * faces (M6 step 393,
 * docs/M6-ATTACHMENT-BAKED-ALPHA-BLEND.md).
 *
 * Step 391 gave prim faces the switch: a legacy
 * face whose bound texture carries alpha draws
 * through the blend material instead of ignoring
 * the alpha. The wearer's faces kept the old rule —
 * attachment faces blended by face colour alpha
 * alone, baked body faces never blended — so a
 * sheer attachment texture, a Bakes-on-Mesh face
 * under an alpha layer, and the system body under
 * an alpha layer all drew opaque with the alpha
 * ignored: the parts an alpha layer exists to hide
 * showed as solid skin.
 *
 * Neither path needs prim faces' provenance
 * allowance. Attachment appearances come from the
 * attachment object's TextureEntry (or a baked slot
 * resolved through it, docs/M3-ATTACHMENT-TEXTURES.md)
 * and baked faces from the baked slots
 * (docs/M3-BAKED-TEXTURES.md): no GLTF material
 * governs either today, and no media texture is
 * ever resolved onto them, so the legacy diffuse
 * rule applies whole — a bound texture with alpha
 * blends the face. If a material-override path
 * ever reaches attachments, its alpha mode must
 * gate this the way [primFaceBlend]'s allowance
 * gates prims.
 *
 * The decision is made at build time, not per
 * frame: both draws already rebuild their entity
 * when the bound-texture map changes (a texture
 * landing, a preview mip promoted, an eviction
 * dropping the entry, a re-bake), and the uploaded
 * texture object carries its alpha presence with
 * it, so the rebuild that binds a texture is the
 * same rebuild that decides its blend. No instance
 * swap pass is owed here.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * Whether one worn-mesh attachment face draws
 * through the blend material. [colorAlpha] is the
 * face appearance's colour alpha — below 0.99 the
 * face blends on colour alone, the rule this path
 * always had, and it stands whatever the texture
 * does. On top of it, a bound texture carrying
 * alpha ([boundHasAlpha], the uploaded texture's
 * decoded alpha presence) blends the face.
 * [boundHasAlpha] null means no texture is bound
 * yet (still downloading, failed, or no resolved
 * id — the placeholder appearance): colour alone
 * decides, and the arrival rebuild switches.
 */
fun attachmentFaceBlend(colorAlpha: Float, boundHasAlpha: Boolean?): Boolean =
    colorAlpha < 0.99f || boundHasAlpha == true

/**
 * Whether one baked system-body face draws through
 * the blend material. The placeholder appearance
 * is opaque and the baked texture is the only
 * alpha source — an alpha layer bakes its cut-out
 * into the baked texture's alpha — so a bound
 * baked texture carrying alpha blends the face,
 * and an opaque or not-yet-bound face stays opaque.
 * A fully invisible baked slot never reaches here:
 * it hides its face outright (the hidden-face set).
 */
fun bakedFaceBlend(boundHasAlpha: Boolean?): Boolean =
    boundHasAlpha == true
