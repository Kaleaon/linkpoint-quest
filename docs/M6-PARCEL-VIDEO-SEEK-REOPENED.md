# M6 step 483 — parcel video seek reopened

UNVERIFIED-ON-DEVICE.

## Survey

Steps 479–480 closed the silenced
and reopened seek gaps for parcel
audio and step 482 named the video
twins still open. Survey confirmed
them real: `applyParcelMedia` asked
the parcel-video seek — and
advanced its clock — whenever a
video candidate stood in the feed,
whether or not a stream stood
behind it. The impl stands only
while connected with music on; music
off, disconnected, or no candidate
drops the impl and the reconcile
releases the decoder. So a position
commanded while silenced reached no
decoder, and the unchanged position
was never re-asked when the stream
returned: the clock read it as
already asked, the fresh decoder
started from the beginning, and the
video ran out of step with the
parcel until a new time was
commanded. A ParcelMediaUpdate
naming a new address at the same
commanded time met the same
silence — the nonzero arm never
read the address the clock carried
— and had it been asked, the live
seek would have sought the old
decoder on its way out and cleared
the pending seek, so the new
decoder's Start still began at zero.
A pending seek also survived the
stream falling, so a stale position
could ride a later Start after the
commanded time had moved on.

## What landed

- `session/ParcelMediaVideo.kt`:
  `parcelVideoSeekDue` gains the
  stream-standing gate and the
  new-address arm, mirroring audio's
  rule (steps 479–481): due only
  while the stream stands; a nonzero
  time due when distinct or on a
  stream the clock was not asked of;
  zero still due only on the same
  stream whose clock last stood
  nonzero. New pure
  `parcelVideoSeekClock`: the clock
  resets to its first-standing NaN
  whenever no stream stands.
  Section 536's calls moved to the
  new signature; its checks stand.
- `session/ViewerSession.kt`:
  `applyParcelMedia` computes the
  standing condition the snapshot
  already uses (connected, music on,
  candidate present), asks the pure
  rules, and carries the clock's
  address only while the stream
  stands (compare-only, never
  logged). A pending seek the fallen
  or replaced stream never carried
  is dropped with it — the returning
  stream is re-asked the standing
  time instead. A live seek is
  ordered only when the standing
  impl is the candidate itself; a
  replaced address's seek rides the
  pending seek into its Start. No
  vendored file touched, so no SEAM
  divergence.
- Harness section 537
  (`tools/ProbeHarnessParcelVideoSeekReopened.kt`),
  13 checks; the fixed verify.sh
  list gained the file (contents
  edited only, invocation
  unchanged).

## Still owed

First run on a Quest: that music
off and on, a disconnect and
return, or a new address at the
same commanded time lands the
parcel video back at the parcel's
position is a device-run fact. A
STOP after playing from zero with
no TIME ever commanded still
resumes where it stood — that wants
a state-transition carry, its own
step (the remainder steps 481–482
named for audio and video both).
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 18, 2026: remote
5bd8379b2f218a9ddbcb501608a34b5b550199f2,
tree 97ceb44311bf3f551c5a77a367a2447ecf59ea43 verified
local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
one run of the fixed verify.sh passed
the harness (6414 total, section 537's
13 checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
