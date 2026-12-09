# M6 step 165 — the saved accounts picker from VR

Dec 9, 2026 (remote 0231c27f2db89b3791d4bad5f4044633e9a130fa). Step 164 remembered one pair —
the last successful login's grid + avatar name — and the form
opened on it, which is right for one account and wrong for
two: the second login overwrote the first, so the first was a
retyped name again. The flat viewer (2.0.4) keeps saved
accounts; this shell keeps the same list at its own scale —
five pairs, most-recent first — and the ACCOUNTS picker on
the login form is the way back to any of them: a row tap
fills the form with that account's grid + avatar name, and
LOG IN sends it. The form still opens on the last pair
(step 164's rule, untouched), and the picker's first row is
always that pair, so the prefill and the picker agree, and a
wearer with one account never needs the picker at all. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin model + store
  (`quest/xr/VrLoginPrefill.kt`'s pair reused as the entry
  type; `quest/xr/VrSavedAccounts.kt` new):
  `SAVED_ACCOUNTS_CAP` (5 — five pairs fit the picker's
  nine rows with room) + `SAVED_ACCOUNTS_KEY`
  ("accounts", the store's key) +
  `savedAccountsWithLogin` / `savedAccountLabel` /
  `serializeSavedAccount` / `serializeSavedAccounts` /
  `parseSavedAccountEntries` / `restoredSavedAccounts`.
  The list rule: a successful login moves its pair to the
  front — a re-login of a saved account moves it to the top
  instead of duplicating it (the grid matches exactly, the
  name case-insensitively, the grid's own rule, so a name
  typed in a different case does not fork the list), a
  login on a different grid is a different account, and
  the cap drops the oldest. A blank username records
  nothing. The pair rides the step-164 save rule
  (`loginPrefillToSave`), so the store never holds a grid
  the restore would refuse. The row reads "NAME @ GRID".
  The stored form is the log's own `|`-separated shape,
  one line per account, arrival order (oldest first): the
  grid rides bare, the username base64'd, so a name
  carrying the separator or a newline can never break a
  line; the restore folds `savedAccountsWithLogin` over
  the arrival-order rows, re-applying the model's own
  dedup and cap on the way back in. A malformed line is
  dropped, never fatal — a torn write or a hand edit
  costs that account, not the list.
- The picker view (`quest/xr/VrSavedAccountsPanel.kt`
  new): `SavedAccountsPanelState` /
  `SavedAccountsHit` (`AccountRow` / `Back`) /
  `SavedAccountsPanelLayout` (the teleport-history
  picker's layout, shared by design — the same rows at
  28 px pitch, the same BACK rect, so the lists can never
  drift) / `renderSavedAccountsPanelPixels` (title
  "SAVED ACCOUNTS", one bright row per account, "NO
  SAVED ACCOUNTS YET" dim while the list is empty, BACK
  alone in the footer — five accounts fit the nine rows,
  so there is no page to walk). The view has no status of
  its own: nothing about it is asynchronous, so its
  status line stays blank and the form view's status
  carries the "FILLED IN <name>" confirmation after a
  row tap.
- The form's ACCOUNTS button
  (`quest/xr/LoginFormPixels.kt`): `LoginFormField.ACCOUNTS`
  + the `accountsButton` rect top-left (0.0234, 0.0234,
  0.1172, 0.0625) — the CAPTURE button's mirror, the same
  size, clear of the centred title — drawn by
  `drawAccountsButton`, hit-tested by the layout's single
  source of truth, so the drawn button and the clickable
  button can never drift.
- The activity's store + wiring (`QuestVrActivity.kt`):
  `SAVED_ACCOUNTS_PREFS = "linkpoint_quest_saved_accounts"`
  with `loadSavedAccounts` / `saveSavedAccounts` beside
  the login prefill's, the list loaded once in `onCreate`
  and standing until a successful login adds to it; the
  `savedAccounts` volatile (one immutable swap per login,
  the teleport history's idiom) + the `accountsOpen`
  volatile with its own pixel cache; the pixels-provider
  branch after the capture view's, reading the list live
  each frame; the form dispatch opening the picker on an
  ACCOUNTS tap (the keyboard closing if it was up); the
  picker dispatch (a row tap filling the form's fields
  through `runOnUiThread` — the `setText` calls fire the
  form watcher, the carets set to the ends, the status
  "FILLED IN <name>" — and closing the picker; BACK
  closing it without filling anything; a tap on an empty
  row doing nothing); the `LoggedIn` arm recording the
  login in the list and closing the picker; the picker
  closing on Exit VR teardown and on a fresh panel, the
  capture view's reset sites, so a re-enter starts on
  the form. A failed login remembers nothing, so a
  typo'd name can never lodge itself in the list.
- No SEAM entry is owed — no trunk file changed, no new
  wire, no port: the saved list is the login request's
  own grid key + username, carried by the step-164 model.

## What is NOT here

- The password, ever. The login attempt already clears
  it (and the single-use MFA code) from the fields in
  its `finally` block, and this step does not take that
  decision: saving a password, even encrypted, is Joe's
  call — the flat viewer's own rule is opt-in,
  AES-256-GCM behind the Keystore.
- Forgetting one saved account (a named later chunk):
  this step fills the form from the list; it does not
  yet remove from it. A renamed avatar adds a new row
  and the old one lingers until the cap evicts it — the
  FORGET arm is the next run's call if the list grows
  one.
- A per-account picker on the form's open (the form
  still opens on the last pair, step 164's rule — the
  picker is the chooser, the prefill is the opener).
- First run on a Quest.

## Verification

ProbeHarness section 219 (18 checks, harness 2981
total): a first login starting the list with itself
first; a second login going first and the first staying
second; a re-login moving its pair to the top instead of
duplicating it; the same name in a different case not
forking the list; the same name on a different grid being
a different account; the cap at five dropping the
oldest; a blank username recording nothing; a login on
an unknown grid storing as agni; the row reading
"NAME @ GRID"; the store key being "accounts"; the list
serializing and parsing back in order, newest first; one
account serializing as `grid | base64 name`; a malformed
stored line dropped with the good accounts standing; a
blank store parsing to no accounts and a long one capping
at five; the picker hit test mapping rows and BACK and
nothing else; the picker render drawing rows bright and
the empty state dim; the form gaining ACCOUNTS top-left,
the CAPTURE button's mirror; the form render drawing
the ACCOUNTS button teal.
