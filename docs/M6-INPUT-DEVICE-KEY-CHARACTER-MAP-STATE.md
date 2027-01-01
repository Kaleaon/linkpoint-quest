# M6 step 1038 — Input device key character map state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1037 named `InputDevice.getKeyCharacterMap` next, with the
input-device supports-source word landed. It is unclaimed
(surveyed by grep across the seed — no getKeyCharacterMap hits in the
shell). Verified in `api-versions.xml` and by `javap` against
android-34: `android/view/InputDevice`
`getKeyCharacterMap()Landroid/view/KeyCharacterMap;` carries no
since (it predates the recorded levels), below minSdk 29, so no
guard is needed. The honest shape enumerates
`InputDevice.getDeviceIds()` and, only if that enumeration is
non-empty, asks `getDevice(firstId)` for its key character map — a
device the platform itself just named, never invented. It is its
own word: whether an enumerated input device answers with a key
character map is something the supports-source word (step 1037)
does not say. Unlike that word, the platform answer is an object:
a non-null map is a reported answer, while a null map is unknown,
never absent. The map itself is never stored or shown; the device
and the id are likewise never stored or shown — only whether the
call answered with a map, and then only the flat word, survives
the read.

## Decision

Surface, never gate (pure half in
`quest/input/InputDeviceKeyCharacterMapState.kt`). The activity
reads once at create (after the input-device supports-source read,
before the first render) and re-reads on resume beside it:
enumerate device ids and, only on a non-empty enumeration, read
the first device's `getKeyCharacterMap()`, checked only for being
non-null and discarded. No listener or receiver is registered. A
non-null map classifies reported; a refused read, a null device
or map, or an empty enumeration classifies UNKNOWN — never
absent, because no map named is not proof none exists. Reading
needs no permission, so the manifest is untouched.

No state earns an in-world note: every answer is an ordinary
platform answer. Flat word only, like the supports-source word.
The flat status always names the state beside it:
`Input device key character map: reported` or `unknown`.

Nothing is gated: no login refused, no input behaviour changed.
Reporting only. Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1092, 12 checks (11649 total): the doc,
classification reported, the other named answers (false and null
reading unknown), unread never reading reported, no state noted,
the flat word, the loop line always empty, the initial read at
create after the supports-source read and before the first
render, the resume re-read with no listener, both status lines,
the pure model / platform read, and each state on its own flat
word. The step-923 adjacency pin moved with the new read (steps
925-1038) and section 1092 is chained at the end of section 1091.
Targeted compile of the pure model + section 1092 ran 12/12 PASS;
the activity read shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box memory pressure)
— do not claim it.

## First Quest run

At the login form the flat status reads
`Input device key character map: unknown` (or the platform's
answer) beside the supports-source word, silent in-world either
way. Confirm what Horizon OS reports — unknown forever is the
platform's answer, named as read and never corrected into the
answer we expected.

## Landing

Local 86806106 landed remote
e159c26499230f53cfc0adaebf4e672cefdf9f00, tree 6f8ccba4 verified,
patch 200, head re-read. UNVERIFIED-ON-DEVICE.
