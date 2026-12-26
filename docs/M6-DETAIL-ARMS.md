# M6 step 877 — detail opens mirror their BACKs

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 876's candidate: the same transient family in
remaining detail switches beyond group/profile —
inventory folder/item, object inspect contents,
classified/place/event detail arms and drafts across
row switch in place — for state judging neither
identity nor generation.

What already stood, now pinned:

- **Inventory arms store and judge their target**:
  delete/move/copy/link/give/rename pendings carry id
  (and kind), a different row re-targets, folder row
  and BACK step-up clear pendings and drafts; trash
  purge stores its folder, judges it stale, and any
  other inventory tap disarms it.
- **Object inspect arms judge their object** (buy /
  take / take-copy / delete / return / duplicate /
  delink tap models, rename/description armed-for),
  and `openObjectInspect` disarms them all; task
  contents open and BACK disarm copy/move/delete.
- **Classified delete/edit judge a replaced record**
  (CLASSIFIED CHANGED), and detail open already
  cleared delete, edit and snapshot.

The real set:

- **Place/event teleport asks stood across every
  switch except BACK.** Row open, the detail-gone
  fallback (a fresh answer dropping the open detail
  to the list) and a fresh search all left
  `placeTeleportFetch`/`placeParcelInfoReply` (event
  likewise) standing, though detail BACK and
  clear-search clear them. The stashed reply then
  teleported the wearer from the list — or from
  another detail opened after the fallback, whose
  own TELEPORT tap was inert while the old ask stood.
- **Classified detail open left its teleport send
  standing** (token/flag, `clearClassifiedDetail`'s
  set), and **a fresh classified search left the
  whole detail standing** over the new results,
  arms and draft included — place/event fresh
  searches reset their detail.
- **Pick detail open mirrored neither clear** the
  profile-classified opener does (`clearPickDetail`
  + `clearProfileClassifiedDetail`): a replaced
  pick's snapshot/teleport and the classified detail
  beside it stood.
- **Notecard and script opens left other readers
  standing.** Texture and snapshot opens close all
  three other readers; notecard closed none, script
  only the notecard — a BACK could fall back to a
  stale reader.
- **Object inspect open left the previous object's
  contents standing** (`closeInspectPanel` closes
  them; the opener did not), arms included, over
  the new object's inspector.
- **Inventory folder switch cleared pendings at two
  of three callers**: row open and BACK cleared them
  by hand, the chat INVENTORY reopen to the root did
  not. And **panel close left the inventory arms,
  rename/new-folder drafts and trash purge standing**
  (pickers and readers closed), though BACK-to-root
  disarms them outright — a reopened inventory drew
  lit arms for a pick made before the close.

## Fix

- Place/event row open, detail-gone fallback and
  fresh search clear the teleport fetch and stashed
  reply, the detail BACK's set.
- `openClassifiedDetail` bumps the teleport token
  and clears the flag; `searchClassifiedsByText`
  clears the standing detail whole.
- `openPickDetail` clears pick and profile-classified
  detail before setting its own, the mirror image.
- `openNotecard` closes script/texture/snapshot;
  `openScript` closes texture/snapshot beside the
  notecard — one reader at a time, every opener.
- `openObjectInspect` closes task contents with the
  rest of the `closeInspectPanel` set.
- `openInventoryFolder` itself clears all six
  pendings, both drafts and the trash purge (arms
  stay latched, the step-up rule); `closeChatPanel`
  disarms the inventory arms/drafts/purge and clears
  the link-picker status it alone left standing.

## Verify

Harness section 931 (10 checks, 9825 total): the doc
is referenced; place/event ask clears counted at
their sites; classified/pick/inspect/folder/reader
opens carry their mirror sets; panel close disarms
inventory. Whole verify.sh: harness + Android
compile pass, native 127 expected (NDK gone).

Next: first Quest run (arm place TELEPORT, fresh
search drops the place — no teleport fires from the
list; open contents, tap another object — inspector
alone; close panel with DELETE lit, reopen
INVENTORY — nothing lit; open a notecard over a
texture preview — BACK lands on the list, not the
picture).
Candidate: same transient family in remaining
sub-view switches beyond detail (mute detail,
parcel/estate, sit/lure/request detail arms across
row switch in place), for state judging neither
identity nor generation. Layer 2 still base-blocked.

## Landing

Remote 5f0612a895c3ff9669d766afe06f3e0d79dcfacd,
tree ae5838c9c3abe694188df479b3857b172e050c0b
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 931, 10 checks, 9825 total; whole
verify.sh section 931 all 10 PASS, no FAIL, harness
+ Android compile passed (set -e reached native),
native 127 expected (NDK gone). Local 5813e94c.
UNVERIFIED-ON-DEVICE.
