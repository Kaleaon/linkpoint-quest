# M6 step 1039 — Input device lights manager state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1038 named `InputDevice.getLightsManager` next, with the
input-device key-character-map word landed. It is unclaimed
(surveyed by grep across the seed — no getLightsManager hits in the
shell). Verified in `api-versions.xml` and by `javap` against
android-34: `android/view/InputDevice`
`getLightsManager()Landroid/hardware/lights/LightsManager;`
since 31, above minSdk 29, so the read is guarded and below
API 31 it reads null. The honest shape enumerates
`InputDevice.getDeviceIds()` and, only if that enumeration is
non-empty, asks `getDevice(firstId)` for its lights manager — a
device the platform itself just named, never invented. It is its
own word: whether an enumerated input device answers with a
lights manager is something the key-character-map word (step
1038) does not say. Like that word, the platform answer is an
object: a non-null manager is a reported answer, while a null
manager is unknown, never absent. The manager itself is never
stored or shown; the device
and the id are likewise never stored or shown — only whether the
call answered with a manager, and then only the flat word, survives
the read.

## Decision

Surface, never gate (pure half in
`quest/input/InputDeviceLightsManagerState.kt`). The activity
reads once at create (after the input-device key-character-map read,
before the first render) and re-reads on resume beside it:
enumerate device ids and, only on a non-empty enumeration, read
the first device's `getLightsManager()` (API 31+ only, guarded),
checked only for being non-null and discarded. No listener or
receiver is registered. A
non-null manager classifies reported; a refused read, a null
device or manager, an older platform, or an empty enumeration
classifies UNKNOWN — never absent, because no manager named is
not proof none exists. Reading needs
no permission, so the manifest is untouched.

No state earns an in-world note: every answer is an ordinary
platform answer. Flat word only, like the key-character-map word.
The flat status always names the state beside it:
`Input device lights manager: reported` or `unknown`.

Nothing is gated: no login refused, no input behaviour changed.
Reporting only. Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1093, 12 checks (11661 total): the doc,
classification reported, the other named answers (false and null
reading unknown), unread never reading reported, no state noted,
the flat word, the loop line always empty, the initial read at
create after the key-character-map read and before the first
render, the resume re-read with no listener, both status lines,
the pure model / platform read (guard pinned), and each state
on its own flat word. The step-923 adjacency pin moved with the new read (steps
925-1039) and section 1093 is chained at the end of section 1092.
Targeted compile of the pure model + section 1093 ran 12/12 PASS;
the activity read shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box memory pressure)
— do not claim it.

## First Quest run

At the login form the flat status reads
`Input device lights manager: unknown` (or the platform's
answer) beside the key-character-map word, silent in-world either
way. Confirm what Horizon OS reports — unknown forever is the
platform's answer, named as read and never corrected into the
answer we expected.

## Landing

Local 586f1ae6 landed remote
e7d20fc451c9ac43b7a57bfb22049c9714b99c38, tree 9aebf042 verified,
patch 200, head re-read. UNVERIFIED-ON-DEVICE.
