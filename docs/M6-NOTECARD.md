# M6 step 176 — read a notecard from the inventory view

Dec 9, 2026 (remote 8013f13043560ecfc9d8af2a7d738a89836d243e). The one
inventory kind no wear branch claimed: a tap on a
notecard row answered "NOT WEARABLE", while every other
kind opened, wore, played or gestured. Notecards are
everywhere in Second Life — land rules, group charters,
script instructions, welcome cards — and a viewer that
cannot read them leaves the wearer asking a desktop
viewer. This step reads one: a tap on a notecard row
opens the card's text on the same quad panel, paged
front-to-back like a book, nine wrapped lines a page.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The parser
  (`core/inventory/NotecardParser.kt`, vendored):
  byte-identical to Linkpoint-Android main fe51689d
  (git blob `2964a4a1c98f25dbac530f6e61e622fd39641289`,
  verified against the remote tree). Pure Kotlin,
  self-contained: the Linden text version 2 framing,
  the `Text length` byte count read past an embedded-
  items block with nested braces, CRLF line endings,
  the plain-UTF-8 fallback with a BOM stripped, and
  trailing NULs stripped from the body slice. It is a
  copy, not a port — the trunk's parser, taken whole,
  so the Quest shell reads exactly what the flat
  viewer reads.
- The fetch (`quest/session/NotecardFetch.kt`, new):
  the flat viewer's `fetchNotecardText` wire, verified
  against Linkpoint-Android core `ViewerSession.kt:2584`
  and never re-derived: a GET over the region's
  `ViewerAsset` capability, `?notecard_id=<assetId>`
  (`&` when the capability URL already carries a
  query), `Accept: application/octet-stream`, 25,000 ms
  timeout, a non-2xx answer throwing
  `IOException("Could not download notecard (HTTP
  <status>.)")` in the flat viewer's wording, and the
  body text through `NotecardParser.extractBodyText`.
- The region connect
  (`quest/session/RegionConnect.kt`):
  `viewerAssetCapability` beside `textureCapability`
  (the capability named `ViewerAsset`, from the seed
  caps), and `suspend fetchNotecardText(assetId:
  UUID): String` — throwing `IOException` when not
  CONNECTED, when there is no HTTP client, when the
  region offers no ViewerAsset capability, or on a
  non-2xx answer — delegating to `NotecardFetch.fetch`.
  The fetch is NOT in linkpoint-base remote main
  (f251ca87): it lives in the Android trunk's core
  module, and the shell takes the trunk's wire the
  same way it takes the trunk's parser.
- The model (`quest/xr/VrNotecard.kt`, new):
  `NOTECARD_ASSET_TYPE = 7`, `isNotecardItem(item)`,
  `NOTECARD_PAGE_LINES = 9` — the list's nine rows —
  `notecardLines(text, maxChars)` wrapping through
  `wrapDialogMessage` (blank text reads as no lines,
  so the panel draws "EMPTY NOTECARD"),
  `notecardPageCount` (at least one),
  `notecardPageRows` (forward paging — page 0 is the
  card's first lines, the opposite of chat scrollback's
  newest-first `chatPageRows`, hence its own paging),
  `notecardPageUp` / `notecardPageDown`,
  `notecardPageLabel` ("PAGE n/m"),
  `notecardTitle` (the card's name, with the "(n/m)"
  suffix when the card pages), and
  `notecardMaxChars(width, height)` — the shared wrap
  width from the list area, so paging never wraps at a
  different width than the draw (77 columns at the
  default 1024x512 panel).
- The panel (`quest/xr/VrNotecardPanel.kt`, new):
  `NotecardPanelState(title, text: String?, page,
  loading, failed, hover, status, statusError)` — the
  renderer wraps and pages internally from the panel
  geometry, the profile idiom. `NotecardPanelHit`
  (Prev / Next / Back; the text itself is never a
  hit), `NotecardPanelLayout` reusing the teleport-
  history picker's footer rects (PREV 0.0469 / 0.7656
  / 0.2344 / 0.0859, BACK = `ImPanelLayout.backButton`,
  NEXT 0.7188 / ...), and `renderNotecardPanelPixels`
  — LOADING... / COULD NOT LOAD / EMPTY NOTECARD
  hints dim in the text area, PREV dimmed on the
  first page and NEXT on the last, the title gaining
  "(n/m)" when the card pages.
- The activity wiring (`QuestVrActivity.kt`):
  `openNotecard(item)` beside `openInventoryFolder` —
  opening at once with LOADING..., a null asset id
  failing at once ("NO ASSET ID"), a null region
  connect failing at once ("NOT CONNECTED"), the
  fetch on `regionScope.launch` with the
  `notecardItem?.id == item.id` guard so a late fetch
  never writes into a closed view, and a failed fetch
  retrying on reopen, the profile idiom — no RETRY
  button. The `wearItem` branch at the top, before the
  animation and gesture branches and before the wear
  dispatch: a notecard opens the reader and returns.
  The arms are checked before `wearItem` in the
  EntryRow dispatch, so a latched delete / move / copy
  / give / rename arm still claims the tap. The pixels
  provider branch sits before `if (inventoryOpen)`,
  and the click-dispatch branch before the inventory
  dispatch. The reader closes with the chat panel and
  on a fresh login, beside the mute-list close — the
  card's text stands nowhere, it is re-fetched on
  reopen, and the page resets.

## What is NOT here

- No edit, no save: the reader reads. A notecard
  editor is a later chunk, and it needs the base
  notecard-save verb that does not exist yet.
- No embedded-item opening: an embedded landmark or
  texture inside a card is not a tap target — the
  parser skips the embedded-items block, and the
  reader shows the text only.
- No wire change, no trunk file changed: the fetch is
  the flat viewer's wire and the parser is the trunk's
  file, taken whole. SEAM.md pins the vendored blob.
- First run on a Quest.

## Verification

Harness section 230 (21 checks, 3163 total): the
vendored blob sha; the parser goldens mirrored from
the trunk test (the multi-byte UTF-8 round-trip with
braces in the body, the embedded-items block with
nested braces before the outer `Text length`, CRLF +
an empty notecard, the plain-UTF-8 BOM fallback, the
trailing-NUL strip); the fetch URL (`?` / `&`), the
GET with the octet-stream Accept and the 25 s timeout,
and the non-2xx throw in the flat viewer's wording;
the model (the notecard row claimed and the object row
not, the 77-column wrap width, the forward pages with
the clamp, the label, the title suffix); the panel hit
test (PREV / BACK / NEXT at their centres, the text
never a hit, a non-finite UV no hit); and the render
(the first page's lines bright, LOADING... / COULD NOT
LOAD / EMPTY NOTECARD dim, PREV dimmed on the first
page and NEXT on the last). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`,
as usual. Verify took one run: exit 0, "M2 verify OK",
first complete pass.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a notecard row now opens its text instead of
answering "NOT WEARABLE"; the next genuinely workable
M6 piece is the next run's call.
