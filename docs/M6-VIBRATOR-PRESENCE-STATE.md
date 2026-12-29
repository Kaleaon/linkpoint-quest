# M6 step 1005 — vibrator presence state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1004 named UiModeManager / Vibrator getters
as the next unclaimed platform surface.
`Vibrator.hasVibrator` is unclaimed (surveyed
case-insensitively by grep across app, tools and
docs — no hits). Verified with javap against
android-34 and in `api-versions.xml`:
`hasVibrator()Z` since API 11, below minSdk 29,
so the read needs no guard. It is its own word:
whether the device has a vibrator at all, which a
viewer shell should be able to name honestly
beside the location services word before any
haptics work is promised. The boolean is the
whole surface: no amplitude, effect support or
vibration is ever read or triggered.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorPresenceState.kt`). The
activity reads once at create (after the location
services read, before the first render) and
re-reads on resume beside it: `hasVibrator()` on
the vibrator service (class-based
`getSystemService(Vibrator::class.java)`, avoiding
the API-31-deprecated `VIBRATOR_SERVICE`
constant); no guard is needed (API 11, below
minSdk 29). No listener or receiver is
registered. True classifies PRESENT, false
ABSENT; a refused read or missing service
classifies UNKNOWN — never absent. Asking needs
no permission (VIBRATE gates vibrating, not
asking), so the manifest is untouched. Nothing
is ever vibrated.

No state earns an in-world note: either answer is
an ordinary platform answer. Flat word only, like
the location services word. The flat status
always names the state beside it:
`Vibrator: present`, `absent`, or `unknown`.

Nothing is gated: no login refused, no haptics
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1059, 12 checks (11253 total):
the doc, classification present / absent, unread
reading unknown, no state noted, the flat word,
the loop line always empty, the initial read at
create after the location services read and
before the first render, the resume re-read with
no listener, both status lines, the pure model /
platform read, the noted set, and each state on
its own flat word. The step-923 adjacency pin
moved with the new read (steps 925-1005) and
section 1059 is chained at the end of section
1058. Targeted compile of the pure model +
section 1059 ran 12/12 PASS; the activity read
shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box
memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Vibrator: unknown` (or the platform's answer)
beside the location services word, silent
in-world either way. Confirm Horizon OS reports
it at all — unknown forever is the platform's
answer, and controller haptics are a separate
surface this word does not claim.

## Landing

Local a1a66832 landed remote
a87618156a46868d78606404eea4edb04b945fdb,
tree d8bc6460 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
