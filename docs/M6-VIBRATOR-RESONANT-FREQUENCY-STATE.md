# M6 step 1016 — Vibrator resonant frequency state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1015 named the remaining Vibrator
getter next (`getResonantFrequency`,
seen in javap).
`Vibrator.getResonantFrequency` is
unclaimed (surveyed case-insensitively
by grep across the seed, excluding
.git — only the naming note in the
Q-factor doc). Verified with javap
against android-34 and in
`api-versions.xml`:
`getResonantFrequency()F` dates to
API 34, above minSdk 29, so the shell
guards the read with `SDK_INT >= 34`
and a platform below that reads
unknown. It answers the actuator's
resonant frequency as a float, NaN
when the platform does not know it.
It is its own word: whether the
platform knows its own actuator's
resonant frequency is something no
earlier vibrator word can say. No
threshold is invented — a finite
positive value is reported, and the
raw value is never stored or shown.
Nothing is ever vibrated.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorResonantFrequencyState.kt`).
The activity reads once at create
(after the vibrator Q factor read,
before the first render) and re-reads
on resume beside it:
`getResonantFrequency()` on the
vibrator service (class-based
`getSystemService(Vibrator::class.java)`),
guarded to API 34+. No listener or
receiver is registered. A finite
positive value classifies reported; a
refused read, a missing service, a
platform below API 34, NaN (the
platform's own unknown), a non-finite
value, or zero / negative (not a
physical resonant frequency)
classifies UNKNOWN — never reported,
because no answer named is not a
reported answer. Reading needs no
permission (VIBRATE gates vibrating,
not asking), so the manifest is
untouched.

No state earns an in-world note: every
answer is an ordinary platform answer.
Flat word only, like the vibrator Q
factor word. The flat status always
names the state beside it:
`Vibrator resonant frequency: reported`
or `unknown`.

Nothing is gated: no login refused, no
haptics behaviour changed. Reporting
only. Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1070, 12 checks (11385
total): the doc, classification
reported, the other named answers
(NaN / zero / negative / infinite
reading unknown), unread reading
unknown, no state noted, the flat
word, the loop line always empty, the
initial read at create after the
vibrator Q factor read and before the
first render, the resume re-read with
no listener, both status lines, the
pure model / platform read, and each
state on its own flat word. The
step-923 adjacency pin moved with the
new read (steps 925-1016) and section
1070 is chained at the end of section
1069. Targeted compile of the pure
model + section 1070 ran 12/12 PASS;
the activity read shape was
compile-checked against android.jar.
Whole verify.sh remains owed from step
931 (box memory pressure) — do not
claim it.

## First Quest run

At the login form the flat status reads
`Vibrator resonant frequency: unknown`
(or the platform's answer) beside the
vibrator Q factor word, silent
in-world either way. Confirm what
Horizon OS reports — unknown forever is
the platform's answer, named as read
and never corrected into the answer we
expected.

## Landing

Local d6929f85 landed remote
7809da356523e18a69848580262daa1c5cfe7b08,
tree 5709adcf verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
