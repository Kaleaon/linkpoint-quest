# M6 step 854 — an invite answer landing belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale completion simply drops instead of landing.

## Survey

Step 853's candidate: other `regionScope.launch` landings
in the activity judging neither identity nor generation
(the search / profile / group fetches). Surveyed:

- The search / profile / group fetches are not launches:
  they are UDP request/replies whose listeners judge the
  reply by `queryId` / pending id, so a stale reply finds
  no pending ask and drops. Left as they stand.
- The launches in the named line range are the seven log
  exports: the file write is the wearer's ask either way,
  but the SAVED / EXPORT FAILED status lands unguarded and
  can overwrite a newer login's (or a newer export's)
  status. Real, status-only — left as the next candidate.
- The two blocking invite POSTs judged nothing at all,
  and their landings write far more than a status:
  - Chat-session accept (`acceptSelectedChatSessionInvite`):
    a fresh login mid-POST replaces the connect and clears
    the accepting set, armed id, and invite log, yet the
    old landing still removed from the new log, opened a
    group session in the new login, and wrote ACCEPT SENT
    / NOT SENT over its statuses.
  - Offline group-invite answer (`answerGroupInvite`):
    the same shape, plus the landing marked the new
    login's restored invite log answered and persisted it
    under the NEW login's agent id
    (`saveGroupInviteLogExternal(viewerSession?.agentUuid)`
    reads the current session at landing).

## Fix

- `inviteAnswerLandingStands` (xr/VrChatSessionInvite.kt):
  the captured connect is still the activity's AND the
  session is still in flight; a stale landing drops whole,
  touching neither in-flight set (the fresh login already
  cleared it).
- Both POSTs judge it immediately after the blocking call,
  before clearing the in-flight set, the armed id, any log
  write, the group-session open, the persist, or any
  status. A same-instance re-enter keeps the connect and
  the set, so an answer the wearer still wants stands.

## Verify

Harness section 908 (`tools/ProbeHarnessInviteLanding.kt`),
10 checks: the predicate's four corners, both POSTs judge
identity + in-flight before their first landing write, the
group-session open / log mark / persist all sit after the
judge, fresh login clears both in-flight sets, and search
replies stand judged by queryId. Whole `verify.sh` results
and remote shas in the session note. UNVERIFIED-ON-DEVICE.

## Next

First Quest run: re-login while a chat-invite accept or an
offline group-invite answer is in flight — the new login
keeps its own logs and statuses. Candidate: the seven log
exports' unguarded status landings — survey-verify.
Layer 2 still base-blocked.

## Landing

Step landed Dec 26, 2026: remote
dc9dc44c00a021dfc92e096f3fda75f9d9dd7508, tree
bef8759055af8feedb1943a945398ec111c380dc verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 908
all 10 PASS (9595 total), Android compile stage
passed (reached native), native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
