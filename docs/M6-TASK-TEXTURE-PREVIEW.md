# M6 step 193 — preview a texture from the object's contents view

Dec 10, 2026 (remote 55c4297449a325b6ba83f04ea1e82447230d09d5). The step-189 doc's named later
chunk: a texture row in an object's contents answered "NOT
READABLE", while the same texture in the inventory opened
its picture since step 180 — and the stock viewer previews
a texture wherever it sits, so a wearer holding an object
full of textures had no way to see what any of them is
without taking the object apart. A texture is a picture in
the contents too; a viewer that cannot show it makes the
row a blind label. This step opens the picture from the
tap.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrTaskInventory.kt`):
  `isTaskTextureItem(item)` (asset type 0, keyed on the
  asset type alone, never the folder: the step-180 rule,
  the same shape as `isTextureItem` for inventory items,
  so a misfiled texture inside an object previews
  exactly like one in the inventory — the preview needs
  only the asset id, which `taskItemToInventoryItem`
  carries across) + `taskContentsRowOpens(item)` (a reader
  kind or a texture — the one rule the renderer and the
  dispatch share, so a row that opens something draws
  bright and a row that answers "NOT READABLE" draws
  dim). `isTaskItemReadable` is unchanged: a texture is
  not readable — the preview is not a reader.
- The view (`quest/xr/VrTaskInventoryPanel.kt`): the row
  brightness now rides `taskContentsRowOpens`, so a
  texture row draws bright beside the scripts and
  notecards, and a sound row still draws dim. No new
  panel geometry is owed — the preview is the step-180
  view, not a contents view of its own.
- The activity wiring (`QuestVrActivity.kt`): the contents
  dispatch's Row branch gains the texture arm before the
  "NOT READABLE" refusal — a texture row calls
  `openTexturePreview(taskItemToInventoryItem(item))`,
  the step-180 open with its own refusals at once ("NO
  ASSET ID", "NOT CONNECTED", "NO GETTEXTURE
  CAPABILITY"). The contents view stays open underneath
  — the open closes only the readers, never the contents
  — and the preview's BACK falls back to it: the pixels
  provider checks the preview before the contents, and
  the dispatch clears only the preview, so the view that
  shows after BACK is whichever was open underneath. The
  two preview comments now say so instead of naming the
  inventory view alone.

## What the wearer sees

- A tap on a texture row in an object's contents opens
  its picture, fitted into the panel's list area — a
  square texture reads square, a wide one reads wide —
  with the texture's name as the title and BACK
  returning to the contents underneath.
- A texture row draws bright in the contents list now,
  beside the scripts and notecards; a sound row still
  draws dim and still answers "NOT READABLE".
- While the picture fetches, the view reads "LOADING..."
  in the picture's place; a failed fetch reads "COULD NOT
  LOAD", and the status line names the miss. A failed
  fetch retries on reopen — a tap on the row re-opens the
  view and re-asks, the profile's retry-on-reopen rule —
  so no RETRY button rides this view.

## Honesty rules (all harness-checked)

- Only asset-type-0 items are textures: a script, a
  notecard, a sound, a snapshot, an object, a landmark or
  a setting never previews — a tap on one reaches its own
  opening or the "NOT READABLE" refusal, never the
  preview.
- The folder is not part of the rule: a texture inside
  any object previews. The Textures folder is where the
  grid files them — the contents view is the way to a
  misfiled one, and to one the wearer never owned in
  inventory at all.
- The preview is not a reader: `isTaskItemReadable`
  stays false for a texture, so no reader state (page,
  text, run badge) ever attaches to a previewed texture.
- The picture is the fetched asset, never a placeholder:
  the view reads LOADING... until the decode lands, and
  a fetch that fails reads COULD NOT LOAD — a texture
  that never arrives never shows another texture's
  picture.
- The fit never stretches: the picture scales at one
  scale for both axes, so its aspect is the asset's,
  never the panel's — the step-180 fit, unchanged.
- The picture is never a hit: a tap on it reads nothing,
  so the wearer cannot close the view by tapping the
  picture — BACK is the only way out, and it returns to
  the contents underneath.

## What is NOT here

- No sound preview from the contents: a tap on a sound
  row still answers "NOT READABLE". The sound preview's
  fetch tick and its status line both ride the inventory
  view (`inventoryStatus`), so the contents half needs
  its own status sink — the next genuinely workable M6
  piece, the same shape as this step.
- No script editing from the reader: the editor chunk's
  named pieces (badge, toggle, reset) are done; the
  editor itself needs `UpdateScriptTask` (Low 337,
  already in the seam) and a composer for LSL text.
- No wire change, no trunk file changed: the fetch is
  the trunk `TextureFetcher` the region connect already
  carries, the blit is the profile picture's own, and no
  new panel geometry is owed — the list area is the
  picture's area.

## Verification

Harness section 247: 5 checks; 3383 checks total, 0 failures,
exit 0, "M2 verify OK". The dispatch (only a texture opens the
preview from the contents — an eight-kinds table plus a
blank-named texture); the texture not being readable (the
preview is not a reader); the row rule (a contents row opens
exactly for a reader kind or a texture); the bridge (the
texture's asset id carried to the preview); and the render (a
texture row bright now, a sound row dim). The updated
section-243 check (readable rows bright, unreadable rows dim,
now with a sound item as the dim example) passed too. The
verify run passed on its second attempt — the first failed at
the harness compile on two missing imports
(`isTaskTextureItem` / `taskContentsRowOpens` in the harness;
the activity's own missing import was caught the same way),
fixed by adding them, no behaviour change. The Android
compile + NDK compile + host probes + M2 verify ride
`verify.sh`, as usual — the Dec 10, 2026 run: exit 0, "M2
verify OK". The saved verify log is a partial capture: the
tool-result capture truncated the harness head, so the log
holds from mid-harness through the verdict; the exit code,
the verdict line and all five section-247 PASS lines are in
it.
