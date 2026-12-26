# M6 step 853 — a fetch landing belongs to its ask

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale completion simply drops instead of landing.

## Survey

Step 852's candidate: other activity landings of blocking
fetches judging neither connect identity nor generation —
notecard/script text and the region-handle lookup. All
verified real:

- Notecard / script text (`openNotecard` / `openScript`)
  judged item id only. Closing or replacing the reader was
  covered (the item clears / changes), but reopening the
  SAME card while its ViewerAsset GET was still blocked put
  two fetches for one id in flight, and the older could
  land last: its failure wrote COULD NOT LOAD (and the
  error status) over the newer fetch's loaded text, or its
  success cleared the loading flag under the newer ask.
  A fresh login clears the item, so the cross-login shape
  was already covered by the id guard; identity is judged
  anyway so the rule does not rest on the clear list.
- Region-handle lookup, form teleport (`sendTeleport`)
  judged nothing at all. The lookup waits up to 15 s for
  MapBlockReply; a second send in that window, or a fresh
  login replacing the connect, still received the first
  lookup's landing — and the send went through whatever
  `regionConnect` stood at landing, so the new login could
  be teleported to the old login's destination, its
  resident-teleport pending cleared, its status overwritten.
- Pick / classified / profile-classified teleports judged
  detail identity (open id, and token on the profile one)
  on the Found branch only, and likewise sent through the
  current connect: a re-login mid-lookup teleported the new
  login, and the failure branches wrote the old lookup's
  NOT CONNECTED / TIMED OUT / NO REGION over the new
  login's status.

Surveyed and left: a same-instance re-enter (crossing /
teleport) keeps the connect and the generations, so a
reader fetch — asset-global text — and a lookup the wearer
still wants stand across it; the detail teleports' token /
open-id judgement and TELEPORT CANCELLED narration stand
as they were.

## Fix

- `activityFetchLandingStands` (xr/VrTeleport.kt): captured
  generation still current AND the connect still the
  activity's; a stale landing drops whole.
- Readers: `notecardFetchGeneration` /
  `scriptFetchGeneration` bump on every open (same item
  included) and are judged, with connect identity and the
  standing item-id guard, at both the failure and success
  landings.
- Form teleport: `teleportLookupGeneration` bumps on every
  send; the connect is captured before launch, the lookup
  and the send ride it, and the landing is judged before
  any branch writes.
- Detail teleports: the connect is captured before launch,
  identity is judged right after the lookup (the `finally`
  still clears the in-flight flag), and the send rides the
  captured connect.

## Verify

Harness section 907 (`tools/ProbeHarnessFetchLanding.kt`),
10 checks: the predicate's four corners, both readers bump
before fetching and judge both landings, the form teleport
judges before it sends and never re-reads the current
connect, and each detail teleport judges identity before
its first status write and sends through the captured
connect. Whole `verify.sh` results and remote shas in the
session note. UNVERIFIED-ON-DEVICE.

## Next

First Quest run: reopen a slow notecard, double-send a
teleport, and re-login mid-lookup — the newest ask owns
the landing. Candidate: other `regionScope.launch`
landings in the activity judging neither identity nor
generation (the search / profile / group fetches around
lines 26370-26663 and 35505+) — survey-verify.

## Landing

Step landed Dec 26, 2026: remote
449cd1c5c417222838ea69f4611f1cdf4fc05200, tree
333975af541c33e7adca551be8d6fcb4a01c926a verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 907
all 10 PASS (9585 total), Android compile stage
passed (reached native), native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
