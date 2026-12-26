# M6 step 871 — the inspector, its arms and the panel drafts die with the region

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire (the always-run re-tell
rides the standing SetAlwaysRun send).

## Survey

Step 870's candidate: the remaining activity transient
state across a region change, kick and teleport arrival
— the inspector target and its buy/pay arms, the media
keyboard mirror, the always-run grid flag, and the
teleport-to-resident pending.

What already stood, now pinned:

- **Most inspector sends refuse a gone object.** Buy,
  take, take-copy, delete, return, duplicate, delink,
  rename, description edit and the contents sends all
  resolve the local id fresh from the live snapshot at
  send time and refuse "OBJECT GONE" when the snapshot
  no longer carries the object. An armed confirm left
  standing across a move could not fire on the old
  object through those paths.
- **The inspect cache and the derender set stand by
  design**: both are full-id keyed, a reopen re-asks,
  and a derendered id matches nothing in a new region.
- **A buy / pay already sent stands**: its
  MoneyBalanceReply is the account's, not the region's,
  and the pending record is what matches it.
- **The media keyboard already refused cross-page
  typing**: a keystroke forwards only to the focused
  live page, and a dead page closes the keyboard whole
  on the first key.

The real set, cleared on none of the four legs
(crossed / failed, kick, teleport arrival,
teleport-retry return):

- **The inspector itself stood open** on the old
  region's object — view, status, description filter,
  rename / description drafts, and the pay, media
  controls and contents sub-views. The pay view is the
  sharp one: `payFromInspectObject` sends by full id
  with no snapshot guard, so SEND in the new region
  paid the old region's object id over the new circuit
  and recorded a pending payment for it. Every armed
  confirm (buy / take / take-copy / delete / return /
  duplicate / delink) also outlived the listing and
  ownership it was armed on — the refresh rule (step
  95) disarms for far less.
- **`inspectSelectedLocalId` is a local id.** Closing
  the inspector, or opening another object, deselects
  it — after a move that deselect named the same
  number in the new region's numbering, a different
  object.
- **The media keyboard mirror stood** over a page that
  died with the old region, password mirror included,
  until a keystroke happened to find the page gone. A
  keyboard standing on an inspector field (rename,
  description, description filter, pay amount) likewise
  outlived the view it typed into.
- **The teleport-to-resident pending stood** across a
  crossing on foot or a kick. Other teleport sends
  clear it and TeleportLocal / TeleportFailed consume
  it, so an unrelated local arrival or failure in the
  new region could consume it and name the wrong
  resident on the thread.
- **Always-run was told to the old region only.** The
  button claims "the state the grid was last told";
  after a move the standing region had never been
  told, so ON could read ON while the avatar walked —
  and the next tap would send OFF, two taps from
  running again.

## Fix

All in `QuestVrActivity.clearRegionTransientState`,
beside step 870's set, so all four legs share it:

- The inspector family closes whole — view, target,
  status, timeout clock, description filter, all
  seven arms disarmed, rename / description drafts
  cleared, pay / media / contents sub-views closed —
  the `closeInspectPanel` set, with one deliberate
  difference: the selected local id is **forgotten,
  never deselected**, because the deselect would name
  a stranger in the new numbering. The panel hides
  when the inspector or the media keyboard summoned
  it.
- The media keyboard mirror clears, and a keyboard
  standing on MEDIA_PAGE / OBJECT_NAME /
  OBJECT_DESCRIPTION / OBJECT_DESCRIPTION_FILTER /
  PAY_OBJECT_AMOUNT closes with it. Other fields
  (chat, IM, group drafts) are the login's, not the
  region's, and stand.
- The teleport-to-resident pending clears. The
  resident teleport is same-region by construction
  (the target rides the current region handle), so no
  arrival line is lost; a cross-region arrival still
  names the region.
- A standing always-run ON is **re-told** to the new
  region on the fresh circuit — the callbacks fire
  after the re-enter connects, so the send has
  somewhere to go on a crossing, teleport arrival and
  retry return. When the re-tell cannot go out (kick,
  failed re-enter), the choice is forgotten rather
  than claimed: the button reads OFF, the state this
  region can be assumed to hold. OFF is never sent:
  it is the new region's default, and no standing ON
  was sent this login. Whether a grid carries the
  flag across a crossing itself is unverified; the
  re-tell is harmless if it does (same value), and
  the wearer's choice this login is preserved either
  way. It is still never persisted or re-sent across
  a fresh login (step 352's rule stands).

Threading follows step 870's precedent: the clears run
on the region scope beside the follow clears.

## Harness

Section 925, 10 checks: doc referenced, the inspector
close whole with the selected local id forgotten and
no deselect in the helper, all seven arms plus the
rename / description drafts, the sub-views and filter,
the media mirror and keyboard fields, the resident
pending, the always-run re-tell-or-forget with the
model's standing behaviour, the OBJECT GONE guards
and cache / pending-money stands pinned, and all four
legs still routing through the one helper with step
870's seat distinction. Section 924's helper-body pin
now stops at the media ids, where step 871's set
begins.

## First Quest run

Open an inspector, arm BUY, open PAY with an amount
typed, then cross a border / teleport / get kicked:
the panel is down (or back on the view underneath),
no inspector or pay view stands in the new region,
and tapping the object there starts a fresh inspector
with nothing armed. Type into a media page field
(password if handy) and cross: the keyboard and its
mirror are gone on arrival, nothing typed reaches a
page here. Turn ALWAYS RUN on, cross, and walk: still
running without touching the toggle; get kicked with
it on and log back in: OFF, as a fresh login always
was. Teleport to a resident, then walk across a
border before landing (or get kicked): a later local
teleport's arrival names no resident.

## Landing

Remote `04158f7f58aa66740d12d738bdde56cc5a0bd3c2`
(tree `de509f34ab18c6a15c63c21594b642f06130eb53`,
verified local = remote; parent is step 870's docs
follow-up `0636e2d2f8ad870cd6084ea331ab9079a9028512`).
Harness section 925, 10 checks, 9765 total; whole
verify.sh re-run by the recovery run: section 925 all
10 PASS, no FAIL, harness + Android compile passed
(set -e reached native), native 127 expected (NDK
gone). First recovery verify OOM-killed in harness
compile under concurrent loops; second passed.
