# M6 — profile picks + classifieds lists (step 380)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Survey, verified in code: the vendored trunk
already decoded both list replies —
`Incoming.AvatarPicksReply` (AvatarPicksReply,
Low 178) and `Incoming.AvatarClassifiedReply`
(AvatarClassifiedReply, Low 42) — and carried
both summary models (`AvatarPickSummary`,
`AvatarClassifiedSummary`), but nothing
dispatched either reply, nothing asked for
either list, and no panel showed them. The
request builders are base-only:
linkpoint-base's `avatarPicksRequest` /
`avatarClassifiedsRequest` are GenericMessage
method calls ("avatarpicksrequest" /
"avatarclassifiedsrequest", one parameter, the
avatar id as a NUL-terminated string), the same
shape the step-349 notes ask already sends over
the vendored `genericMessage` builder (its str1
parameter carries the trailing NUL the base
appends by hand). So no trunk change rides this
step and no SEAM entry is owed — the shell sends
the base's shape directly, as it does for notes.
A resident's profile picks and classifieds —
their own included — could not be read from VR
at all.

## What landed

- `VrProfileLists.kt` (pure): the cycle
  (about → picks → classifieds → about) and its
  button label naming the next tap's destination
  (PICKS / CLASSIFIEDS / PROFILE), the visibility
  rule (a record stands — peer or own alike), the
  per-login cache for both lists (the notes
  cache's shape: empty list a real answer,
  distinct from never-asked and asked-and-failed;
  cached names stand through a re-ask), and the
  block text (numbered names, blank reads "-",
  a name's line breaks flatten so one entry is
  one numbered line; NO PICKS LISTED / NO
  CLASSIFIEDS LISTED for the grid's empty answer;
  LOADING... / COULD NOT LOAD while nothing is
  cached).
- Panel: one cycle button in the title row's
  free span (x 252..416 at the default panel,
  between 1ST LIFE and the centred title, 12 px
  clear each side — no standing rect moves),
  lit while a list tab shows, "CLASSIFIEDS"
  stepping down to line type in the 164 px span.
  A list tab swaps the ABOUT block for the
  numbered names under a PICKS: / CLASSIFIEDS:
  label, riding the about's wrap, four-line
  paging and FILTER whole. The edit band holds
  REFRESH full width on a list tab — the edits
  rewrite the about / URL / notes, never a list.
- RegionConnect: `requestAvatarPicks` /
  `requestAvatarClassifieds` send the base's
  GenericMessage shapes, reliable, false and
  nothing sent when not connected; both replies
  dispatch to new listeners.
- Activity: entering a list tab asks the grid
  (cached names stay on show while the ask is in
  flight), the tab's REFRESH re-asks the standing
  list beside the profile, each ask ages out on
  its own record-timeout clock marking that list
  failed, and the tabs are exclusive (a list tab
  leaves first-life / NOTES and disarms the notes
  edit; either of those leaves the list). The
  list tab resets on profile close, panel close,
  a fresh profile and a fresh login; the cache
  clears with the login.
- Rows are read-only this step. A pick's detail
  (`pickinforequest` / PickInfoReply, both
  already decoded in the trunk) and a classified
  row opening the standing classified detail
  (today tied to the classifieds search view)
  are the named next piece.
- Harness section 434, 13 checks: both caches
  (empty vs absent vs loading vs failed, no
  cross-talk), the cycle and its labels,
  visibility, block text (numbering, blank,
  flattening, empty, cached-wins, loading,
  failed), the PICKS: / CLASSIFIEDS: labels with
  counts and paging, the button's span and
  hit-test clear of its neighbours, the band
  REFRESH taking the edits' rects on a list tab,
  both asks' GenericMessage bytes, both replies'
  parse (empty included), the three tabs
  rendering distinct panels, and a fake-circuit
  connect where both requests send reliable in
  order, both replies dispatch, and pre-connect
  requests send nothing.

## Still owed

First run on a Quest. Pick detail + classified
row opening the standing detail are next.

## Landing

Step landed Dec 15, 2026: remote
6b36c1814297c67e07d601ce12d353cf8b613adc, tree
7c88426214d922a6b31abb23c6c8f86b13f6d849 verified
local = remote, sync gate OK, patch_ref 200, head
re-read separately. Verify one run of the fixed
verify.sh, exit 0, "M2 verify OK", harness section
434 (13 checks), 5141 total. No vendored-trunk
change, no SEAM entry owed. UNVERIFIED-ON-DEVICE.
