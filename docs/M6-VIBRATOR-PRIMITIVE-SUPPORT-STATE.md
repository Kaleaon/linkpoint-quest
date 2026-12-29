# M6 step 1008 — vibrator primitive-support state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1007 named the remaining Vibrator getters
next. `Vibrator.areAllPrimitivesSupported` is
unclaimed (surveyed case-insensitively by grep
across app, tools and docs — no hits). Verified
with javap against android-34 and in
`api-versions.xml`: `areAllPrimitivesSupported([I)Z`
since API 30, above minSdk 29, so the read is
guarded on `SDK_INT >= 30`. Unlike step 1007's
`areAllEffectsSupported`, it returns a plain
boolean, not the `VIBRATION_EFFECT_SUPPORT_*`
int code — there is no platform UNKNOWN answer,
so unknown comes only from a refused or missing
read or a below-API-30 device. The primitive
constants live in `VibrationEffect.Composition`
(itself since API 30, verified with
javap -constants): `PRIMITIVE_CLICK` (1),
`PRIMITIVE_QUICK_RISE` (4), `PRIMITIVE_SLOW_RISE`
(5), `PRIMITIVE_QUICK_FALL` (6) and
`PRIMITIVE_TICK` (7) date to API 30, while
`PRIMITIVE_THUD`, `PRIMITIVE_SPIN` and
`PRIMITIVE_LOW_TICK` date to API 31 — the probed
set is the API 30 five, so an API 30 device is
never marked unsupported for primitives it
predates. It is its own word: whether composed
primitive haptics a shell might one day use are
supported, named honestly beside the vibrator
effects word before any haptics work is
promised. Nothing is ever vibrated.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorPrimitiveSupportState.kt`).
The activity reads once at create (after the
vibrator effect-support read, before the first
render) and re-reads on resume beside it:
`areAllPrimitivesSupported(...)` on the vibrator
service (class-based
`getSystemService(Vibrator::class.java)`),
guarded on API 30. No listener or receiver is
registered. True classifies SUPPORTED, false
UNSUPPORTED; a refused read, missing service,
or below-API-30 device classifies UNKNOWN —
never unsupported. Asking needs no permission
(VIBRATE gates vibrating, not asking), so the
manifest is untouched. Nothing is ever vibrated.

No state earns an in-world note: either answer
is an ordinary platform answer. Flat word only,
like the vibrator effects word. The flat status
always names the state beside it:
`Vibrator primitives: supported`, `unsupported`,
or `unknown`.

Nothing is gated: no login refused, no haptics
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1062, 12 checks (11289 total):
the doc, classification supported / unsupported,
unread reading unknown, no state noted, the
flat word, the loop line always empty, the
initial read at create after the vibrator
effect-support read and before the first
render, the resume re-read with no listener,
both status lines, the pure model / platform
read, the noted set, and each state on its own
flat word. The step-923 adjacency pin moved
with the new read (steps 925-1008) and section
1062 is chained at the end of section 1061.
Targeted compile of the pure model + section
1062 ran 12/12 PASS; the activity read shape
was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box
memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Vibrator primitives: unknown` (or the
platform's answer) beside the vibrator effects
word, silent in-world either way. Confirm
Horizon OS reports it at all — unknown forever
is the platform's answer, and controller
haptics are a separate surface this word does
not claim.

## Landing

Local 8e36a1db landed remote
a7feaf9cda388859be08a0f74abc9f96328a01e5,
tree acd2a57e verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
