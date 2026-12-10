# M6 step 180 — preview a texture from the inventory view

Dec 9, 2026 (remote 8d3f4933). The one inventory kind no wear branch
claimed after the calling card (step 179): a tap on a
texture row answered "NOT WEARABLE", while every other
kind opened, wore, played, gestured, read, teleported
or profiled — and the stock viewer previews a texture,
so a wearer holding a texture had no way to see what
it is from the inventory view at all. A texture is a
picture in the inventory; a viewer that cannot show it
makes the row a blind label. This step opens the
picture from the tap. Since step 193 the same preview opens
from an object's contents view too
(docs/M6-TASK-TEXTURE-PREVIEW.md) — a texture row there draws
bright and taps to its picture, with BACK returning to the
contents underneath.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrTexturePreview.kt`):
  `isTextureItem(item)` (asset type 0, keyed on the
  asset type alone, never the folder: the Textures
  folder is where the grid files them, but a misfiled
  texture — or one in a subfolder the wearer opened —
  is still a texture, and the preview needs only the
  asset id — the trunk's `TEXTURE_ASSET_TYPE`, already
  carried by the profile-picture picker, so no new
  constant is owed) + `texturePreviewFit` (the texture
  scaled to the list area at the largest scale that
  fits both ways, centred, never stretched: the wider
  side binds when the texture is wider than the area
  and the taller side when it is taller, and a texture
  exactly the area's size fills it exactly).
- The view (`quest/xr/VrTexturePreviewPanel.kt`):
  `TexturePreviewPanelState` (title / the decoded
  `TextureData` / loading / failed / hover / status) +
  `TexturePreviewPanelLayout` (BACK alone — the
  notecard reader's BACK rect, so the hand finds it in
  the same place; a single picture has no pages to
  walk, so no PREV / NEXT rides this view) +
  `renderTexturePreviewPanelPixels` (the title, the
  picture blitted fitted into the list area through the
  profile picture's `blitTextureData` — level 0 is
  bottom-row-first, so the rows flip, and a partly
  transparent pixel blends src-over the panel instead
  of punching a hole in it — the fetch states reading
  in the picture's place, centred in the area, dim:
  "LOADING..." while the fetch is in flight, "COULD
  NOT LOAD" when it fails).
- The fetch (the profile picture's tick, M6 step 96):
  the picture arrives over the region's `GetTexture`
  capability through the trunk's `TextureFetcher` —
  the baked-texture path (M3) and the profile
  picture's path, the same shape with a different
  caller: request once (the fetcher dedups), peek each
  frame in the pixels provider, so the picture lands
  on the panel the frame it decodes. A failed fetch
  marks the preview failed, so the view reads COULD
  NOT LOAD instead of retrying every frame — the
  failure clears on reopen, so reopening retries it.
  No new wire: the fetcher already rides the region
  connect, and no new region-connect method is owed.
- The activity wiring (`QuestVrActivity.kt`): the
  `wearItem` branch before the wear dispatch, beside
  the notecard's, the script's, the landmark's and the
  calling card's — a texture row calls
  `openTexturePreview(item)`, which opens at once with
  LOADING..., failing at once with "NO ASSET ID" for a
  texture with no asset id, "NOT CONNECTED" with no
  region connect, and "NO GETTEXTURE CAPABILITY" when
  the caps map carries no GetTexture (the caps map
  stands by the time the wearer browses inventory, so
  a missing capability never lands later — the
  notecard's "NO VIEWERASSET CAPABILITY" idiom). The
  open closes the notecard and script readers: the
  three readers share the inventory view, and only one
  reads at a time. The arms still win over it:
  `wearItem` is only reached when DELETE, MOVE, COPY,
  GIVE, RENAME and NEW FOLDER are all disarmed, so a
  tap on a texture while an arm is latched does the
  arm's action and never opens a preview. The preview
  closes with the chat panel and on a fresh login, the
  notecard reader's rule.

## What the wearer sees

- A tap on a texture row in any folder opens its
  picture, fitted into the panel's list area — a
  square texture reads square, a wide one reads wide —
  with the texture's name as the title and BACK
  returning to the inventory view underneath.
- While the picture fetches, the view reads
  "LOADING..." in the picture's place; a failed fetch
  reads "COULD NOT LOAD", and the status line names
  the miss ("NO ASSET ID", "NOT CONNECTED", "NO
  GETTEXTURE CAPABILITY"). A failed fetch retries on
  reopen — a tap on the row re-opens the view and
  re-asks, the profile's retry-on-reopen rule — so no
  RETRY button rides this view.
- A texture row tapped while DELETE, MOVE, COPY, GIVE,
  RENAME or NEW FOLDER is armed does the arm's action,
  never a preview.

## Honesty rules (all harness-checked)

- Only asset-type-0 items are textures: a folder
  could hold other kinds (a misfiled item, a subfolder's
  link), and those never preview — a tap on one reaches
  the wear dispatch, never the preview.
- The folder is not part of the rule: a texture in any
  folder previews. The Textures folder is where the
  grid files them — the inventory view is the way to a
  misfiled one.
- The picture is the fetched asset, never a placeholder:
  the view reads LOADING... until the decode lands, and
  a fetch that fails reads COULD NOT LOAD — a texture
  that never arrives never shows another texture's
  picture.
- The fit never stretches: the picture scales at one
  scale for both axes, so its aspect is the asset's,
  never the panel's.
- The picture is never a hit: a tap on it reads
  nothing, so the wearer cannot close the view by
  tapping the picture — BACK is the only way out, and
  it sits where the notecard reader's BACK sits.
- A texture with no asset id is still a texture row —
  the open refuses it at once with "NO ASSET ID" and
  never asks the grid for an id it never sent.

## What is NOT here

- No sound preview: a tap on a sound row still answers
  "NOT WEARABLE" — the shell carries no audio playback
  surface yet, so playing a sound waits on one. The
  texture preview is the picture half only.
- No texture editing, saving, or applying: the preview
  shows the texture, nothing more — setting it as a
  profile picture rides the step-101 picker, and
  applying it to a face rides the attachment-face
  textures (M3), so this view is the way to look, not
  a second copy of either.
- No wire change, no trunk file changed: the fetch is
  the trunk `TextureFetcher` the region connect already
  carries, the blit is the profile picture's own, and
  no new panel geometry is owed — the list area is the
  picture's area.
