# M6, step 122 — a manual refresh while our own profile is open (Dec 8, 2026)

Landed Dec 8, 2026 (remote 69d4ba26aedfe71cf7d43f2f5330a5c7a92bf754). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Steps 46/85 built the profile and its reopen refresh, step
89 put a REFRESH button on the inspector while it is open,
step 90 cleared the loading narration when the reply
lands, step 91 timed a request that never lands out, step
93 gave the no-record profile RETRY, and step 94 gave a
peer's profile with a record REFRESH — but our own profile
with a record on show had no button at all: the edit band
held EDIT ABOUT / EDIT URL, and the step-94 doc named a
refresh there a later chunk's layout decision, not a
squeeze. Our own profile can only change through our own
edits, which re-ask already (steps 86/87), and reopening
re-asks too (step 85) — but our own profile can change
from another viewer while we watch it in VR, and that
change waited for the view to close. This step is the
layout decision the step-94 doc owed: the band thirds on
our own profile tab and halves on the first-life tab, so
our own profile re-asks from its own button.

## What landed

- The rule (`VrProfilePanel.kt`): the pure-Kotlin
  `profileOwnRefreshVisible(entry, isOwn)` — true exactly
  when the profile has a record on show (`entry` non-null)
  and is the wearer's own (`isOwn`) — the peer rule's
  mirror (`profileRefreshVisible`, M6 step 94), disjoint
  from it on `isOwn`, so one profile shows one REFRESH,
  never two, and a record always shows one of them,
  whichever side the profile is on. A profile with no
  record never shows it — that state is RETRY's (M6 step
  93), and the halves draw while one is loading. Loading
  never hides it: the request in flight is the refresh
  already going out, and the button dims while it runs.
- The layout (`VrProfilePanel.kt`): the layout decision
  itself — the edit band thirds on our own profile tab
  once a record stands (EDIT ABOUT the left third, EDIT
  URL the middle, REFRESH the right — `editAboutThirdButton`
  / `editUrlThirdButton` / `ownRefreshThirdButton`, 292 /
  292 / 293 px at the default panel size (x 48..340 /
  364..656 / 681..974), the composer's 24 px gap between
  them — 24 on the left, 25 on the right by the fractions'
  1 px rounding, the same as the halves') and halves on the first-life tab
  (EDIT 1ST LIFE the left half, REFRESH the right, riding
  the halves' own rects — no new rects there). The record
  is what earns the third: a loading own profile still
  draws the halves, so the layout never shifts under a tap
  already in flight. All three labels fit their thirds at
  value type ("EDIT ABOUT" 10 chars, "EDIT URL" 8,
  "REFRESH" 7, against 292 px a third), and the first-life
  halves at value type too ("EDIT 1ST LIFE" 13 chars
  against 452 px a half) — no scale step-down, unlike the
  composer row's quarters (M6 step 80). The thirds are the
  profile tab's shape only: the first-life tab's halves
  carry our own REFRESH there, and the hit test reads the
  open tab beside the rule, so the thirds never run on the
  first-life tab.
- The hit (`VrProfilePanel.kt`): `ProfilePanelLayout.hitAt`
  takes the `profileOwnRefreshVisible` rule as
  `ownRefreshVisible` and the open tab as `showFirstLife`
  (both appended after the existing parameters, so the
  older positional calls keep their meaning) and checks
  the thirds before the halves they overlap, on the
  profile tab only — a tap in the band refreshes instead
  of reaching an edit button that is not drawn; the halves
  are guarded while the thirds show, so a tap in a gap
  between two thirds hits nothing instead of falling
  through to the half underneath it; while it hides, the
  halves hit as before. The first-life halves
  are checked before the thirds: the left half edits the
  first-life text, the right half refreshes, and the 24 px
  gap between them hits nothing. RETRY and the peer's
  REFRESH keep their order ahead of both — the band's
  occupants never share it.
- The wiring (`QuestVrActivity.kt`): no new dispatch — the
  step-94 REFRESH dispatch rides the same `refreshProfile`
  for our own REFRESH too, with the inspector's in-flight
  guard (a tap while a request is out is inert) and the
  same "REFRESHING..." narration, clock reset, and failure
  clearing through `markLoading`. The activity computes
  `ownRefreshVisible` from the same live `isOwn` the
  pixels provider reads each frame, and passes the open
  tab with it, so the hit test and the renderer can never
  disagree about whose profile is open or which tab
  shows. The edit arms are untouched by a refresh: a
  standing draft survives it, and the REFRESH dispatch
  never runs while the keyboard is open — a tap cannot
  fire an edit by surprise. A refresh in flight while an
  edit sends is the profile's wholesale-replace
  discipline: whichever reply lands last carries the
  grid's latest record, and the edit's "ABOUT SAVED" /
  "URL SAVED" status is not a loading narration, so step
  90 leaves it standing.

No new wire, no trunk change — the request and the reply
are the ones step 46 already sent, so no SEAM entry is
owed. The layout changes only in the loaded-own states:
the edit band thirds on the profile tab and halves on the
first-life tab once a record stands; the halves stay the
loading shape, and the peer's full-width REFRESH is
untouched.

## What is NOT here

- A manual refresh while our own profile is open with no
  record: that state is RETRY's (M6 step 93), unchanged.
- The group mask on the inspector: still unrendered — the
  panel has no free band left for it, unchanged from step
  82.
- The base mask on the inspector: landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md).
- First run on a Quest.

## Verification

ProbeHarness section 176 (11 checks, harness 2470 total):
the rule (our own REFRESH shows exactly with a record and
our own profile, never for a peer or with no record; the
peer and own rules disjoint on whose profile it is, and
covering every record), the hit (the thirds on the profile
tab, the gaps hitting nothing, the thirds never running on
the first-life tab, the halves still hitting while our own
REFRESH hides), the thirds' rects (48..340 / 364..656 /
681..974 at the default panel size, the composer's gap 24
on the left and 25 on the right by the fractions' rounding),
and the renders (the thirds drawing with REFRESH in the
right third, our own REFRESH dimming while a request is in
flight with the edits staying teal, the edit thirds lighting
while armed, the first-life halves drawing, the halves
still drawing while our own profile loads, a failed own
refresh keeping the record and the thirds). No new wire is
owed: the refresh rides the step-94 `refreshProfile` and
its AvatarPropertiesRequest, whose shape section 148
already pins. Verify: run 1 failed with 4 failures — one
real model bug (the thirds' gaps fell through to the halves
they overlap, so a tap between two thirds edited instead of
hitting nothing; fixed by guarding the halves while the
thirds show), two of my own check errors (the first-life
check forgot the `editFirstLifeVisible` flag the activity
passes with the other two, and the geometry check asserted
design px where the fractions render 1 px short), and one
older probe (the section-147 RETRY render check's gap
pixel is the middle third now; moved to the new thirds
gap, like section 148's) — no source change in the fixes
except the halves guard; run 2 exit 0, "M2 verify OK",
harness 2470, 0 failures, Android compile clean
(pre-existing warnings only, none in the changed files),
native host tests green. The full verify stream is saved
as docs/verify-2026-12-08-m6-own-profile-refresh.log
(gitignored, local evidence — stdout + stderr).
