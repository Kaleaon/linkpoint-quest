# M6 step 1010 — UI mode night state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1009 named `UiModeManager.getNightMode`
next. It is unclaimed (surveyed
case-insensitively by grep across app, tools
and docs — no hits). Verified with javap
against android-34 and in
`api-versions.xml`: `getNightMode()I` dates
to API 8, and the `MODE_NIGHT_*` codes are
AUTO 0, NO 1, YES 2 and CUSTOM 3 — CUSTOM
itself since API 30. The read needs no guard
below minSdk 29: an older platform simply
never returns custom, and the code is
classified as a plain int. It is its own
word: which night-mode setting the platform
says this shell runs under, named honestly
beside the UI mode type word. The custom
start/end times are never read, and night
mode is never set.

## Decision

Surface, never gate (pure half in
`quest/uimode/UiModeNightState.kt`). The
activity reads once at create (after the UI
mode type read, before the first render) and
re-reads on resume beside it: `getNightMode()`
on the UI mode service (class-based
`getSystemService(UiModeManager::class.java)`).
No listener or receiver is registered. The
four named codes classify as themselves; an
unrecognised code, a refused read or a
missing service classifies UNKNOWN — never
auto, because no answer named is not the
auto answer. Reading needs no permission, so
the manifest is untouched.

No state earns an in-world note: every
answer is an ordinary platform answer. Flat
word only, like the UI mode type word. The
flat status always names the state beside
it: `Night mode: auto`, `no`, `yes`,
`custom`, or `unknown`.

Nothing is gated: no login refused, no theme
behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire
change.

## Verification

Harness section 1064, 12 checks (11313
total): the doc, classification auto / the
other named modes, unread / unrecognised
reading unknown, no state noted, the flat
word, the loop line always empty, the
initial read at create after the UI mode
type read and before the first render, the
resume re-read with no listener, both status
lines, the pure model / platform read, and
each state on its own flat word. The step-923
adjacency pin moved with the new read (steps
925-1010) and section 1064 is chained at the
end of section 1063. Targeted compile of the
pure model + section 1064 ran 12/12 PASS; the
activity read shape was compile-checked
against android.jar. Whole verify.sh remains
owed from step 931 (box memory pressure) —
do not claim it.

## First Quest run

At the login form the flat status reads
`Night mode: unknown` (or the platform's
answer) beside the UI mode word, silent
in-world either way. Confirm what Horizon OS
reports — unknown forever is the platform's
answer, named as read and never corrected
into the answer we expected.

## Landing

Local 45040084 landed remote
76eebde267e680f8605f058163ad7e2bc1af2901,
tree 6316fea1 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
