# M6 step 416 — the ENTER key

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 415 recorded the gap plainly: "No
ENTER: the keyboard has no ENTER key and
DONE does not submit — a form that needs
Enter to submit cannot be submitted from
VR yet. Adding an ENTER key is a layout
change for every field and its own step."
This is that step.

The keyboard is one pure model
(`xr/VrKeyboard.kt`): layout, hit test
and rasterizer share `VrKeyboardLayout`,
so a new key is a layout entry, not a
native change — the native `xr_quad`
font already carries E/N/T/R, and the
keyboard pixels are Kotlin-drawn. Every
consumer routes through one activity
dispatch: login form fields (flat
EditTexts), chat/IM/group composers,
rename/create/search/filter drafts, and
step 415's MEDIA_PAGE. All of them apply
edits via `applyKeyboardEdit` and return
on its null — which is exactly the shape
an honest ENTER needs.

## What landed

- Layout: the bottom row gains ENTER at
  col 8 on both pages; DONE narrows from
  cols 8–9 to col 9 (its label still
  fits one column at the panel's key
  scale). SPACE keeps its three columns,
  the cursor keys, SYM/ABC toggle, "_"
  and "@" do not move — the only key
  that changed size is DONE. ENTER wears
  the teal action fill beside DONE.
- Model: `VrKeyboardKeyKind.ENTER`,
  `VrKeyboardEdit.Enter`. Pressing it
  neither uses nor clears shift and does
  not flip the page.
- MEDIA_PAGE: ENTER forwards page-first
  through step 415's path unchanged —
  session forwards only to the focused
  live page with the URL pinned, the
  Android source re-checks its guards
  (standing WEB decoder, URL, page
  finished, not paused) and dispatches a
  real `KEYCODE_ENTER` down+up pair, the
  key a hardware keyboard sends. A form
  that submits on Enter now submits
  because the wearer pressed Enter. The
  mirror draft stands (ENTER is not
  text); the keyboard stays up, so a
  submit that navigates closes it on the
  next key via the existing MEDIA PAGE
  GONE path, and DONE still closes it
  sending nothing.
- Every panel draft (login fields,
  chat/IM/group composers, rename,
  create, search, filters, memos,
  notice/profile bodies): ENTER inserts
  nothing and submits nothing.
  `applyKeyboardEdit` returns null for
  it, so each existing branch returns
  untouched and the keyboard stays up.

## Recorded choices and gaps

- ENTER does not send chat/IM/group
  messages and does not log in. DONE +
  the panel's own SEND/LOGIN button is
  the established send path; making
  ENTER a second, accidental-press-prone
  send is a behaviour choice for Joe,
  not a layout fact. Recorded unpinned.
- ENTER inserts no newline anywhere,
  including the multiline drafts
  (notice body, profile about, notes):
  the value box has no newline glyph
  and no draft's wire path was surveyed
  for embedded newlines this step, so a
  newline would be invented behaviour.
  Also Joe's call if wanted.
- DONE at one column is a smaller
  target than before; if it proves
  fiddly on-device, SPACE giving up a
  column is the alternative layout.
- Whether the offscreen WebView routes
  KEYCODE_ENTER to the DOM field (and
  triggers implicit form submission) is
  the same device check step 415
  recorded for every key.

Harness section 470
(`tools/ProbeHarnessEnterKey.kt`), 11
checks: layout on both pages (ENTER
col 8, DONE one column, SPACE three,
no overlap, on-panel), keyAt centres,
press semantics (shift/page untouched),
no panel text change, media mapping
with DONE still sending nothing, teal
render + label, session ENTER to the
focused live object page and the parcel
page under its synthetic key with the
unfocused refusal, activity/platform
pins. One pre-existing pin moved with
the layout: the bottom row now holds 8
keys, not 7 (section in
`tools/ProbeHarness.kt`). No check
claims a page field received the key.

## Next

First Quest run (media draw/touch/
drag/type/ENTER on a real page field)
or the next M6 parity piece (a caller
for the callerless controlMedia).
Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
98bd6a006cc70affccb5dfa0ca473691f5592fd1,
tree 71aa745580fe861da0288ff1ece7fb874783b147
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: run 1
failed harness compile (new section file
missing from verify.sh's explicit list,
fixed); run 2 exit 0, "M2 verify OK",
section 470 all PASS, 5597 total.
UNVERIFIED-ON-DEVICE.
