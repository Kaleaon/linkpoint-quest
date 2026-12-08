# M6, step 99 — publish-flags toggles on our own profile from VR (Dec 7, 2026)

Landed Dec 7, 2026 (remote a5c3804735b337b025750da10d0e984d9babc9c7). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The Flags word rode the profile record since step 86
(docs/M6-OWN-PROFILE-EDIT.md), and every own-profile
edit carried it back unchanged — but a wearer who had
opted out of publishing, or into mature publishing, had
no way to flip either bit from inside VR: the about, URL
and first-life edits all preserved the flags, and the
only way to change them was another viewer. This step
closes the gap: PUBLISH and MATURE sit flanking BACK on
the profile view's BACK row, one tap flipping one flag
bit through the same AvatarPropertiesUpdate (Low 174)
the other own-profile edits ride — the step-64
group-notice toggle's shape, one tap flips and sends,
the record following the send.

## What landed

- The pure-Kotlin flag helpers
  (`app/linkpoint/quest/xr/VrOwnProfileEdit.kt`): the
  bits are the step-86 ones, from Lumiya's
  `UserAboutTextEditFragment` — bit 0 allow-publish, bit
  1 mature-publish — read off the reply's Flags word by
  `allowPublishOf` / `maturePublishOf`.
  `flagsWithAllowPublish` / `flagsWithMaturePublish`
  compose one bit at a time, the other bit standing;
  `publishToggleLabel` / `matureToggleLabel` read the
  flag's state in words ("PUBLISH: ON/OFF", 11/12 chars;
  "MATURE: ON/OFF", 10/11 chars, at value type);
  `profilePublishTogglesVisible(entry, isOwn)` shows the
  toggles exactly while the open profile is our own with
  a record on show.
- `RegionConnect.updateOwnProfilePublishFlags`
  (`app/linkpoint/quest/session/RegionConnect.kt`): the
  about edit's shape, on the two booleans instead of a
  text field — a reliable AvatarPropertiesUpdate (Low
  174) carrying the cached entry's whole record back —
  its image id, first-life image id, about text,
  first-life about text and profile URL unchanged — with
  only the two publish booleans new. False, sending
  nothing, when not CONNECTED or with no circuit.
- The PUBLISH / MATURE buttons
  (`app/linkpoint/quest/xr/VrProfilePanel.kt`): PUBLISH
  left (x 48..368), MATURE right (x 656..976 nominal —
  655 as rendered, the BACK x truncating the same way),
  the same y and height as BACK, on the BACK row —
  clear of the composer row above and the edit band
  below, on both tabs, because the flags are the
  profile's, not the tab's. `ProfilePanelHit.TogglePublish`
  / `ToggleMaturePublish` hit those rects, checked
  before BACK like RETRY and REFRESH (the toggles flank
  it, they never cover it). Teal idle, dimmed
  (`BUTTON_FILL_BUSY` 24,90,84) while a request is in
  flight. `hitAt` gained a seventh parameter,
  `publishTogglesVisible` (default false), so no
  existing call breaks; the renderer draws the toggles
  before BACK, using the in-scope local `entry`
  (smart-cast via `entry != null`, no `!!`).
- The activity wiring (`QuestVrActivity.kt`): the
  profile dispatch computes the visibility flags and
  passes all five to `hitAt`; the new branches call
  `toggleOwnProfilePublishFlag(mature: Boolean)` — the
  guards are the edit arms' shape, read for a toggle:
  the open profile must be our own with a record
  present ("NO PROFILE LOADED"), the flip is inert
  while a request is in flight (the RETRY/REFRESH
  guard: a reply landing after the flip would overwrite
  the toggled flags), "NOT CONNECTED" on a send with
  nowhere to go, and on success the cached entry's flags
  update in place
  (`profiles.withEntry(entry.copy(flags = newFlags))`),
  the status reading "PUBLISH ON/OFF" / "MATURE
  ON/OFF", then `markLoading` + `requestProfile` (the
  edit-arm shape; the confirmation stands per the
  step-90 rule, the dataserver sending no reply to an
  update).

## A step-98 wiring bug, found and fixed here

The activity's profile dispatch called `hitAt(click.u,
click.v, retryVisible, refreshVisible, firstLifeVisible)`
— it never passed `editFirstLifeVisible`, so EDIT 1ST
LIFE drew but could never fire live: a tap on it fell
through to the halves, silent on the first-life tab.
The pure-function harness (which passes the flag
directly) never caught it — the activity wiring is only
reached by the Android compile and a code readback.
Fixed: the dispatch now computes `editFirstLifeVisible`
via `profileEditFirstLifeVisible(...)` and passes it
(plus `publishTogglesVisible`) to `hitAt`, and the
dispatch comment names the five flags. Step 98's own
checks all still pass; the fix is verified the only way
the activity wiring can be — the Android compile is
clean and the dispatch reads the flags through.

## What is NOT here

- Editing the first-life picture: the update carries
  `flImageId` already, but no picker exists for it in VR
  — the same later chunk steps 97 and 98 named.
- A manual refresh while our own profile is open: the
  edit band is full on both tabs now, and the BACK row
  carries the toggles — it stays a layout decision, our
  own changes riding our own edits, which re-ask
  already.
- The group mask on the inspector: still unrendered,
  the same later chunk the profile steps keep naming.
- No trunk file changed, so no SEAM entry is owed. The
  send is the trunk's `avatarPropertiesUpdate` builder,
  already verified field-for-field against Lumiya's
  PackPayload in step 86 — the two booleans ride the
  same builder, so nothing new is verified there.

## Verification

Host-verified by ProbeHarness section 153 (8 checks,
harness 2204 total): the flag composition (one bit at a
time, the other standing); the labels (reading the
flag's state in words); the visibility rule (exactly on
our own record); the builder (both publish booleans
carried, the rest of the record unchanged — body 135 =
64 + 27 + 13 + 2 + 29, the `str1`/`str2` fields each
appending a NUL, the fixture about 24 chars, first-life
about 11, URL 27); the connect send (a reliable
AvatarPropertiesUpdate carrying the whole record back
with only the two booleans new; false before connect);
the layout (the toggles flank BACK, clear of the
composer row and the edit band); the hit test (the
toggles hit flanking BACK while visible — left centre
UV (0.2031, 0.8086), right centre (0.7969, 0.8086) —
BACK still hits at (0.5, 0.8086), silence while
hidden); the render (the toggles draw only on our own
profile, teal idle, dimmed while loading — the render
probes (60, 414) and (670, 414) clear of the centred
labels). Geometry assertions use the rendered values:
BACK's x truncates to 391 and MATURE's to 655, and the
toggle y/h equal BACK's through the shared fractions
0.7656/0.0859 — the nominal 392/44 are never asserted.
The first verify run tripped the pre-existing
chained-crossing timing flake ("connect chained crossing
reports each region to the status listener", the same
class as steps 84 and 77); it passed on the re-run,
which is the green run recorded here — harness 2204, 0
failures, Android compile clean, native host tests
green. Still owed: first run on a Quest.
