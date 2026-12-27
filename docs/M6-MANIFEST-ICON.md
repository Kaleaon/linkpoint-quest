# M6 step 906 — launcher icon

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Defect

Step 905's candidate: launcher icon/banner resources (the
first `res/` tree now exists — the icon is its own step).
Until now the manifest declared no `android:icon`, so the
Horizon shell, Android settings and any sideload launcher
showed the default system icon for "Linkpoint Quest" — the
one surface a wearer sees before first launch carried no
identity at all.

## Fix

- `res/mipmap-anydpi-v26/ic_launcher.xml` +
  `ic_launcher_round.xml`: adaptive icons. minSdk is 29,
  past the API 26 adaptive-icon floor, so the adaptive
  form is the only form owed — no raster densities to
  generate, scale or keep in sync.
- `res/values/ic_launcher_colors.xml`: the background, a
  deep navy (`#0B1F2A`, the panel palette's dark ground).
- `res/drawable/ic_launcher_foreground.xml`: a teal ring
  (the laser / panel accent) around an amber point (the
  capture indicator's face dot) — a link and a point —
  drawn inside the adaptive safe zone (centre 72 of the
  108 viewport) so circle/squircle masks never clip it.
  The same vector is the `<monochrome>` layer, so themed
  icons (API 33+) render the mark instead of a blank.
- Manifest: `android:icon` + `android:roundIcon` on
  `<application>`, once each.

Deliberately no `android:banner`: that is the Android TV /
leanback form, which Horizon OS does not read. Quest store
art (cover, screenshots) is uploaded through the store
console, not the APK, and belongs to Joe's open
distribution question (sideload / SideQuest / store) — not
invented here.

## Verification

Harness section 960 (10 checks): doc referenced; icon and
roundIcon declared once each on `<application>`; both
adaptive-icon files parse with root `adaptive-icon` and
carry background/foreground/monochrome exactly once,
pointing at the colour and drawable; the colour resource
parses and holds the navy; the foreground parses as a
108 vector with the teal ring and amber point and no
raster reference; no banner, no raster mipmap densities;
prior manifest declarations (cleartext, VR category,
backup exclusion) stand. Whole `verify.sh` run; native
127 expected (NDK gone).

## First Quest run

Install — the Horizon library / settings should show the
teal-ring/amber-point mark on navy, not the default icon;
the round form should mask cleanly with nothing clipped.

## Landing

Landed Dec 27, 2026 as remote fd92648ab781fb49e913b76065af157705879bd0
(tree 239b6f0f2976ec17624215435f7005cbb0e1205b, verified
local=remote). Whole verify.sh: one run, section 960 all 10
PASS, no FAIL, harness + Android compile passed (reached
native), native 127 expected (NDK gone). Harness total
10113 checks. UNVERIFIED-ON-DEVICE.
