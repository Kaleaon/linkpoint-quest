# M6, step 77 — create a landmark at the wearer's current position from VR

Landed Dec 7, 2026 — remote `e9adacd74fc0ebe56791378d82b4b54106022912` — UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What it is

The landmark picker (step 21) lists the wearer's
landmarks and teleports to them; it could never make one.
NEW LANDMARK now sits on the picker — full width, teal,
in the free band between the rows and the footer, the
list layout's create rect, the group-roles view's CREATE
/ EDIT POWERS button's shape — and creates a landmark
where the wearer stands. A first tap arms the create and
opens the VR keyboard for the name, prefilled with the
current region name (the stock viewer's own default for
a new landmark); DONE on the keyboard returns to the
picker with the draft standing, and a second tap on NEW
LANDMARK applies it. A tap on NEW LANDMARK with a blank
draft re-opens the keyboard instead of sending a packet
the grid would reject — a blank name can be fixed in
place — and BACK closes the picker with the arm dropped
and the draft cleared. A tap on a landmark row while the
arm is latched abandons the create — the arm drops and
the draft clears, then the tap proceeds as a teleport —
so a standing draft can never fire later by surprise.

## The wire

`CreateInventoryItem` (Low 305), ported field-for-field
from linkpoint-base — the android trunk carries no
builder for it (docs/SEAM.md). The new builder rides
the vendored trunk's `Messages.kt` beside
`createInventoryFolder`, and `Msg.CreateInventoryItem`
joins `Wire.kt` at Low 305.

Each create sends one reliable `CreateInventoryItem`
carrying the Landmarks folder's id, a zero TransactionID,
next-owner mask 0x7FFFFFFF, Type = AT_LANDMARK (3),
InvType = IT_LANDMARK (3), WearableType 0, and the name
(the description rides empty — the picker has no
description field). The simulator builds the landmark
asset from where the agent stands (the base's
`ViewerSession.createLandmark`, Lumiya's
DoCreateNewLandmark), so no asset data and no position
are sent, and the created item's id is sim-assigned: it
arrives via UpdateCreateInventoryItem / the folder's next
fetch, and is never invented — the caller re-fetches the
Landmarks folder after a successful send (the step-44
copy rule) instead of echoing a row.

A create on the harness fixture ("Home Base" / "my
spot", into the 41414141-… folder) is 95 bytes (32 +
4 + 16 + 16 + 4 + 3 + 11 + 9) — AgentData 32,
CallbackID 4, folder 16, TransactionID 16,
next-owner mask 4, the three type bytes, and the two
`str1` fields (each a length byte + the text + its NUL).

## The model

`VrLandmarks.kt` gains the create arm and its
validation, the new-folder arm's shape (step 42):

- `LandmarkCreate` — whether NEW LANDMARK is latched:
  `toggleArmed` / `disarm`, `EMPTY` the disarmed
  fresh-login state. The draft itself lives on the
  activity with the keyboard cursor (the rename draft's
  pattern), so the keyboard can type it while the arm
  says the picker is creating.
- `validateLandmarkName` refuses only a blank name
  ("NAME CANNOT BE BLANK") — a no-op write the grid
  would reject. A name that duplicates a landmark the
  wearer already has is NOT refused: the grid permits
  same-name landmarks, and inventing a refusal would lie
  about the grid.
- `LANDMARK_NAME_MAX_LENGTH` is 63, the viewer's name
  cap: the activity trims the draft as it is typed, so
  the name the wearer sees is the name the grid gets —
  and the trunk builder truncates to 63 as well, so a
  long name can never overrun the packet either way.

## The send

`RegionConnect.createLandmark(landmarksFolderId, name,
description = "")` — a reliable `CreateInventoryItem`
with the landmark fields; false, sending nothing, when
not CONNECTED or with no circuit, or with a blank name.
The folder id comes from the caller — the activity
resolves it from the inventory skeleton
(`VrInventory.folderByType(3)`), the same lookup the
picker lists from — because this connect owns no
inventory record of its own.

## The view

The picker's NEW LANDMARK button sits at y 340..384 px,
the list layout's create rect — the band the picker
previously left as dead space (a tap there was a no-op
until this step). It draws teal always, lit (the hover
fill) while the arm is latched, so the wearer sees the
arm is live before tapping a row. The keyboard opens on
a new `LoginFormField.LANDMARK` field — the CHAT
discipline, no form rect, opened from the picker, never
from a form tap — with its own draft and cursor, so a
landmark typed after a folder starts prefilled with the
region name, not the folder's. DONE returns to the
picker with the status naming the landmark to create
("CREATE LANDMARK <name>") — or the refusal, when the
draft cannot be sent. On a successful send the arm
drops, the draft clears, the status reads "CREATED
<name>", and the picker stays open — the new row
appears when the Landmarks re-fetch lands. On a failed
send the draft stands, so the wearer retries from the
same name. A fresh login clears the arm and the draft
with the picker, and closing the chat panel does the
same — a standing draft can never fire into another
login.

## What it is not

- No description field: the picker has no composer for
  one, so the description rides empty — the grid accepts
  it, and the landmark is named, placed and usable.
- No local echo: the new landmark's id is sim-assigned,
  so no row appears until the re-fetch lands — a row
  that appears then vanishes would read as broken.
- No duplicate-name refusal: the grid permits
  same-name landmarks, so the shell does not invent one.
- No Layer 2: other residents learn of nothing here —
  the landmark is the grid's own record, sent, not
  streamed.

## Verification

ProbeHarness section 131 (7 checks, harness 2007 total):
the validation (blank refused, a real name and a
duplicate allowed); the arm (toggle and disarm, EMPTY
disarmed, the 63-character cap); the connect send
(reliable, 95 bytes for the fixture create, read back
field-for-field with the zero TransactionID, the
0x7FFFFFFF mask, types 3 / 3 / 0 and the name and
description); before connect sending nothing and a
blank name sending nothing; the layout (the band hit
reading NEW LANDMARK, the gaps and non-finite UV
reading no hit); the band rect (inside the panel,
between the rows and the footer, overlapping neither);
the render (NEW LANDMARK lit while the arm is latched
and teal while it is not).
Verify note: verify.sh Dec 7, 2026 — ProbeHarness 2007 checks, 0 failures (section 131: 7/7); Android compile clean (pre-existing warnings only); native host tests all 0 failures; "M2 verify OK", exit 0.
Still owed: first run on a Quest.
