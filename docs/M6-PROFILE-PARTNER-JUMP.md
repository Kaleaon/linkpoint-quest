# M6, step 140 — open the partner's profile from VR (Dec 8, 2026)

Landed Dec 8, 2026 (remote d9de1b3a87eb187bcfa647af616eb8da7984a9d4). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The profile view showed a resident's partner by name, and
the wearer could do everything to that peer from the same
view — lure them, mute them, pay them, offer friendship —
but never just read the partner's profile: the only way
there was BACK out to the thread and a fresh PROFILE tap
on the partner's own thread, which the wearer may never
have opened. This step closes that gap: a tap on the
PARTNER row opens the partner's profile in place.

## What landed

- The rule (`VrProfilePanel.kt`): the pure-Kotlin
  `profilePartnerJumpable` — exactly while a record stands
  and the grid named a partner (the partner id not the zero
  UUID). The name resolving is not part of the rule: the id
  is what the jump opens, and an unresolved name reads
  "Resident" until the display-name cache answers — the row
  still jumps. Tab-blind: the PARTNER row draws on the
  profile tab and the first-life tab alike, so the jump
  fires from either.
- The hit (`ProfilePanelHit.Partner`): the PARTNER row,
  minus the picture box — the box keeps its own hit where
  the row runs under it, so a tap on the picture is never a
  jump (and on our own profile it is the picker's hit, not
  the row's). The check rides after the box's in `hitAt`,
  so the box wins its own area.
- The signal: the partner's name draws teal (`BUTTON_FILL`)
  while a partner stands — the row reads as the link it is;
  the label stays the value colour. No partner reads
  "PARTNER: -" in the value colour, like the other empty
  fields. A long name caps at the row's 64 chars (9 label +
  55 name), so no text ever runs under the picture.
- The send (`QuestVrActivity.kt`): the dispatch's Partner
  branch — the same `openProfile` the thread's PROFILE
  button and the member detail's PROFILE button ride, so
  the view flips to the profile tab and re-asks the grid
  for the new peer. The hit test already gated on a
  standing partner id, so the dispatch guards on it again
  and a tap with no partner is silence, never a request
  for the zero UUID. No new wire, no trunk change, so no
  SEAM entry is owed.
- BACK: returns to the view that opened the first profile —
  the thread or the member detail — not to the first
  profile, the member jump's rule (M6, step 67): one
  profile open at a time. The first profile stays cached
  and reopens from there.

## What is NOT here

- A profile back-stack: BACK returns to the underlying
  view, not to the previous profile. A stack would keep
  the first profile one tap away, but every other profile
  open in the shell is a single open profile, and the jump
  follows that rule.
- A jump from the partner's name in any other view: the
  partner reads only on the profile view — the friends
  list, the radar rows and the IM thread carry no partner
  field.
- The wearer's own nameplate showing the active group:
  weak — our own plate is not drawn.
- M3 Layer 2 / face-driven social cues: still blocked on
  the base gaze→LookAt surface (the base seed diverged
  from linkpoint-base remote main; the sync belongs to the
  base workstream).

## Verification

Host-verified by ProbeHarness section 194 (8 checks,
harness 2658 total): the rule (a partner id jumps, a zero
id does not, a null entry does not); the hit (the row
jumps while a partner stands, silence without one,
nothing below the row, nothing on a non-finite probe);
the box (never a jump from the picture box; the picker's
hit there on our own profile); the tab (the jump fires on
the first-life tab too); and the render (the partner name
teal at its first glyph, no teal in the row without a
partner, the two panels differing only in the partner row,
a long name never reaching the picture box). The Android
compile + NDK compile + host probes + M2 verify ride
`verify.sh`, as usual — "M2 verify OK". First run on a
Quest still owed.

## Files

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrProfilePanel.kt`
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`
- `tools/ProbeHarness.kt`
- `docs/M6-PROFILE-PARTNER-JUMP.md`
- `docs/SCOPE.md` (the step-140 line)
- `hidden_files/verify.sh` (the header note)
