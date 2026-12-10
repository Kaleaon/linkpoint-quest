# M6 step 187 — preview a snapshot from the inventory view

Dec 9, 2026 (remote 724308e18499d737f86457da543b0263936025c9). The one inventory kind no wear branch
claimed after the sound (step 181): a tap on a
snapshot row answered "NOT WEARABLE", while every other
kind opened, wore, played, gestured, read, teleported,
profiled or previewed — and the stock viewer previews a
snapshot, so a wearer holding a snapshot had no way to see
what it is from the inventory view at all. A snapshot is a
picture in the inventory; a viewer that cannot show it
makes the row a blind label. This step opens the
picture from the tap.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrSnapshotPreview.kt`):
  `SNAPSHOT_ASSET_TYPE` 15 (Lumiya's
  `SLInventoryType.IT_SNAPSHOT(15)`, the SL wiki's
  AT_SNAPSHOT) + `isSnapshotItem(item)` (asset type 15,
  keyed on the asset type alone, never the folder: the
  Snapshots folder is where the grid files them, but a
  misfiled snapshot — or one in a subfolder the wearer
  opened — is still a snapshot, and the preview needs
  only the asset id).
- The view: the texture preview's own panel + renderer
  (`VrTexturePreviewPanel`, no new panel file) — the
  snapshot's name as the title, the picture blitted
  fitted into the list area through the profile picture's
  `blitTextureData` (`texturePreviewFit`, the shared fit:
  a 4:3 snapshot scales to 336×252 at the default panel),
  the fetch states reading in the picture's place,
  centred in the area, dim: "LOADING..." while the fetch
  is in flight, "COULD NOT LOAD" when it fails — and
  BACK alone in the footer, the notecard reader's rect,
  so the hand finds it in the same place. A single
  picture has no pages to walk, so no PREV / NEXT rides
  this view.
- The fetch (the profile picture's tick, M6 step 96):
  the picture arrives over the region's `GetTexture`
  capability through the trunk's `TextureFetcher` —
  the baked-texture path (M3) and the profile picture's
  path, the same shape with a different caller: request
  once (the fetcher dedups), peek each frame in the
  pixels provider, so the picture lands on the panel the
  frame it decodes. A failed fetch marks the preview
  failed, so the view reads COULD NOT LOAD instead of
  retrying every frame — the failure clears on reopen,
  so reopening retries it. No new wire: the fetcher
  already rides the region connect, and no new
  region-connect method is owed.
- The activity wiring (`QuestVrActivity.kt`): the
  `wearItem` branch before the wear dispatch, beside
  the texture's — a snapshot row calls
  `openSnapshotPreview(item)`, which opens at once with
  LOADING..., failing at once with "NO ASSET ID" for a
  snapshot with no asset id, "NOT CONNECTED" with no
  region connect, and "NO GETTEXTURE CAPABILITY" when
  the caps map carries no GetTexture (the caps map
  stands by the time the wearer browses inventory, so
  a missing capability never lands later — the
  notecard's "NO VIEWERASSET CAPABILITY" idiom). The
  open closes the notecard, script and texture readers:
  the four readers share the inventory view, and only
  one reads at a time — and opening a texture closes
  the snapshot preview the same way, so the shared
  panel never has to choose. The arms still win over it:
  `wearItem` is only reached when DELETE, MOVE, COPY,
  GIVE, RENAME and NEW FOLDER are all disarmed, so a
  tap on a snapshot while an arm is latched does the
  arm's action and never opens a preview. The preview
  closes with the chat panel and on a fresh login, the
  texture preview's rule.

## Why a snapshot rides the texture fetch

A snapshot's asset is a JPEG2000 image in the asset
system — the same format the trunk's `TextureFetcher`
decodes — and the inventory type is a classification,
not a format: Lumiya files it as IT_SNAPSHOT(15)
beside IT_TEXTURE(0), and the stock viewer shows a
snapshot through its texture preview. GetTexture serves
an asset by id, never by inventory type, so the
snapshot's asset id fetches exactly like a texture's.
If the grid ever refuses a snapshot's asset id over
GetTexture, the view reads COULD NOT LOAD — the
fetch-failure path, never another picture's pixels —
and the refusal is visible on the status line, never
silent. That is the one assumption this step carries,
and it is UNVERIFIED-ON-DEVICE like everything else
here.

## What the wearer sees

- A tap on a snapshot row in any folder opens its
  picture, fitted into the panel's list area — a 4:3
  snapshot reads 4:3, a wide one reads wide — with
  the snapshot's name as the title and BACK returning
  to the inventory view underneath.
- While the picture fetches, the view reads
  "LOADING..." in the picture's place; a failed fetch
  reads "COULD NOT LOAD", and the status line names
  the miss ("NO ASSET ID", "NOT CONNECTED", "NO
  GETTEXTURE CAPABILITY"). A failed fetch retries on
  reopen — a tap on the row re-opens the view and
  re-asks, the profile's retry-on-reopen rule — so no
  RETRY button rides this view.
- A snapshot row tapped while DELETE, MOVE, COPY, GIVE,
  RENAME or NEW FOLDER is armed does the arm's action,
  never a preview.

## Honesty rules (all harness-checked)

- Only asset-type-15 items are snapshots: a folder
  could hold other kinds (a misfiled item, a subfolder's
  link), and those never preview — a tap on one reaches
  the wear dispatch, never the preview.
- A snapshot is not a texture: the kinds stay disjoint
  even though they share the panel — `isTextureItem`
  refuses a snapshot and `isSnapshotItem` refuses a
  texture, so the wear dispatch can never route one
  kind down the other's branch by mistake.
- The folder is not part of the rule: a snapshot in any
  folder previews. The Snapshots folder is where the
  grid files them — the inventory view is the way to a
  misfiled one.
- The picture is the fetched asset, never a placeholder:
  the view reads LOADING... until the decode lands, and
  a fetch that fails reads COULD NOT LOAD — a snapshot
  that never arrives never shows another snapshot's
  picture.
- The fit never stretches: the picture scales at one
  scale for both axes, so its aspect is the asset's,
  never the panel's.
- The picture is never a hit: a tap on it reads
  nothing, so the wearer cannot close the view by
  tapping the picture — BACK is the only way out, and
  it sits where the notecard reader's BACK sits.
- A snapshot with no asset id is still a snapshot row —
  the open refuses it at once with "NO ASSET ID" and
  never asks the grid for an id it never sent.

## What is NOT here

- The row reads "(Item)", not "(Snapshot)": the trunk's
  `assetTypeLabelFor` table carries no Snapshot label, so
  the row names the kind only by the preview it opens, not
  by its label. A label is the table owner's chunk, not
  this step's.
- No snapshot taking from VR: the wearer previews a
  snapshot they already own; capturing a new one from
  the headset is a later chunk (the Filament frame is
  already on the panel — the capture is the missing
  half).
- No snapshot editing, saving, or applying: the preview
  shows the snapshot, nothing more.
- No wire change, no trunk file changed: the fetch is
  the trunk `TextureFetcher` the region connect already
  carries, the blit is the profile picture's own, and
  no new panel geometry is owed — the list area is the
  picture's area.
