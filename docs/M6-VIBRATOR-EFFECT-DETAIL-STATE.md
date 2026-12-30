# M6 step 1013 — Vibrator effect detail state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1012 named the remaining Vibrator
per-item getters next.
`Vibrator.areEffectsSupported` is
unclaimed (surveyed case-insensitively by
grep across the seed, excluding .git — no
hits). Verified with javap against
android-34 and in `api-versions.xml`:
`areEffectsSupported([I)[I` dates to
API 30, above minSdk 29, so the shell
guards the read with `SDK_INT >= 30` and a
platform below that reads unknown. The
elements are
`VIBRATION_EFFECT_SUPPORT_*` codes —
UNKNOWN (0), YES (1), NO (2), verified
by `javap -constants`, not assumed. It
is its own word: where step 1007's
`areAllEffectsSupported` collapses the
answer to one code, this answers per
effect, so it can distinguish all, some,
or none of the probed set — the partial
case the collapsed word hides. The
probed set is the same four effects
step 1007 probes (click, tick, double
click, heavy click). Raw per-effect
codes and counts are never stored or
shown; only the classified word is.
Nothing is ever vibrated.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorEffectDetailState.kt`).
The activity reads once at create (after
the vibrator primitive detail read,
before the first render) and re-reads
on resume beside it:
`areEffectsSupported(...)` on the
vibrator service (class-based
`getSystemService(Vibrator::class.java)`),
guarded to API 30+. No listener or
receiver is registered. An all-YES array
classifies all, all-NO none, mixed
YES/NO some; a refused read, a missing
service, a platform below API 30, an
empty answer, an answer whose length
does not match the probed set, or any
element carrying the platform UNKNOWN
code (0) or an unrecognised code
classifies UNKNOWN — never none and
never some, because no answer named is
not the none answer, a partial array is
never classified as if it covered the
whole set, and a partly-unknown answer
is not a partial-support answer.
Reading needs no permission (VIBRATE
gates vibrating, not asking), so the
manifest is untouched.

No state earns an in-world note: every
answer is an ordinary platform answer.
Flat word only, like the vibrator
primitive detail word. The flat status
always names the state beside it:
`Vibrator effect detail: all`, `some`,
`none`, or `unknown`.

Nothing is gated: no login refused, no
haptics behaviour changed. Reporting
only. Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1067, 12 checks (11349
total): the doc, classification all /
the other named answers, unread /
empty / partial / platform-unknown
reading unknown, no state noted, the
flat word, the loop line always empty,
the initial read at create after the
vibrator primitive detail read and
before the first render, the resume
re-read with no listener, both status
lines, the pure model / platform read,
and each state on its own flat word.
The step-923 adjacency pin moved with
the new read (steps 925-1013) and
section 1067 is chained at the end of
section 1066. Targeted compile of the
pure model + section 1067 ran 12/12
PASS; the activity read shape was
compile-checked against android.jar.
Whole verify.sh remains owed from
step 931 (box memory pressure) — do
not claim it.

## First Quest run

At the login form the flat status reads
`Vibrator effect detail: unknown` (or
the platform's answer) beside the
vibrator primitive detail word, silent
in-world either way. Confirm what
Horizon OS reports — unknown forever
is the platform's answer, named as
read and never corrected into the
answer we expected.

## Landing

Local 9309287f landed remote
b78b45ce7db2dca49736ff16ef7da8d32770c5a1,
tree dc828b8a verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
