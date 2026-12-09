# M6 step 164 — the login form remembers the last grid + avatar name from VR

Dec 9, 2026 (remote ed51429e). Every launch the login form
started blank — the grid field hard-set to "agni", the
avatar-name field empty — so a returning wearer retyped
their avatar name on the VR keyboard at every login, and a
wearer on any grid but agni retyped that too. The flat
viewer (2.0.4) keeps saved accounts; this shell keeps one
remembered pair, the last successful login's grid + avatar
name, and the form opens on it. That is the whole of this
step: the last login overwrites the pair, so a second
account is a later chunk (a multi-account picker), and the
pair is the only thing remembered. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin model
  (`quest/xr/VrLoginPrefill.kt`): `LoginPrefill` +
  `prefillGridFor` / `prefillUsernameFor` /
  `loginPrefillFor` / `loginPrefillToSave` +
  `LOGIN_PREFILL_DEFAULT_GRID` ("agni", the shell's
  existing default) + `LOGIN_PREFILL_KNOWN_GRIDS` (the
  trunk's `Grid.PRESET_KEYS` — agni, aditi, osgrid,
  kitely, mock — pinned by the harness, so a key added
  to the trunk without a line here fails loudly) +
  `LOGIN_PREFILL_GRID_KEY` / `LOGIN_PREFILL_USERNAME_KEY`
  ("grid" / "username", the store's keys). The grid rule:
  a stored grid restores only when the shell knows the
  key, and anything else — unknown, blank, missing —
  reads as the default, which is `Grid.byKey`'s own
  fallback; the match is exact, so "AGNI" restores as
  "agni", the same grid normalized. The name rule:
  verbatim, exactly as the successful login typed it —
  the login request sends the name verbatim (no trim),
  so the stored name is the name that worked, and a
  blank or missing stored name restores as no name,
  never a guess. The save applies the same rules as the
  restore, so the store never holds a grid the restore
  would refuse.
- The activity's store (`QuestVrActivity.kt`):
  `LOGIN_PREFS = "linkpoint_quest_login"` with
  `loadLoginPrefill` / `saveLoginPrefill` beside the
  teleport history's. The form opens on the pair in
  `onCreate` — the `setText` calls fire the form
  watcher, so the panel's snapshot follows — and the
  pair overwrites on every successful login, in the
  `LoggedIn` arm beside the session's creation, so a
  failed attempt remembers nothing. The store holds two
  plain strings, and it is not per-account keyed the
  other stores' way: there is only ever one remembered
  pair, the last login's, so the file holds the pair
  itself, not one entry per agent id.
- No SEAM entry is owed — no trunk file changed, no new
  wire, no port: the remembered pair is the login
  request's own grid key + username, and the grid keys
  are the trunk's own `Grid.PRESET_KEYS`.

## What is NOT here

- The password, ever. The login attempt already clears
  it (and the single-use MFA code) from the fields in
  its `finally` block, and this step does not take that
  decision: saving a password, even encrypted, is Joe's
  call — the flat viewer's own rule is opt-in,
  AES-256-GCM behind the Keystore, and the cycle-341
  correction is the record of how that choice differs
  per shell.
- The start location (it already defaults to "last"),
  the two checkboxes (per-login attestations — the
  Terms, the grid's critical message — never prefilled),
  or a second remembered account (a multi-account
  picker is a later chunk; the last login overwrites
  the pair).
- A "forget me" / clear control on the form (the pair
  is two strings in the app's private storage, and a
  wearer who wants it gone clears the app's data —
  the same shape as the capture toggles, which carry
  no clear control either).
- First run on a Quest.

## Verification

ProbeHarness section 218 (12 checks, harness 2963
total): every known grid key kept; an unknown, blank
or missing grid reading as the default; an uppercase
grid key reading as the default, the same grid
normalized; the avatar name kept verbatim, including
a trailing space; a blank or missing name reading as
no name; the two rules composing, and nothing
remembered reading as EMPTY; EMPTY being the default
grid with no name; the save resolving an unknown grid
before storing; the save keeping a known grid with the
name verbatim; the known grids being the trunk's preset
keys; the store keys being "grid" and "username"; a
saved pair restoring as the same pair.
