# M6 — profile pick detail (step 381)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 380's picks list was read-only: a pick's name
stood numbered in the profile's ABOUT block and
tapping it did nothing. Survey, verified in code:
the vendored trunk already decoded PickInfoReply
(Low 184) and carried the `AvatarPickDetail` model,
but nothing dispatched the reply and nothing asked.
The request builder is base-only: linkpoint-base's
`pickInfoRequest` is a GenericMessage
"pickinforequest" carrying the creator id then the
pick id as NUL-terminated parameters — the same
shape the step-380 list asks already send over the
vendored `genericMessage` builder (its str1
parameters carry the trailing NUL the base appends
by hand). So no trunk change rides this step and no
SEAM entry is owed — the shell sends the base's
shape directly, as it does for the lists. A pick
could not be read in full from VR at all.

## What landed

- `VrPickDetail.kt` (pure): the ask in flight
  (`PickDetailFetch`, matched to its reply by pick
  id — a late reply for a closed or replaced detail
  drops), the family's 15 s timeout, the block text
  (name, creator from the reply's own user/original
  names, region, global position rounded as sent,
  top-pick/enabled as the flags read, description
  whole; blanks and non-finite coordinates read "-",
  never an invented name or place; parcel/snapshot
  ids decoded but not rendered), and the
  line-to-entry mapping (numbered names wrapped per
  entry — the wrap splits on the block's own line
  breaks, so it is the block's wrapping line for
  line — narrowed by the standing filter and paged
  four at a time exactly as drawn; a wrapped
  continuation line opens its own pick, a line past
  the drawn lines opens nothing).
- Panel: tapping a numbered line on the picks tab
  opens that pick; the ABOUT block carries the
  detail labelled "PICK:" under the same wrap,
  four-line paging and FILTER, and the edit band
  halves into BACK TO PICKS and REFRESH (the notes
  band's shape, no rect moves). List lines hit only
  while a list tab shows and no detail stands over
  it; the classifieds rows stay read-only this step.
- RegionConnect: `requestPickInfo` sends the base's
  GenericMessage shape, reliable, false and nothing
  sent when not connected; PickInfoReply dispatches
  to a new listener.
- Activity: opening a pick asks the grid (block
  reads LOADING..., a send with nowhere to go reads
  NOT CONNECTED and failed, an unanswered ask ages
  out on its own record-timeout clock marking the
  detail failed); the band REFRESH re-asks the open
  pick beside the profile with a standing detail
  kept on show; BACK TO PICKS returns to the list;
  cycling off the picks tab, the first-life/NOTES
  flips, profile close, panel close, a fresh profile
  and a fresh login all clear the detail whole.
- Harness section 435, 15 checks: reply-to-ask
  matching, the timeout, block text (fields as sent,
  blanks/non-finite dash, standing wins over
  loading/failed), line-to-entry over wrap, paging,
  continuation lines and filter, the PICK: label,
  list-line and band hit-tests, the ask's
  GenericMessage bytes, PickInfoReply parse whole,
  list/detail/loading rendering distinct, and a
  fake-circuit connect where the request sends
  reliable, the reply dispatches, and a pre-connect
  request sends nothing.

## Still owed

First run on a Quest. A classified row opening the
standing classified detail (today tied to the
classifieds search view) is the named next piece;
pick snapshot picture and teleport-to-pick ride
after it if wanted.

## Landing

Step landed Dec 15, 2026: remote
5d2c7184f86eaf63683ea69d4f5bcbdf14a786e6, tree
f3cb0b3a9ee62d5647c1a5d041b6bb5a7bd8101c verified
local = remote, sync gate OK, patch_ref 200, head
re-read separately. Verify: run 1 all 15 new checks
PASS then Android compile hit the JVM method-size
limit in onPanelClick (arms extracted to helpers);
run 2 all 15 PASS, one unrelated texture-fetcher
timing flake; run 3 exit 0, "M2 verify OK", harness
section 435 (15 checks), 5156 total. No
vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
