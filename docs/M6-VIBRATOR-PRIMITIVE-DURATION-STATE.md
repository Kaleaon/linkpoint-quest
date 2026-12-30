# M6 step 1014 — Vibrator primitive duration state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1013 named the last Vibrator
per-item getter next.
`Vibrator.getPrimitiveDurations` is
unclaimed (surveyed case-insensitively by
grep across the seed, excluding .git — no
hits). Verified with javap against
android-34 and in `api-versions.xml`:
`getPrimitiveDurations([I)[I` dates to
API 31, above minSdk 29, so the shell
guards the read with `SDK_INT >= 31` and a
platform below that reads unknown. The
elements are durations in milliseconds,
zero for a primitive the platform does
not support. It is its own word: where
steps 1008 and 1012 ask whether the
primitives are supported, this asks
whether they carry a real duration, so it
can distinguish all, some, or none of
the probed set having one. The probed
set is the same five primitives steps
1008 and 1012 probe (click, tick, quick
rise, slow rise, quick fall). Raw
durations and counts are never stored or
shown; only the classified word is.
Nothing is ever vibrated.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorPrimitiveDurationState.kt`).
The activity reads once at create (after
the vibrator effect detail read, before
the first render) and re-reads on resume
beside it: `getPrimitiveDurations(...)`
on the vibrator service (class-based
`getSystemService(Vibrator::class.java)`),
guarded to API 31+. No listener or
receiver is registered. An all-positive
array classifies all, all-zero none,
mixed positive/zero some; a refused
read, a missing service, a platform
below API 31, an empty answer, an answer
whose length does not match the probed
set, or any negative element (not a
duration at all) classifies UNKNOWN —
never none and never some, because no
answer named is not the none answer, a
partial array is never classified as if
it covered the whole set, and a
partly-invalid answer is not a
partial-duration answer. Reading needs
no permission (VIBRATE gates vibrating,
not asking), so the manifest is
untouched.

No state earns an in-world note: every
answer is an ordinary platform answer.
Flat word only, like the vibrator effect
detail word. The flat status always
names the state beside it:
`Vibrator primitive duration: all`,
`some`, `none`, or `unknown`.

Nothing is gated: no login refused, no
haptics behaviour changed. Reporting
only. Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1068, 12 checks (11361
total): the doc, classification all /
the other named answers, unread /
empty / partial / negative reading
unknown, no state noted, the flat word,
the loop line always empty, the initial
read at create after the vibrator effect
detail read and before the first render,
the resume re-read with no listener,
both status lines, the pure model /
platform read, and each state on its own
flat word. The step-923 adjacency pin
moved with the new read (steps
925-1014) and section 1068 is chained at
the end of section 1067. Targeted
compile of the pure model + section
1068 ran 12/12 PASS; the activity read
shape was compile-checked against
android.jar. Whole verify.sh remains
owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Vibrator primitive duration: unknown`
(or the platform's answer) beside the
vibrator effect detail word, silent
in-world either way. Confirm what
Horizon OS reports — unknown forever is
the platform's answer, named as read and
never corrected into the answer we
expected.

## Landing

Local ddb1fa77 landed remote
6e6471f4ae438f62db06cd072153ae1a10babf32,
tree 4dbb47b6 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
