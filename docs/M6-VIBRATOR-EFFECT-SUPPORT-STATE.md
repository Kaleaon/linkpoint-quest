# M6 step 1007 — vibrator effect-support state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1006 named the remaining Vibrator getters
next. `Vibrator.areAllEffectsSupported` is
unclaimed (surveyed case-insensitively by grep
across app, tools and docs — no hits). Verified
with javap against android-34 and in
`api-versions.xml`: `areAllEffectsSupported([I)I`
since API 30, above minSdk 29, so the read is
guarded on `SDK_INT >= 30`. It returns an int
code — `VIBRATION_EFFECT_SUPPORT_YES` (1),
`_NO` (2), `_UNKNOWN` (0), confirmed with
javap -constants. It is its own word: whether
the predefined effects a shell might one day
use are supported, named honestly beside the
vibrator amplitude word before any haptics work
is promised. The probed set is the four
predefined effects (click, tick, double click,
heavy click); nothing is ever vibrated.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorEffectSupportState.kt`).
The activity reads once at create (after the
vibrator amplitude read, before the first
render) and re-reads on resume beside it:
`areAllEffectsSupported(...)` on the vibrator
service (class-based
`getSystemService(Vibrator::class.java)`),
guarded on API 30. No listener or receiver is
registered. Code 1 classifies SUPPORTED, 2
UNSUPPORTED; a refused read, missing service,
below-API-30 device, the platform's own
UNKNOWN code, or any unrecognised code
classifies UNKNOWN — never unsupported. Asking
needs no permission (VIBRATE gates vibrating,
not asking), so the manifest is untouched.
Nothing is ever vibrated.

No state earns an in-world note: either answer
is an ordinary platform answer. Flat word only,
like the vibrator amplitude word. The flat
status always names the state beside it:
`Vibrator effects: supported`, `unsupported`,
or `unknown`.

Nothing is gated: no login refused, no haptics
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1061, 12 checks (11277 total):
the doc, classification supported / unsupported,
unread and platform-unknown reading unknown,
no state noted, the flat word, the loop line
always empty, the initial read at create after
the vibrator amplitude read and before the
first render, the resume re-read with no
listener, both status lines, the pure model /
platform read, the noted set, and each state on
its own flat word. The step-923 adjacency pin
moved with the new read (steps 925-1007) and
section 1061 is chained at the end of section
1060. Targeted compile of the pure model +
section 1061 ran 12/12 PASS; the activity read
shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box
memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Vibrator effects: unknown` (or the platform's
answer) beside the vibrator amplitude word,
silent in-world either way. Confirm Horizon OS
reports it at all — unknown forever is the
platform's answer, and controller haptics are a
separate surface this word does not claim.

## Landing

Local e0177786 landed remote
faca8f32e12bb45bb4a15632c43b97ca6555f8af,
tree 36868ab3 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
