# M6 step 1031 — Input device motion ranges state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1030 named `InputDevice.getMotionRanges` next, with the
input-device keyboard type word landed. It is unclaimed (surveyed
by grep across the seed — no getMotionRanges hits in the shell).
Verified in `api-versions.xml` and by `javap` against android-34:
`android/view/InputDevice`
`getMotionRanges()Ljava/util/List;` dates to API 12, below
minSdk 29, so no guard is needed. The honest shape enumerates
`InputDevice.getDeviceIds()` and, only if that enumeration is
non-empty, asks `getDevice(firstId)` for its motion ranges — a
device the platform itself just named, never invented. It is its
own word: whether an enumerated input device hands back its
motion-range list is something the keyboard type word (step 1030)
does not say. Unlike an empty descriptor or name, an empty list
here is a legitimate reported value: a device with no motion axes
(a plain keyboard, say) truthfully hands back no ranges, the same
way `KEYBOARD_TYPE_NONE` is a legitimate zero. So reported means a
non-null list was handed back, empty included. The ranges
themselves and their count are never stored or shown; the device
and the id are likewise never stored or shown — only whether the
list came back, and then only the flat word, survives the read.

## Decision

Surface, never gate (pure half in
`quest/input/InputDeviceMotionRangesState.kt`). The activity reads
once at create (after the input-device keyboard type read, before
the first render) and re-reads on resume beside it: enumerate
device ids and, only on a non-empty enumeration, read the first
device's `motionRanges`, checked only for being handed back and
discarded. No listener or receiver is registered. A handed-back
list (empty included) classifies reported; a refused read, a null
device, a null list, or an empty enumeration classifies UNKNOWN —
never absent, because no answer named is not an empty answer.
Reading needs no permission, so the manifest is untouched.

No state earns an in-world note: every answer is an ordinary
platform answer. Flat word only, like the keyboard type word. The
flat status always names the state beside it:
`Input device motion ranges: reported` or `unknown`.

Nothing is gated: no login refused, no input behaviour changed.
Reporting only. Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1085, 12 checks (11565 total): the doc,
classification reported, the other named answers (false and null
reading unknown), unread never reading reported, no state noted,
the flat word, the loop line always empty, the initial read at
create after the keyboard type read and before the first render,
the resume re-read with no listener, both status lines, the pure
model / platform read, and each state on its own flat word. The
step-923 adjacency pin moved with the new read (steps 925-1031)
and section 1085 is chained at the end of section 1084. Targeted
compile of the pure model + section 1085 ran 12/12 PASS; the
activity read shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box memory pressure)
— do not claim it.

## First Quest run

At the login form the flat status reads
`Input device motion ranges: unknown` (or the platform's answer)
beside the keyboard type word, silent in-world either way.
Confirm what Horizon OS reports — unknown forever is the
platform's answer, named as read and never corrected into the
answer we expected.

## Landing

Local 3a002ca6 landed remote
90e570b5769abf8a8a7f9aa7f901842d46ea0700, tree 10cd5db3 verified,
patch 200, head re-read. UNVERIFIED-ON-DEVICE.
