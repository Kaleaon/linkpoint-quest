# M6 — profile classified detail (step 382)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 380's classifieds list was read-only: a
classified's name stood numbered in the profile's
ABOUT block and tapping it did nothing; the
standing classified detail (step 359) was tied to
the classifieds search view. Survey, verified in
code: the model (`AvatarClassifiedDetail`), the
ask (`RegionConnect.requestClassifiedInfo`,
ClassifiedInfoRequest Low 43), the reply dispatch
(`Incoming.ClassifiedInfoReply` Low 44 on the
`onClassifiedInfo` listener), the ask-in-flight
matching (`ClassifiedDetailFetch` /
`classifiedDetailAnswers` /
`classifiedDetailTimedOut`, the family's 15 s) and
the field renderer (`classifiedDetailLines`) all
already stood — so this step reuses them whole and
adds only the profile-side surface, mirroring step
381's pick detail. No trunk change rides this step
and no SEAM entry is owed. A resident's classified
could not be read in full from their profile at
all.

## What landed

- `VrProfileClassifiedDetail.kt` (pure): the block
  text — the standing detail lines whole (only
  fields the reply carries, as sent; blanks and
  non-finite coordinates read "-", the creator is
  the display-name cache's answer, "-" while
  unresolved; parcel/snapshot ids decoded but not
  rendered), LOADING... while the first ask is in
  flight, COULD NOT LOAD when it failed, a
  standing detail winning over both. The
  line-to-entry mapping is step 381's
  `profileListEntryAtLine` over the drawn wrap,
  filter and paging.
- Panel: tapping a numbered line on the
  classifieds tab opens that classified; the ABOUT
  block carries the detail labelled "CLASSIFIED:"
  under the same wrap, four-line paging and
  FILTER, and the edit band halves into BACK TO
  CLASSIFIEDS and REFRESH (the notes/pick band's
  shape, no rect moves; the 18-char label fits its
  half at value type). List lines hit only while a
  list tab shows and no detail stands over it.
- Activity: opening a classified asks the grid
  over the standing request path (block reads
  LOADING..., a send with nowhere to go reads NOT
  CONNECTED and failed, an unanswered ask ages out
  on its own record-timeout clock marking the
  detail failed); the shared `onClassifiedInfo`
  listener routes the reply to whichever ask it
  answers by classified id — the search view's
  detail keeps its own state, so the two never
  paint over each other; the band REFRESH re-asks
  the open classified beside the profile with a
  standing detail kept on show; BACK TO
  CLASSIFIEDS returns to the list; cycling off the
  classifieds tab, the first-life/NOTES flips,
  profile close, panel close, a fresh profile and
  a fresh login all clear the detail whole.
- Harness section 436, 15 checks: reply-to-ask
  matching, the timeout, block text (standing
  lines whole, unresolved creator dash, standing
  wins over loading/failed), line-to-entry over
  wrap, paging, continuation lines and filter, the
  CLASSIFIED: label, list-line and band hit-tests,
  the ask's ClassifiedInfoRequest bytes,
  ClassifiedInfoReply parse whole, list/detail/
  loading rendering distinct, and a fake-circuit
  connect where the request sends reliable, the
  reply dispatches, and a pre-connect request
  sends nothing.

## Still owed

First run on a Quest. Pick snapshot picture and
teleport-to-pick are the named next pieces if
wanted; classified teleport/snapshot from the
profile detail ride after them.

## Landing

Step landed Dec 15, 2026 (recovery landing: written
uncommitted by a prior run, this run re-verified and
landed it): remote
6141257bdd9df009b4240ea3dc1d1b925d9fccfc, tree
67cf5ad9152ecb8b846b48358892a47e9c526b85 verified
local = remote, sync gate OK, patch_ref 200, head
re-read separately. Verify: run 1 all 15 new checks
PASS, then SIGTERM during the Android compile phase
(no exit code); identical run 2 exit 0, "M2 verify
OK", harness section 436 (15 checks), 5171 total.
No vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
