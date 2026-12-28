# M6 step 910 — in-world about version

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 909's candidate: version was login-form-only. Step 908 made
the Gradle `versionName` the single source of truth, read back
through PackageManager into `packageVersion`; step 909 showed it
on the flat login form and the VR login panel. Once logged in,
though, the wearer could not read build identity anywhere
in-world — exactly where a bug report starts ("which build are
you on?" mid-session meant logging out or leaving VR).

The post-login hub is the chat panel (Y button): every other
view is reached from it. Its layout has one free band — between
the bottom button row (INVENTORY / LEDGER / DONE / BALANCE /
TELEPORT, ending at 0.8516 of panel height) and the status line
(0.935). At the default 1024×512 panel that is y 436..478, and a
line-type row (14 px) at y 448 sits clear of both.

## Change

- `ChatPanelState.version: String = ""` — blank default, carried
  in `toString` (build identity is not a secret).
- `renderChatPanelPixels` draws `VERSION <version>` centred at
  0.875 of height in `LABEL_TEXT` when non-blank — the same
  wording and colour as the login panel's line (step 909).
  Blank draws nothing.
- Only the activity's chat-hub snapshot passes
  `version = packageVersion`. The IM thread and group session
  views share this renderer but construct their state without a
  version, so they render exactly as before — the hub is the
  about surface, conversations stay uncluttered.
- No rect, no click item, no `onPanelClick` change (it is at
  the JVM method limit). No new hardcoded version string; the
  one PackageManager read in `onCreate` still feeds login, the
  flat subtitle, the login panel, and now the chat hub.
- The status / typing line is untouched and coexists: version
  sits in its own band above it.

Shell-owned. No SEAM divergence, no wire change.

## Verification

Harness section 964 (`tools/ProbeHarnessInWorldAbout.kt`, 10
checks): doc referenced; state default blank + `toString`
carries it; hub passes `packageVersion` (two snapshot sites
total — login + chat — and still one PackageManager read, no
hardcoded version in the activity); blank/whitespace renders
identical to no version; a version changes the pixels; pixels
track the value; the draw sits at 0.875 with no
`ChatPanelItem.VERSION`; status coexists with the version line;
IM/group panels pass no version; no hardcoded identity in the
panel. Section 963's snapshot-count pin updated 1 → 2 for the
new site.

## First Quest run

Log in, press Y in-world: the chat panel shows
`VERSION 0.1.0-M6` centred between the bottom buttons and the
status line, matching Horizon settings and the version the grid
was told at login. Open an IM thread and a group session: no
version line there. Send a chat message: the status line still
reads clear below the version.

## Landing

Landed Dec 27, 2026 as remote
b13b051660d7ee5738080a64cae3360abecd58de
(tree 31f09f90d78be9edd069d9bcc52debae5f9877fc, verified
local=remote). Whole verify.sh: one run, section 964
all 10 PASS, 10153 PASS, no FAIL, harness + Android
compile passed (reached native), native 127 expected
(NDK gone). Harness total 10153 checks.
UNVERIFIED-ON-DEVICE.
