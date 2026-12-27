# M6 step 904 — the manifest declares VR presentation

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Defect

Step 903 fixed the manifest's network half and named the
candidate: re-survey the other manifest/platform declarations
the shell never got. The activity element carried exactly
`android:name` + `android:exported` and a MAIN/LAUNCHER
intent-filter — the M1 flat-probe shape, never updated as the
shell grew an immersive session, a live circuit, and persisted
conversation logs. Consequences on a real Quest:

- **No VR category.** Without
  `<category android:name="com.oculus.intent.category.VR" />`
  Horizon OS classifies the app as a 2D panel app, not an
  immersive one — the classification Meta's native OpenXR
  samples declare in the launcher intent-filter.
- **No `android.hardware.vr.headtracking` feature.** The
  feature Android/Horizon OS use to recognise a VR app;
  declared optional (`required="false"`, `version="1"`, Meta's
  sample shape) so the flat probe + login panel still installs
  anywhere. Advisory spelling, unverified on-device, same
  honesty as the capture features.
- **No `configChanges`, and no state saving to fall back on.**
  `QuestVrActivity` holds the whole session in activity fields
  (login, circuit, XR session, every panel draft — 51k lines)
  and implements neither `onSaveInstanceState` nor
  `onConfigurationChanged`. Any configuration change —
  keyboard attach, locale, font scale, uiMode, panel resize —
  recreates the activity and drops the wearer out of the world
  mid-session, circuit and native session torn down with it.
- **Standard launchMode.** Relaunching from the Horizon shell
  would stack a second activity instance beside the one
  holding the live circuit/native session.
- **No `screenOrientation`.** The flat login panel and the
  immersive session are both landscape surfaces; nothing said
  so.
- **`allowBackup` defaulted true.** The persisted chat / IM /
  group logs, the L$ ledger, saved account names and the mute
  cache (SharedPreferences, per account) would be swept into
  cloud / adb backups. The password is never persisted, but
  conversation history leaving the headset by backup is the
  same privacy family as docs/EYE-TRACKING.md: on-device only.

## Fix

- VR category in the launcher intent-filter (LAUNCHER stands).
- `android.hardware.vr.headtracking`, optional, version 1.
- `android:configChanges` = Meta's native-sample set
  (`screenSize|screenLayout|orientation|keyboardHidden|`
  `keyboard|navigation|uiMode`) plus `locale|fontScale|`
  `density|layoutDirection`. The UI is built programmatically
  at fixed sizes, so not recreating loses no layout pass; the
  trade is that a font-scale/density change applies on next
  launch instead of mid-session — the right side of that trade
  when the alternative is losing the session.
- `android:launchMode="singleTask"` — shell relaunch returns
  to the one live activity.
- `android:screenOrientation="landscape"`.
- `android:allowBackup="false"` on `<application>`.
- `com.oculus.vr.focusaware=true` meta-data (Meta's samples
  declare it so the shell knows the app handles focus changes
  — guardian / system UI — itself; advisory, unverified).
- Deliberately **not** `com.oculus.supportedDevices`: that is
  a store-submission declaration and the distribution route
  (sideload/SideQuest/store) is still Joe's open question in
  docs/SCOPE.md; the harness pins its absence so it lands with
  that decision, not by copy. The Material NoActionBar theme
  stands — the flat login form needs it; Meta's fullscreen
  black theme is for NativeActivity samples with no flat UI.

## Verify

Harness section 958 (10 checks): the doc is referenced from
the manifest; the manifest parses as well-formed XML; the VR
category is declared exactly once beside LAUNCHER; the
headtracking feature is optional v1 exactly once; the
configChanges set is exact; singleTask + landscape + exported
stand on the one activity; allowBackup is false exactly once
on `<application>` with no true contradicting it; focusaware
is declared once; the need still stands (the activity still
implements neither onSaveInstanceState nor
onConfigurationChanged, and the chat/IM/ledger prefs still
exist); and no creep (no supportedDevices, theme and
cleartext declarations stand). Whole verify.sh: harness +
Android compile pass, native 127 expected (NDK gone). The
real proof is still the first Quest install + launch — this
step makes that launch classify, survive, and stay private
rather than replacing it.

## Landing

Landed Dec 27, 2026 as remote fa543a825adb9f23657053d45242e0a0d889c872
(tree 4413053137dddc18d30e9702280d3ee8b48437c9, verified
local=remote). Whole verify.sh: one run, section 958 all 10
PASS, no FAIL, harness + Android compile passed (reached
native), native 127 expected (NDK gone). Harness total
10093 checks. UNVERIFIED-ON-DEVICE.
