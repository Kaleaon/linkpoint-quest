# M6 step 864 — a name ask belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: the same display-name
asks go out, on the connect that stood when they were
queued — a stale ask simply never reaches the new login's
connect.

## Survey

Step 863's candidate: the remaining scope-launched
activity landings outside the connect callbacks, for any
judging neither identity nor generation. Most already
judge, verified in code:

- The seven log exports judge generation + session (step
  855); the notecard/script readers and the form/detail
  teleports judge generation or connect identity (853);
  the invite answers judge connect + session (854).
- The inventory / landmark / notice-attach / first-life /
  profile-picture folder fetches judge a per-surface
  generation a fresh login bumps (847/848); the silent
  root/outfit fetches judge the login generation (849);
  the login connect result judges generation + connect
  identity (850); the group-members caps fetch judges
  connect identity (852).
- Inside the connect, the caps/environment, ObjectMedia,
  head-probe and navigate launches judge the circuit
  epoch (851/852), and `resolveDisplayNames` itself
  judges the epoch before its merge and its legacy
  fallback (852). The login thread is single-flight
  (button disabled, panel guarded by `loggingIn`), and
  the tick pendings (take/delete/return, searches,
  place/event teleport, follow, walk-to-sit, typing) are
  all cleared by a fresh login.

The one unjudged family: every display-name ask was
launched as `{ regionConnect?.resolveDisplayNames(ids) }`
— the connect re-read *inside* the launch body. A launch
still queued when a fresh login replaced the connect
asked the **new** login's connect for the old login's
ids: marking them asked-for in its cache, merging the
answers into it, and on a region with no GetDisplayNames
sending the legacy `UUIDNameRequest` through its circuit
(and legacy-marking the ids there, where an unanswered
mark plates "Resident" for good — the step-852 hazard,
one login later). Fifteen sites: five outside the
callbacks (friends list, event-detail owner, area-search
owners, ledger counterpart, presence listener) and ten
inside the entry-judged callbacks of steps 856–863 —
whose judge runs when the callback fires, not when the
queued launch body runs, so it cannot cover this.

## Fix

- One helper, `launchResolveDisplayNames(ids)`: captures
  `regionConnect` before launching and resolves on the
  captured instance; no connect, no launch.
- All fifteen sites ride it. A stale ask now resolves
  (or fails) on the old connect, whose name cache a
  fresh login already discarded; the step-852
  circuit-epoch judge inside `resolveDisplayNames`
  still stands.
- The social/reply/prompt/record/world harness
  name-ask checks moved to the helper's name.

## Verify

Harness section 918 (`tools/ProbeHarnessNameAskLanding.kt`),
10 checks: helper present and documented, capture before
launch, body uses the captured connect, no re-read launch
left anywhere, all fifteen sites ride the helper (outside,
presence and callback sites named), the epoch judge
stands inside the connect, exactly one definition. Whole
`verify.sh` results and remote shas in the session note.
UNVERIFIED-ON-DEVICE.

## Next

First Quest run: queue name asks (open friends/radar in a
crowd, receive a payment from an unnamed payer), re-login
as a different account before they drain — no
GetDisplayNames POST or legacy UUIDNameRequest for the
old ids rides the new connect, and its name cache starts
empty of them.
Candidate: the scope-launched survey is complete; next
survey the remaining non-launch async landings (presence
listener / scene snapshot provider across a re-login,
media-decoder and sound-backend callbacks) for any
judging neither identity nor generation. Layer 2 still
base-blocked.

## Landing

Step landed Dec 26, 2026: remote
0dbb5f870fbc41073afe7622d1dcaff68f7ca83e, tree
b74f4a739f7411481e9747179cbbb256470599b3 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 918
all 10 PASS (9695 total), Android compile passed,
native 127 expected (NDK gone). First run failed two
section-918 checks (the helper KDoc quoted the old
re-read shape; the notice sites' multiline shape);
both fixed and the whole script re-run clean.
UNVERIFIED-ON-DEVICE.
