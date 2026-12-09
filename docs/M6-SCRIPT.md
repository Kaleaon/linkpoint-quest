# M6 step 177 — read an LSL script from the inventory view

Dec 9, 2026 (remote e7f1cef980a5254d723c0e7575321e26efc3e19c). The one
inventory kind no wear branch claimed after the notecard
(step 176): a tap on a script row answered "NOT
WEARABLE", while every other kind opened, wore, played
or gestured. Scripts are everywhere in Second Life —
every prim with a behaviour carries one — and a viewer
that cannot read them leaves the wearer asking a desktop
viewer what their own objects do. This step reads one: a
tap on a script row opens the script's source on the same
quad panel, paged front-to-back like a book, nine wrapped
lines a page. Still UNVERIFIED-ON-DEVICE: first run on a
Quest.

## What landed

- The fetch (`quest/session/ScriptFetch.kt`, new):
  the flat viewer's `fetchAssetText` wire for `assetType
  == 10`, verified against Linkpoint-Android core
  `ViewerSession.kt` (`fetchAssetText`, main fe51689d)
  and never re-derived: a GET over the region's
  `ViewerAsset` capability, `?lsltext_id=<assetId>`
  (`&` when the capability URL already carries a
  query), `Accept: application/octet-stream`, 20,000 ms
  timeout, a non-2xx answer throwing
  `IOException("Asset download failed (HTTP
  <status>)")` in the flat viewer's wording, and the
  body taken as UTF-8 text. An LSL script carries no
  Linden framing to parse, so there is no parser beside
  this fetch — unlike the notecard, whose step 176
  vendored the trunk's `NotecardParser`. The trunk's
  `fetchAssetText` also keeps a disk cache; the shell
  takes none — the script is re-fetched on reopen, the
  notecard's rule — so a script edited on the desktop
  reads fresh in VR.
- The region connect
  (`quest/session/RegionConnect.kt`):
  `viewerAssetCapability` already stood (step 176), and
  `suspend fetchScriptText(assetId: UUID): String` joins
  `fetchNotecardText` beside it — throwing
  `IOException` when not CONNECTED, when there is no
  HTTP client, when the region offers no ViewerAsset
  capability, or on a non-2xx answer — delegating to
  `ScriptFetch.fetch`. The fetch is NOT in
  linkpoint-base remote main (f251ca87): it lives in
  the Android trunk's core module, and the shell takes
  the trunk's wire the same way it takes the trunk's
  parser.
- The model (`quest/xr/VrScript.kt`, new):
  `SCRIPT_ASSET_TYPE = 10`, `isScriptItem(item)`,
  `SCRIPT_PAGE_LINES = 9` — the list's nine rows —
  `scriptLines(text, maxChars)` wrapping through
  `wrapDialogMessage` (blank text reads as no lines,
  so the panel draws "EMPTY SCRIPT"),
  `scriptPageCount` (at least one),
  `scriptPageRows` (forward paging — page 0 is the
  script's first lines, the opposite of chat
  scrollback's newest-first `chatPageRows`, hence its
  own paging), `scriptPageUp` / `scriptPageDown`,
  `scriptPageLabel` ("PAGE n/m"),
  `scriptTitle` (the script's name, with the "(n/m)"
  suffix when the script pages), and
  `scriptMaxChars(width, height)` — the shared wrap
  width from the list area, so paging never wraps at a
  different width than the draw (77 columns at the
  default 1024x512 panel). The paging is the notecard
  reader's shape exactly, in script names rather than
  shared — each reader stays self-contained, the
  codebase's per-feature idiom.
- The panel (`quest/xr/VrScriptPanel.kt`, new):
  `ScriptPanelState(title, text: String?, page,
  loading, failed, hover, status, statusError)` — the
  renderer wraps and pages internally from the panel
  geometry, the profile idiom. `ScriptPanelHit`
  (Prev / Next / Back; the text itself is never a
  hit), `ScriptPanelLayout` reusing the teleport-
  history picker's footer rects (PREV 0.0469 / 0.7656
  / 0.2344 / 0.0859, BACK = `ImPanelLayout.backButton`,
  NEXT 0.7188 / ...), and `renderScriptPanelPixels`
  — LOADING... / COULD NOT LOAD / EMPTY SCRIPT hints
  dim in the text area, PREV dimmed on the first page
  and NEXT on the last, the title gaining "(n/m)" when
  the script pages.
- The activity wiring (`QuestVrActivity.kt`):
  `openScript(item)` beside `openNotecard` —
  opening at once with LOADING..., a null asset id
  failing at once ("NO ASSET ID"), a null region
  connect failing at once ("NOT CONNECTED"), the
  fetch on `regionScope.launch` with the
  `scriptItem?.id == item.id` guard so a late fetch
  never writes into a closed view, and a failed fetch
  retrying on reopen, the profile idiom — no RETRY
  button. The `wearItem` branch sits beside the
  notecard's, before the animation and gesture
  branches and before the wear dispatch: a script
  opens the reader and returns. Opening a script
  closes the notecard reader — the two readers are
  mutually exclusive, so the provider never has to
  choose between them. The arms are checked before
  `wearItem` in the EntryRow dispatch, so a latched
  delete / move / copy / give / rename arm still
  claims the tap. The pixels provider branch sits
  after the notecard's, before `if (inventoryOpen)`,
  and the click-dispatch branch after the notecard's,
  before the inventory dispatch. The reader closes
  with the chat panel and on a fresh login, beside the
  notecard close — the script's text stands nowhere,
  it is re-fetched on reopen, and the page resets.

## What is NOT here

- No edit, no save, no compile: the reader reads. A
  script editor is a later chunk, and saving rides the
  trunk's `saveTaskScript` two-step `UpdateScriptTask`
  capability — the flat viewer has it, the shell does
  not yet.
- No running-state badge: the trunk's
  `ScriptRunningReply` (Low 245) already feeds the
  flat viewer's script-running states; the reader
  shows the source only, never whether the script
  runs.
- No wire change, no trunk file changed: the fetch is
  the flat viewer's wire and no parser is vendored.
- First run on a Quest.

## Verification

Harness section 231 (15 checks, 3178 total): the
fetch URL (`?` / `&`), the GET with the octet-stream
Accept and the 20 s timeout returning the body as
UTF-8, and the non-2xx throw in the flat viewer's
wording; the model (the script row claimed and the
object row not, the 77-column wrap width, the forward
pages with the clamp, the label, the title suffix);
the panel hit test (PREV / BACK / NEXT at their
centres, the text never a hit, a non-finite UV no
hit); and the render (the first page's lines bright,
LOADING... / COULD NOT LOAD / EMPTY SCRIPT dim, PREV
dimmed on the first page and NEXT on the last). The
Android compile + NDK compile + host probes + M2
verify ride `verify.sh`, as usual. Verify took one
run: exit 0, "M2 verify OK", first complete pass.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a script row now opens its source instead of
answering "NOT WEARABLE"; the next genuinely workable
M6 piece is the next run's call.
