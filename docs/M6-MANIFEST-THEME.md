# M6 step 907 — manifest label, theme and splash

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Defect

Step 906's candidate: the platform declarations left —
app label locales, theme/splash. Three stood unfinished:

- `android:label="Linkpoint Quest"` was a hardcoded
  literal in the manifest, with no `strings.xml` at all.
- `android:theme` pointed straight at the stock
  `@android:style/Theme.Material.NoActionBar`. That theme
  is dark (verified in the SDK's `themes_material.xml`:
  `Theme.Material.NoActionBar` inherits the dark material
  ground), so there was no white flash — but the flat
  login form, which is built programmatically and reads
  every colour from the theme, and the cold-start window
  both wore generic material-dark grey instead of the
  viewer's navy/teal panel palette.
- Quest OS is Android 12L-based, so cold start shows the
  system splash screen; with no `windowSplashScreen*`
  items it derived its own background and icon disc,
  neither of them the navy the icon and first frame use.

## Fix

- `res/values/strings.xml`: `app_name` ("Linkpoint
  Quest", `translatable="false"` — a proper name).
  Deliberately no `values-xx` locale trees: the panel UI
  strings are not extracted yet, so a locale directory
  would fake a localization that does not exist. When
  the UI strings are extracted, locales land with them.
- `res/values/colors.xml`: `linkpoint_accent` (`#2EC4B6`,
  the laser / icon-ring teal). The navy ground reuses
  `ic_launcher_background` so splash, window and icon
  share one source and cannot drift apart.
- `res/values/themes.xml`: `Theme.LinkpointQuest.Base`
  (parent the stock dark NoActionBar theme) re-grounding
  `windowBackground` / `colorBackground` / status and
  navigation bars on the navy, `colorAccent` on the
  teal, light-bar flags false; `Theme.LinkpointQuest`
  inherits it — the name the manifest uses.
- `res/values-v31/themes.xml`: `Theme.LinkpointQuest`
  again, parent the base, adding the three
  `windowSplashScreen*` items (background and icon disc
  navy, animated icon the adaptive launcher icon). The
  splash attributes exist only from API 31 and minSdk is
  29, hence the version-qualified directory rather than
  base values.
- Manifest: `android:label="@string/app_name"` and
  `android:theme="@style/Theme.LinkpointQuest"`, once
  each; the hardcoded label and stock theme are gone.

## Verification

Harness section 961 (10 checks): doc referenced; label
and theme point at the resources once each with no
hardcoded label or stock theme left; `strings.xml`
parses and holds the untranslatable `app_name`; no
locale directories; the accent colour parses and holds
the teal; base themes parse with the navy/teal items and
the stock parent; the v31 splash style parses with all
three splash items and the base parent; splash items
stay out of base values; prior manifest declarations
(icon, cleartext, VR category) stand. Beyond the text
pins, the resources were compiled and linked with the
SDK's `aapt2` (build-tools 35.0.0, manifest package
injected the way AGP injects the namespace): link
succeeded and `dump badging` resolved
`application-label:'Linkpoint Quest'` with the adaptive
icon — so every `@string` / `@style` / `@color` /
`@mipmap` reference resolves. One stale pin updated (section 958's
"theme stands" check now names the viewer's own style).
Whole `verify.sh` runs below; native 127
expected (NDK gone).

## First Quest run

Cold-launch from the Horizon library — the splash should
sit on the same navy as the icon, and the flat login
form should open navy with teal accents, not grey. The
library/settings label should still read "Linkpoint
Quest".

## Landing

Landed Dec 27, 2026 as remote
b3e8d30e6095c812a8936aef175dcd4f65a9437d
(tree 6b02cec8e633a3db6aba7ddda2f5ed1bd764271d, verified
local=remote). Whole verify.sh: run 1 section 961 all 10
PASS, only failure the stale section-958 theme pin; run 2
section 961 all 10 PASS, only failure a timing-flaky
texture-fetcher check (passed run 1 and run 3); run 3
10123 PASS, no FAIL, harness + Android compile passed
(reached native), native 127 expected (NDK gone).
Harness total 10123 checks. UNVERIFIED-ON-DEVICE.
