# M6 step 1011 — UI mode contrast state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1010 named `UiModeManager.getContrast`
next. It is unclaimed (surveyed
case-insensitively by grep across app/src,
tools and docs — no hits). Verified with
javap against android-34 and in
`api-versions.xml`: `getContrast()F` dates
to API 34, above minSdk 29, so the shell
guards the read with `SDK_INT >= 34` and a
platform below that reads unknown. It is
its own word: which contrast level the
platform says this shell runs under, named
honestly beside the night mode word. Only
the sign of the level is classified; the
raw level is never stored or shown, and
contrast is never set.

## Decision

Surface, never gate (pure half in
`quest/uimode/UiModeContrastState.kt`). The
activity reads once at create (after the
night mode read, before the first render)
and re-reads on resume beside it:
`getContrast()` on the UI mode service
(class-based
`getSystemService(UiModeManager::class.java)`),
guarded to API 34+. No listener or receiver
is registered. A level below zero classifies
low, exactly zero default, above zero high;
a non-finite level, a refused read, a
missing service or a platform below API 34
classifies UNKNOWN — never default, because
no answer named is not the default answer.
Reading needs no permission, so the
manifest is untouched.

No state earns an in-world note: every
answer is an ordinary platform answer. Flat
word only, like the night mode word. The
flat status always names the state beside
it: `UI contrast: low`, `default`, `high`,
or `unknown`.

Nothing is gated: no login refused, no
theme behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire
change.

## Verification

Harness section 1065, 12 checks (11325
total): the doc, classification default /
the other named levels, unread / non-finite
reading unknown, no state noted, the flat
word, the loop line always empty, the
initial read at create after the night mode
read and before the first render, the
resume re-read with no listener, both status
lines, the pure model / platform read, and
each state on its own flat word. The step-923
adjacency pin moved with the new read (steps
925-1011) and section 1065 is chained at the
end of section 1064. Targeted compile of the
pure model + section 1065 ran 12/12 PASS; the
activity read shape was compile-checked
against android.jar. Whole verify.sh remains
owed from step 931 (box memory pressure) —
do not claim it.

## First Quest run

At the login form the flat status reads
`UI contrast: unknown` (or the platform's
answer) beside the night mode word, silent
in-world either way. Confirm what Horizon OS
reports — unknown forever is the platform's
answer, named as read and never corrected
into the answer we expected.

## Landing

Local 96586636 landed remote
4e001e8fbca9e5176905247850dbdd5eb4889597,
tree 5db93819 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
