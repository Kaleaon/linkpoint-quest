# M6 step 900 — search / invite confirms mirror their status lines

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 899's candidate: the same transient-status-arm family
in the remaining keep-on-refusal surfaces — the friend-add /
people / group search and group-invite arms pinned in steps
888–892, and any confirm named by a line another surface's
landing can write, for state judging neither identity nor
generation.

What already stood, now pinned:

- **The arms are radios and switches disarm.** Friend-list
  ADD / SEARCH (step 890), membership SEARCH (888), members
  INVITE (892) and the teleport PLACES / EVENTS /
  CLASSIFIEDS arms (883) latch one at a time; FILTER, tab
  flips, BACK, panel close, fresh login and the landings
  that write their naming lines drop them whole, sparing a
  standing keyboard draft whose DONE re-names it. A search
  in flight makes its button inert, and its reply / timeout
  landings disarm before writing.
- **Verdict refusals already cleared.** Friend-add ALREADY
  FRIENDS clears the flow whole; group-invite ALREADY A
  MEMBER clears arm and picker at the open and at the send.
- **The invite send is picker-named.** Once the name
  resolves, the role picker carries the invitee
  (`rolesForName = pending.inviteeName`) over its role rows,
  so a refused send (NOT CONNECTED / CANNOT INVITE
  YOURSELF) keeping the picker open retries under the
  picker's own naming, not the status line's. It stands.
- **Event / place DONE has no refusal** — a blank draft is
  a named browse (BROWSE ALL EVENTS / PLACES).
- **Parcel-access NOT CONNECTED already dropped** its arm
  and draft (step 895).

The real set: every other refused confirm in the family
kept arm and draft while the refusal replaced its naming
line (SEARCH / INVITE / ADD <name> after DONE) — friend-add
validation and NOT CONNECTED, its offer send refusal
(CANNOT ADD YOURSELF / NOT CONNECTED, including the
reply-tick path, where the pending search kept ADD lit over
an empty draft), people- and group-search validation and
NOT CONNECTED, group-invite search validation and NOT
CONNECTED, event / place NOT CONNECTED, classified
validation and NOT CONNECTED, parcel-access validation,
and the keyboard-DONE validation refusals for friend-add,
people / group search, group invite, classifieds and
parcel access. Once the connection or the display-name
cache moved, the next tap fired unnamed — searched, and
for friend-add offered, for parcel access added — the
refused-confirm shape steps 895–899 dropped on the parcel,
inspect, contents, pay, inventory, radar, profile and
landmark surfaces. Steps 888–892 kept these lit on the
theory that the refusal line names the retry; it names
neither target nor draft, so that discipline is retired
here, as 895–899 retired it surface by surface.

Deliberately left: the picker-named invite send above;
the role rename / description / title drafts, seeded from
the open role and judged against it in its own detail
(step 892); the membership create / powers drafts visible
in their own sub-views; and the inventory picker picks
(step 896's contents rule).

## Fix

- `refuseFriendAdd(text)` — clears the add flow whole
  (arm, draft, pending search and reply) before writing.
  The offer send refusal, the two search refusals and the
  DONE refusal route through it.
- `refusePeopleSearch(text)` / `refuseGroupSearch(text)` /
  `refuseGroupInvite(text)` / `refuseTeleportSearch(text)`
  — drop their surface's arms whole (entry already
  radio-disarmed the rest, so only the refused arm falls)
  before writing. Their send and DONE refusals route
  through them.
- `refuseParcelAccessAdd(text)` — clears the add flow
  whole before writing; validation and DONE route through
  it, and step 895's NOT CONNECTED now does too.
- The DONE handlers shrink inside the click handler,
  which sits at the JVM method limit (step 894).

## Verify

Harness section 954 (10 checks, 10053 total): the doc is
referenced; the helpers disarm before writing; the
friend-add, people / group search, group-invite,
teleport-search and parcel-access refusals route through
them; the DONE refusals route through them while the
naming lines stand; and the stood / left-by-design pins
above hold. Two stale pins updated (sections 953 and the covenant/
parcel section: the group-invite and parcel-add writes
are now the helper calls).
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (type a friend-add name, DONE, go
offline, tap ADD — NOT CONNECTED, ADD unlit, reconnect,
tap ADD — keyboard fresh, nothing offers; type a group
search, DONE, go offline, tap SEARCH — NOT CONNECTED,
SEARCH unlit; type an invite name, DONE, go offline, tap
INVITE — NOT CONNECTED, INVITE unlit, reconnect, tap
INVITE — keyboard fresh, nothing searches; resolve an
invite to the picker, go offline, tap a role — NOT
CONNECTED, picker still names the invitee, reconnect,
tap the role — invite sends named).
Candidate: same transient family in any remaining
keep-on-refusal surface (the role-edit and membership
create / powers drafts in their own detail / sub-views,
and any confirm named by a line another surface's landing
can write), for state judging neither identity nor
generation. Note onPanelClick is at the JVM method
limit — new inline click logic needs helper
extraction (prefer shrinking it). Layer 2 still
base-blocked.

## Landing

Landed Dec 27, 2026 as remote 20bd30517f9d47f40b6f77aaac4030a213a6a095 (tree b50490e0ae5db6a36c38e92bae74bea5e28c2c6b, verified local=remote). Whole verify.sh: run 1 section 954 all 10 PASS with one stale covenant/parcel pin failing (pin updated); run 2 section 954 all 10 PASS, no FAIL, harness + Android compile passed, native 127 expected (NDK gone). UNVERIFIED-ON-DEVICE.
