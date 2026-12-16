# M6 step 408 — media group perms (group-id decode + membership)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 406/407 landed media navigation and
controls/first-click with group membership
standing false: the wearer's groups existed
in the activity (`VrMembership` from
`AgentGroupDataUpdate`) but no object group
id was decoded into `SimObject`, so there
was nothing to test membership against —
group-only media could only ever refuse.

Survey of the decode paths: ObjectUpdate
carries no group id at all (the plain form
carries neither owner nor group; the
compressed form carries the owner only).
The group id's wire home is
ObjectPropertiesFamily (Medium 10) and
ObjectProperties (Medium 9) — both already
decoded whole in the vendored `Messages.kt`
(`groupId` beside `ownerId`), already
requested by inspect/area-search, and their
replies already delivered to activity
listeners. What was missing was carry:
`SimObject` had no group field, the store
never landed ownership from those replies
(`applyObjectOwner` stood callerless), the
session held no group list, and nothing
asked for properties on media's behalf.
Neither trunk (android/base) carries a
`SimObject.groupId` yet, so this step is
quest-first, recorded in docs/SEAM.md.

## What landed

- `SimObject.groupId` (vendored Objects.kt,
  divergence in docs/SEAM.md with the new
  blob SHA): null = not told yet or told no
  group, never guessed.
- `SceneStore.applyObjectOwnership`
  (vendored SceneStore.kt, same divergence
  class): lands owner+group whole on the
  standing object, caches the answer for a
  not-yet-known object (pending, like
  pending media), and a Full replacement —
  which carries neither — preserves told
  ownership for the same object instead of
  erasing it.
- `quest/session/MediaGroupPerms.kt`: the
  pure decisions. `mediaGroupMember` is the
  plain join (unknown group id is not
  membership). `mediaObjectNeedsGroupId`
  says when asking could change a verdict:
  some face grants the group bit (interact
  or control) without granting anyone, the
  wearer is not the owner, the group id is
  unknown. `MediaGroupIdTracker` folds the
  snapshot ask: one request per object,
  30 s no-reply retry, resolved replies
  (including "no group") never re-asked
  this circuit, 8 new asks per snapshot.
- `ViewerSession.agentGroupIds` +
  `applyAgentGroups` (replaces whole, the
  update's semantics; stands across
  clearWorld, dropped on disconnect) and
  the `mediaGroupIdRequest` snapshot hook.
  `navigateMedia` / `controlMedia` /
  `clickMedia` now decide on real
  membership read off the standing object;
  the steps 406/407 `isGroupMember`
  parameter is retired — no caller can
  assert membership the data does not hold.
- `RegionConnect`: AgentGroupDataUpdate
  ids land in the session beside the
  activity listener; ObjectPropertiesFamily
  and ObjectProperties replies land
  ownership in the store and resolve any
  media ask beside their listeners; the
  snapshot hook sends
  RequestObjectPropertiesFamily for due
  media objects (tracker + counter, wired
  with the caps, cleared with the circuit).

Honesty rules: an unknown group id or an
empty group list can only refuse group-only
media, never allow it. The properties ask
fires only where the group bit could decide
— anyone/owner entries never spend a
request. Group powers/roles play no part:
the vendored perms check is membership
only, and nothing here invents more. No
decoder source yet; nothing PLAYING.

Harness section 462
(`tools/ProbeHarnessMediaGroupPerms.kt`),
12 checks. No check claims a real
properties request ran.

## Next

Media decoder frame source (WebView /
MediaPlayer; parcel video shares it) — now
with navigation, controls, first-click,
volume and real group perms waiting for it —
or the next M6 parity piece. First Quest
run still owed. Asset Blacklist only if
Joe wants.

## Landing

Step landed Dec 16, 2026: remote
ebe34a30985347cd4d664924cc5872bdbbbd9d85, tree
a7a35f6fda897972739539eeadc3176253c20a74 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 section 462 all PASS + one
unrelated kick-timing flake, run 2 exit 0,
"M2 verify OK", 5499 total.
UNVERIFIED-ON-DEVICE.
