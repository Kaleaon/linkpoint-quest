# M6 step 909 — about version surface

UNVERIFIED-ON-DEVICE.

## Survey

Step 908's candidate: an about/status surface reporting the
package version. Step 908 made the Gradle declaration the
single source of truth and login reads the installed
`versionName` back through PackageManager — but the wearer
could not see build identity anywhere in-viewer. Surveying
the surfaces a wearer actually sees:

- The flat form (`QuestVrActivity.onCreate`) showed the
  probe status line, Enter VR, a "Log in" heading, the
  fields, and the login status — no version anywhere.
- The VR login panel (`LoginFormPixels`) showed the
  LINKPOINT title, fields, checkboxes, LOG IN, the
  CAPTURE/ACCOUNTS/SOUND buttons, and the status line —
  no version anywhere.
- The only version readers were login (grid-side) and
  Horizon settings (outside the viewer).

So a wearer reporting a bug, or Joe checking which build a
headset runs, had nothing in-viewer to read — the exact
gap step 908's grid-side fix could not close.

## Fix

Smallest honest surface on both forms, one shared value:

- **Read once, share:** `onCreate` reads
  `questPackageVersionName(this)` once into
  `packageVersion`; login's `viewerVersion`, the flat
  subtitle, and every VR form snapshot all consume that
  one value. No second PackageManager query, no
  hand-synced copy, no new hardcoded version string.
- **Flat form:** an about subtitle directly under the
  "Log in" heading — `QuestBuildInfo.aboutLine(...)`
  ("Linkpoint Quest 0.1.0-M6"), a pure formatter over the
  same `resolve()` fallback login uses, so even a failed
  package query shows the pinned fallback rather than a
  blank. Static text, no click handling.
- **VR panel:** `LoginFormState.version` carries the
  snapshot value; the rasterizer draws "VERSION 0.1.0-M6"
  centred under the LINKPOINT title, in the free row
  between the title and the first field row, clear of the
  top-corner buttons. The panel font carries punctuation,
  so the dots and dash render as themselves. Blank (the
  pre-snapshot default) draws nothing, so renders before
  the activity's first snapshot are unchanged. It is not
  a field: no rect, no hit test, no click logic —
  `onPanelClick` is at the JVM method limit and untouched.

Shell-owned; no SEAM divergence, no wire change — the
login `version` field carries the same value as step 908,
now also readable by the wearer. No release scheme claimed
(still Joe's call with distribution); the version itself
does not move in this step.

## Verification

Harness section 963 (`tools/ProbeHarnessAboutVersion.kt`,
10 checks): doc referenced from QuestBuildInfo, activity,
and panel pixels; `aboutLine` reported-wins (trimmed) and
null/blank fallback; exactly one package-version read in
the activity, shared with login; flat subtitle uses
`aboutLine(packageVersion)` with no hardcoded version in
the activity; snapshot carries `version = packageVersion`;
state default blank with the version in `toString`;
pixels — blank/whitespace renders identical, a version
changes the render, and a different version changes it
again, with the `isNotBlank` guard and VERSION prefix
pinned in source; no `LoginFormField.VERSION` invented and
the step-908 identity (Gradle `0.1.0-M6`, fallback) stands.
The section-962 "login reads package" pin was updated for
the read-once shape. Whole `verify.sh` result recorded
under Landing; native 127 expected (NDK gone).

## First Quest run

Launch — the flat form shows "Linkpoint Quest 0.1.0-M6"
under the Log in heading; enter VR — the login panel
shows "VERSION 0.1.0-M6" under the LINKPOINT title, clear
of the fields and corner buttons, matching Horizon
settings and the grid login version.

## Landing

Landed Dec 27, 2026 as remote
53776491cb4369f28ece17a270246fe956b24af9
(tree 859f220bb1b730985cefa6792363badd3b8c0fc2, verified
local=remote). Whole verify.sh: one run, section 963
all 10 PASS, 10143 PASS, no FAIL, harness + Android
compile passed (reached native), native 127 expected
(NDK gone). Harness total 10143 checks.
UNVERIFIED-ON-DEVICE.
