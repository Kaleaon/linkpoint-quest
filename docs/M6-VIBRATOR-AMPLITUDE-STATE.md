# M6 step 1006 — vibrator amplitude-control state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1005 named the remaining Vibrator getters
next. `Vibrator.hasAmplitudeControl` is unclaimed
(surveyed case-insensitively by grep across app,
tools and docs — no hits). Verified with javap
against android-34 and in `api-versions.xml`:
`hasAmplitudeControl()Z` since API 26, below
minSdk 29, so the read needs no guard. It is its
own word: whether the vibrator supports amplitude
control, which a viewer shell should be able to
name honestly beside the vibrator presence word
before any haptics work is promised. The boolean
is the whole surface: no effect support or
vibration is ever read or triggered.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorAmplitudeState.kt`). The
activity reads once at create (after the vibrator
presence read, before the first render) and
re-reads on resume beside it:
`hasAmplitudeControl()` on the vibrator service
(class-based `getSystemService(Vibrator::class.java)`);
no guard is needed (API 26, below minSdk 29). No
listener or receiver is registered. True
classifies SUPPORTED, false UNSUPPORTED; a
refused read or missing service classifies
UNKNOWN — never unsupported. Asking needs no
permission (VIBRATE gates vibrating, not asking),
so the manifest is untouched. Nothing is ever
vibrated.

No state earns an in-world note: either answer is
an ordinary platform answer. Flat word only, like
the vibrator presence word. The flat status
always names the state beside it:
`Vibrator amplitude: supported`, `unsupported`,
or `unknown`.

Nothing is gated: no login refused, no haptics
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1060, 12 checks (11265 total):
the doc, classification supported / unsupported,
unread reading unknown, no state noted, the flat
word, the loop line always empty, the initial
read at create after the vibrator presence read
and before the first render, the resume re-read
with no listener, both status lines, the pure
model / platform read, the noted set, and each
state on its own flat word. The step-923
adjacency pin moved with the new read (steps
925-1006) and section 1060 is chained at the end
of section 1059. Targeted compile of the pure
model + section 1060 ran 12/12 PASS; the activity
read shape was compile-checked against
android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Vibrator amplitude: unknown` (or the platform's
answer) beside the vibrator presence word, silent
in-world either way. Confirm Horizon OS reports
it at all — unknown forever is the platform's
answer, and controller haptics are a separate
surface this word does not claim.

## Landing

Local 5885d426 landed remote
ab6da51cf98e4bf8b4cba9cbbb3110ce42b13b31,
tree 0ffe41ba verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
