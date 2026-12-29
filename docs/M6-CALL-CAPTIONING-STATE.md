# M6 step 1003 — call captioning state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1002 read `isSystemAudioCaptioningUiEnabled`
and named the remaining captioning getters next.
`isCallCaptioningEnabled` is unclaimed (surveyed
case-insensitively by grep across app, tools and
docs — no hits). Verified with javap against
android-34 and in `api-versions.xml`:
`isCallCaptioningEnabled()Z` since API 33, above
minSdk 29, so the read needs a guard. It is its
own word: whether call captioning is enabled for
the wearer, distinct from system-audio captioning
and its UI, which a viewer shell should be able
to name honestly beside the system audio
captioning UI word.

## Decision

Surface, never gate (pure half in
`quest/accessibility/CallCaptioningState.kt`).
The activity reads once at create (after the
system-audio captioning UI read, before the first
render) and re-reads on resume beside it:
`isCallCaptioningEnabled()` on the captioning
service (`Context.CAPTIONING_SERVICE`), guarded
`SDK_INT >= 33`; below that the read is absent,
never disabled. No listener or receiver is
registered. True classifies ENABLED, false
DISABLED; a refused read, missing service, or a
platform below API 33 classifies UNKNOWN — never
disabled. Reading needs no permission, so the
manifest is untouched. The caption style, locale
and font scale are never read.

No state earns an in-world note: either answer is
an ordinary platform answer. Flat word only, like
the system audio captioning UI word. The flat
status always names the state beside it:
`Call captioning: enabled`, `disabled`, or
`unknown`.

Nothing is gated: no login refused, no captioning
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1057, 12 checks (11229 total): the
doc, classification enabled / disabled, unread
reading unknown, no state noted, the flat word,
the loop line always empty, the initial read at
create after the system-audio captioning UI read
and before the first render, the resume re-read
with no listener, both status lines, the pure
model / platform read with its API 33 guard, the
noted set, and each state on its own flat word.
The step-923 adjacency pin moved with the new read
(steps 925-1003) and section 1057 is chained at
the end of section 1056. Targeted compile of the
pure model + section 1057 ran 12/12 PASS; the
activity read shape was compile-checked against
android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Call captioning: unknown` (or the platform's
answer) beside the system audio captioning UI
word, silent in-world either way. Confirm Horizon
OS reports it at all — unknown forever is the
platform's answer.

## Landing

Local 8a29aa01 landed remote
2d305dc7a3698ba5aa2d386be4353cd58ab813dd,
tree 922a606c verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
