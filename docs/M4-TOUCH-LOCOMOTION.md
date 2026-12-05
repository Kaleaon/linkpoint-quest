# M4 — Touch input + thumbstick locomotion + panel interaction

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). The first M4 step:
the Touch controllers' thumbsticks + face buttons are live input,
and the left stick walks the avatar — the input the M3 capture
sampling deliberately left out (it read grip / aim poses +
trigger / grip floats only).

## What the grid actually carries

Second Life / OpenSim movement is the `AgentUpdate` control
flags (the vendored `AgentControl` bits in the trunk's `Wire.kt`
— AT_POS / AT_NEG / LEFT_POS / LEFT_NEG / UP_POS / UP_NEG /
FAST_AT / FAST_LEFT / FLY / …). The trunk's idle loop sends one
AgentUpdate per second with zero flags. This chunk extends the
same update with the Touch input at grid rate — nothing new is
invented on the wire.

## What lands here

**Native touch actions** (`app/src/main/cpp/xr_sample.*`):
the capture action set gains five actions — `thumbstick_x` /
`thumbstick_y` (float, per hand), `primary_button` /
`secondary_button` / `menu_button` (boolean, per hand) — and the
Touch profile suggestion grows 8 → 17 bindings (the original 8
plus `/user/hand/{left,right}/input/thumbstick/{x,y}`,
`{left}/x/click`, `{right}/a/click`, `{left}/y/click`,
`{right}/b/click`, `{left}/menu/click`). A runtime that rejects
the full set falls back to the original 8 — controllers live
without touch, the sample reads zeros for the thumbstick +
buttons, and the create reason says so. A touch-action creation
failure likewise never takes the controllers down. The sample
reads the touch values only when the full suggestion landed
(`touch_created`).

**The wire** (`xr_sample_jni.cpp`): the sample wire grows
371 → 377 fields — the 6 touch fields ride at the tail (per
controller: thumbstick X, thumbstick Y, button bitmask; LEFT
then RIGHT), so the established offsets never shift. The Kotlin
parser (`NativeXrSample.kt`) reads the tail after the body and
treats a garbage tail field as malformed like any other garbage
field. The button bits: 1 primary (A right / X left), 2
secondary (B right / Y left), 4 menu (left only).

**`TouchLocomotion`** (`app/linkpoint/quest/xr/`, shell-owned,
pure Kotlin) — the Touch → locomotion state machine, one
instance per VR session, owned by the capture sampler:

- Left thumbstick: Y is forward / back (stick-up +Y is forward,
  the OpenXR convention), X is strafe (stick-right +X is right).
  Dead zone 0.15; full deflection past 0.85 runs (FAST_AT /
  FAST_LEFT). Diagonal deflection sets both flags.
- Right thumbstick X: snap turn, 30° a step, 250 ms cooldown,
  re-armed by returning under 0.3 — holding the stick over never
  repeats. Stick-right turns right: the yaw offset decreases, in
  the avatar-local convention (yaw from +X toward +Y).
- Right thumbstick Y: fly up / down, only while flying — ignored
  on the ground.
- A (right primary): jump on the ground, rise in the air — a
  latched UP_POS (1.2 s, so the 1 Hz AgentUpdate loop is
  guaranteed at least one update carrying the press).
- B (right secondary): toggles flying — the FLY flag rides the
  update while flying.
- X / Y (left primary / secondary) and menu are reported in the
  state and unbound in this chunk — no action, no flag.

**Wiring** — the sampler steps the model once per sampled frame
(`CaptureSampler.lastLocomotion`); the frame loop mirrors it to
a volatile `lastLocomotion`; the activity passes it to
`RegionConnect` as `locomotionSource` (next to `poseSource`).
`sendAgentUpdate` reads the intent: a fresh intent's control
flags go on the wire (posed and idle updates alike), and its
snap-turn yaw offset turns the posed body yaw
(`PoseAgentUpdate.agentUpdateWithPose` gains `yawOffsetRadians`;
the head rotation stays relative to the turned body, so the
head's world direction does not change when the wearer
snap-turns without turning their head). A stale intent sends
zero movement flags — but its yaw offset is accumulated state
and is still applied, so the avatar does not snap back when the
input goes quiet. `agentUpdatesWithMovement` counts updates
that carried non-zero flags. The activity's status line reports
flying and the accumulated yaw offset when either is non-zero.

## Step 2 — the snap-turn offset on the local avatar mesh

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). Step 1 turned the
grid's avatar (the posed body yaw in `AgentUpdate`) but left
the wearer's own body in-world facing the physical direction —
grid and local disagreed by every snap turn. This step closes
that: the local avatar turns by the same yaw offset, read once
per frame from the frame loop's mirrored locomotion intent
(`FrameLoop.lastLocomotion`), so body, attachments, and proxy
all turn by the same amount in the same frame.

**The pivot is the tracked head's vertical line**
(`AvatarTurn`, `app/linkpoint/core/tracking/`, pure Kotlin):
the mesh head stays pinned to the tracked head position while
the body turns beneath it — the head's world direction does
not change when the wearer snap-turns without turning their
head, the same rule the grid side keeps. That is the price of
the head anchor (`BridgedPose.anchorFor` lands the mesh head
on the rig head): the feet swing by the head–pelvis horizontal
offset (a few centimetres while standing), where the grid
avatar turns about its position instead. A zero offset is exact
identity — the avatar faces play-space +X, as before.

**What turns, and how:**

- **System body** (`SkinnedAvatarMesh`): `update` gains a
  `rotation` (default identity). The scene passes the turned
  anchor (`AvatarTurn.rotateAboutVertical(anchor, rigHead,
  yaw)`) with the turn rotation, so the mesh head lands on
  the tracked head and the body turns beneath it. A turn
  never rebuilds the entity — the rotation rides the per-frame
  entity transform. The bone palette is untouched: it lives in
  rig space, and the entity transform maps rig space to world,
  so the rotation composes on the entity, not in the bones.
- **Worn-mesh attachments** (`planWornMeshDraw`): the plan
  gains `yawOffsetRadians` + `turnPivot` (the tracked head).
  Each entry's world position rotates about the pivot's
  vertical line and its world rotation pre-multiplies by the
  yaw, so an attachment turns with the body it is worn on.
  A zero offset, or a null pivot, plans the entry unturned —
  the pivot is what the plan cannot invent. The draw
  (`WornMeshDraw.applyTransform`) already sets the entity
  transform from the plan's world position + rotation, and
  the rigged palettes (rig space, from the unturned pose)
  stay valid for the same reason as the body's.
- **Pose proxy** (`SyncedWorldScene`): each part's centre
  rotates about the tracked head's vertical line and its
  rotation pre-multiplies by the yaw — the same turn the mesh
  and the attachments take, so the fallback never disagrees
  with the body it stands in for.

**Wiring** — the scene gains `yawOffsetProvider`
(`frameLoop?.lastLocomotion?.yawOffsetRadians ?: 0f`, wired
in `QuestVrActivity` next to `avatarPoseProvider`). The
world objects the sync draws are NOT turned — they are world
objects, correctly unturned; only the wearer's own avatar
turns.

## Step 3 — panel interaction: laser pointer + click

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). Step 2 turned the
wearer's body with the snap turn; the login panel was still
display-only — the wearer could see the form but not point at
it. This step lands the interaction layer: a laser pointer from
the Touch controllers, a hover in panel UV, and a click on the
trigger's press edge, all in LOCAL space against the quad the
frame loop submits.

**The ray** (`panelRayHit`, `app/linkpoint/quest/xr/PanelPointer.kt`,
pure Kotlin): the aim ray — origin = the controller's aim
position, direction = its aim orientation applied to -Z (the
OpenXR aim convention) — against the panel plane (centre +
normal = the panel orientation's +Z, which faces the wearer).
The strike's local x / y become UV: u left → right, v top →
bottom (the texture's top row is the panel's +Y edge). A hit is
null when the aim is invalid, the ray is parallel to the panel,
the panel is behind the ray, the ray strikes the back face (the
panel is one-sided — a controller past it does not point at it),
or the strike falls outside the quad. The panel pose comes from
`placePanelInFrontOfHead` on the same head pose the frame loop's
layer is built from, so the hit matches the submitted quad
exactly.

**The pointer** (`PanelPointer`, same file): one instance per VR
session, stepped by the capture sampler once per sampled frame
from the controllers' aim poses + triggers + the head pose — but
only while a panel is up (`panelGeometry` + `panelActive`; a
hidden panel clears the state, so the laser vanishes with the
panel and no click can fire at a panel that is not there). While
hidden the pointer idles: its trigger edges keep tracking, so a
press held through a hide / show fires nothing when the panel
returns. Hand rule: when both hands hover, the nearer hit points
(the wearer points with the closer hand); a tie goes to the right
hand, the conventional pointer hand. When neither hovers, the
laser still draws — from the right hand's aim when valid, else
the left's — ending at 3 m, so the wearer sees where they point
even off-panel. With no valid aim at all there is no laser and no
hover.

**The click**: the trigger's press edge (rising past 0.75) while
the same hand hovers fires one click — the hover UV, the hand,
the sample time — recorded (`clicks` + `lastClick`) and reported
on the status line ("panel hover (0.42, 0.61)", "clicked (0.42,
0.61) ×2"). A held trigger never repeats (the trigger must fall
under 0.25 to re-arm), and a press that starts before the hand
hovers fires nothing when it lands on the panel — the edge, not
the level, is the click. Both hands' edges are tracked every
frame, hovering or not, so the rule holds across hand switches
too.

**The laser** (`planPanelLaser` + `SyncedWorldScene`): the beam
as a scene plan — the shared unit cube scaled to (length, 5 mm,
5 mm) with its +X along the beam, in a teal appearance (the
panel border's colour) — drawn by one entity, created once and
re-transformed per frame, removed when there is no beam. It
draws before anything in `updateAvatar` that can early-return:
the panel is up before login, when there is no driven pose yet,
and the laser matters most then.

**Wiring** — the sampler gains `panelGeometry` + `panelActive`
(the activity passes `VrPanelGeometry.DEFAULT` — the same
default the panel controller is built with — and
`panelController?.visible == true`); the frame loop mirrors
`capture.lastPointer` to `lastPanelPointer` (volatile, like
`lastLocomotion`); the scene gains `panelLaserProvider` (the
activity gates it on the panel's visibility); the status line
gains `pointerLine`.

## Step 4 — the live login form's pixels (View → texture)

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). Steps 1–3 gave the
wearer locomotion, a turning body, and a laser + click on the
login panel — but the panel still showed the M2 placeholder, and
a click was an event with no target. This step is the form's
pixels: the panel shows the live login form, and a click does
what the form says.

**The rasterizer** (`LoginFormPixels.kt`, `app/linkpoint/quest/xr/`,
pure Kotlin): the live form drawn into RGBA8 at the panel's
pixel size, top row first — the same convention as the native
placeholder, so the upload swizzles R↔B for a BGRA runtime
exactly like the copy does. The layout is the single source of
truth for the pixels and the hit test: `LoginFormLayout` owns
the eight field rects in panel fractions (five text fields,
two checkboxes, the LOG IN button), the rasterizer draws them,
and `fieldAt(u, v)` maps a click's UV to the field — the drawn
form and the clickable form can never drift. The palette is the
placeholder's (dark slate gradient, teal border) so the panel
keeps its look; the font is the shared 5×7 bitmap font, ported
verbatim from `xr_quad.cpp` kFont (A–Z, 0–9, space — anything
else renders as a space), so the two fonts never disagree. It
has no lowercase, so values render uppercased — the flat form
still shows the true case. The password is never drawn as text:
one filled square per character, so the pixel buffer contains
no password glyphs. Values longer than their box clip at the
box edge (no spill, no scroll); the status line clips to its
centred prefix. A focused field gets a 3 px teal ring; a hovered
field lightens its fill and gains a light outline — the hover
highlight step 3 noted the placeholder could not give. The
button reads LOG IN, or LOGGING IN (dimmed) while a login is in
flight; the status line is grey, red when it is an error.

**The native pixel path** (`xr_quad.cpp` / `xr_quad_jni.cpp`):
`acquire_fill_release_quad_image_with_pixels` is the same
acquire + wait + fill + release cycle with the caller's pixels
instead of the placeholder — the upload (`upload_quad_pixels`)
memcpys them into the staging buffer (swizzling when the
runtime picked BGRA) or generates the placeholder when no
pixels arrive. A buffer that is not exactly one frame is an
error at both layers (the Kotlin guard rejects it without a
native call; the upload checks again as the last line of
defence) — never a torn upload, never a read past the staging
buffer. The JNI takes the byte array (`GetByteArrayElements` +
`JNI_ABORT` — the pixels are read-only, so no copy back) and a
null array is an error, never a crash. The stub build answers
the same honest error as the placeholder entry. The Kotlin
side (`NativeXrQuad.acquireFilledImageWithPixels`,
`XrQuadBridge`, `JniXrQuadBridge`) mirrors the existing
placeholder path, including the loader-missing bridge and the
caller-bug guards (no swapchain, wrong-size buffer).

**The controller** (`VrPanel.kt`): `VrPanelController` takes
an optional `pixelsProvider` — the activity's per-frame form
pixels. When it returns pixels, the controller fills the image
with them; when it returns null (no snapshot yet) the
placeholder runs; when the pixel fill fails, the layer falls
back to the placeholder rather than blanking the panel for the
frame. Only when both fail is the frame counted
(`framesPanelFailed`) and the layer null. `QuadImageSource`
gains `acquireFilledImageWithPixels` with a default that
delegates to the placeholder fill, so sources that do not know
the pixel path keep working.

**The activity** (`QuestVrActivity.kt`): the flat form is
snapshotted into a volatile `LoginFormState` on the UI thread
— one shared `TextWatcher` on the five fields, checked-change
listeners on the two checkboxes, and the login state (logging
in, status text, status error) at every site that sets them.
The panel controller's provider (`formPixelsForFrame`, loop
thread) merges the live hover from the frame loop's latest
pointer state and renders the snapshot — cached while the
state is unchanged, so a static form costs no re-render (a
1024×512 RGBA frame is 2 MB of writes). The frame loop gains
an optional `onPanelClick` (`FrameLoop.kt`): when the sampler's
pointer fires a new click, the loop delivers it once (tracked
by click count, so a mirrored state never re-fires) and a
handler failure never fails the frame — it is counted and the
click is lost. The activity's handler maps the click's UV to
the field, updates the snapshot's focus at once (the next
frame's pixels show the ring), and on the UI thread focuses
the real EditText (asking for the system keyboard — the
on-device typing route, unverified), toggles the checkbox, or
logs in from the button. A click while a login is in flight is
ignored — the button is disabled then.

## Step 5 — the VR keyboard

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). Steps 1–4 gave the
wearer locomotion, a turning body, a laser + click, and the live
form's pixels — but typing still meant the system keyboard
(unverified on-device) or the flat form. This step is the
keyboard itself: tapping a text field on the login panel switches
the panel to a keyboard view, and DONE returns to the form.

**The mode, not a second panel** — the keyboard is a view of the
existing login panel, not a second quad layer: the same quad
swapchain, the same panel geometry, the same laser + trigger-click
pointer, the same pixels provider. A second quad panel would
need a second native quad swapchain (the native quad side owns
exactly one), so the mode switch is the design, not a shortcut:
the wearer types with the field's label and current value above
the keys, so the context the form gave is still there, one tap
away.

**The layout** (`VrKeyboardLayout`, `app/linkpoint/quest/xr/VrKeyboard.kt`,
pure Kotlin): ten columns, five key rows, in panel fractions —
the one definition the rasterizer draws and `keyAt` hit-tests,
the same discipline as the form. Row 0 is the digits; row 1
QWERTYUIOP; row 2 ASDFGHJKL + DEL; row 3 SHIFT + ZXCVBNM + "."
+ "-" (step 6 narrows SPACE to five columns for the SYM /
ABC page toggle); row 4 SPACE + SYM + "_" + "@" + DONE (two
columns). The value box above the keys shows the field's current
text — squares for the password, never the text.

**The state machine** (`VrKeyboard`, same file): SHIFT is
one-shot, the mobile-keyboard rule — it arms, the next letter
capitalises and clears it; digits, symbols, space, and backspace
neither use it nor clear it, so the wearer can arm shift, delete,
then type the capital; pressing SHIFT while armed disarms it.
A press becomes a `VrKeyboardEdit` — Char, Backspace, or Done —
and `applyKeyboardEdit` is the pure half of the application: a
character appends at the end, backspace drops the last character
(nothing on an empty field), DONE carries no text change.

**The rasterizer** (`renderKeyboardPixels`, same file): the
shared panel palette + 5×7 font with the form (the drawing
helpers now live in `PanelPixels.kt`, extracted from
`LoginFormPixels.kt` so the two rasterizers share one font, one
palette, one background — the form's render is unchanged by the
move, and the harness's form checks still pass). The title reads
"TYPE <field>" centred; the value box shows the value (or the
password squares, clipped at the box edge); the hovered key
lightens and outlines; the armed SHIFT key and DONE wear the
teal button fill. The font has no lowercase, so the value renders
uppercased — the flat form still shows the true case.

**Wiring** (`QuestVrActivity.kt`): `keyboardField` is the field
being typed, or null when the panel shows the form (volatile,
the same discipline as `formSnapshot` — the pixels provider
reads it on the loop thread). The provider renders keyboard
pixels while it is set, with its own unchanged-state cache, so
a static keyboard costs no re-render. `onPanelClick` routes the
click to the keys while the keyboard is up: a character or
backspace edits the focused field's real EditText on the UI
thread (the TextWatcher refreshes the snapshot, so the value
line follows; the cursor moves to the end — the keyboard edits
at the end of the field, it does not honour the flat form's
cursor), DONE closes the keyboard and returns to the form, and
a click on no key does nothing. A click on a text field in the
form view focuses it and opens the keyboard on the next frame.
The keyboard resets wherever the panel dies: Enter VR, login
success (the panel hides — the world is the UI then), and
session teardown — a re-enter never inherits a stale keyboard.

## Step 6 — the VR keyboard's full symbol set

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). Step 5 gave the
wearer a keyboard, but only the login charset: a password with
`!`, `?`, `#`, `$`, or any other mark still needed the flat form
— and worse, the four symbol keys it did have (".", "-", "_",
"@") drew blank labels, because the shared 5×7 font had no
punctuation glyphs at all. The keys worked; the wearer could not
see which was which. This step is the symbols page, and the font
it needs.

**The font** (`PanelPixels.kt`, `xr_quad.cpp` kFont — kept in
sync, as the file header requires): the 32 ASCII punctuation
marks join A–Z and 0–9, indices 37–68 in ASCII order, each a
7-row 5-bit glyph in the same style as the letters. Anything
else still maps to the space. The native placeholder's font
grows the same rows, so the two never disagree — the native
placeholder draws letters only today, but its `glyph_rows`
already answers punctuation, and the host quad test still
compiles and passes it. The form and the nameplates inherit the
glyphs for free: a status line that says "FACE LIVE." now draws
its dot, and a display name with an underscore draws it — the
harness's exact-count checks (password squares, empty boxes)
render states with no punctuation, so they are unaffected.

**The symbols page** (`VrKeyboardLayout`, same file): the
keyboard is two pages on one grid, and the bottom row is the
same on both — SPACE (five columns now, was six), the SYM /
ABC page toggle (col 5), "_" (col 6), "@" (col 7), DONE (two
columns) — so the toggle never moves. The letters page is step
5's, plus the toggle. The symbols page: row 0 `! " # $ % & ' ( ) *`;
row 1 `+ , - . / : ; < = >`; row 2 `? [ \ ] ^ \` { | }` + DEL;
row 3 `~` + the digits 1–9; row 4 the shared bottom row. That
is all 32 punctuation marks reachable across the two pages —
the symbols page adds exactly the 28 the letters page lacks —
and DEL sits at row 2 col 9 on both pages. 0 stays on the
letters page's digit row, one tap away: the symbols page's row
3 holds `~` plus nine digits, and ten digits do not fit in ten
slots beside it.

**The state machine** (`VrKeyboard`, same file): MODE is a
state-only press like SHIFT — it flips `symbols` and returns no
edit, so the activity's click path needs no new branch (a null
edit returns, and the next frame renders the other page,
because the state changed). Flipping pages neither uses nor
clears shift, the same rule as the symbols themselves: the
wearer can arm shift, flip to the symbols page for a mark, flip
back, and still type the capital. `reset()` returns to the
letters page as well as clearing shift, so a re-enter never
inherits a stale page.

**The rasterizer** (same file): it draws `keysFor(state.symbols)`
— the showing page, never a bare list — and the ABC toggle wears
the teal button fill while the symbols page is up, so the wearer
can see which page they are on at a glance. The activity passes
`keyboard.symbols` into the state and `keyAt` the page, so the
hit test and the pixels can never drift apart.

## Step 7 — mid-field editing: cursor keys, insert / delete at the cursor

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). Steps 5–6 gave the
wearer a keyboard that covered every printable ASCII character —
but only at the end of the field: a typo in the middle of a
password meant retyping the whole value, or reaching for the
flat form. This step is the cursor.

**The keys** (`VrKeyboardLayout`, same file): "<" and ">" join
the bottom row on both pages — SPACE narrows from five columns
to three (cols 0–2), the cursor keys take cols 3–4, and the
SYM / ABC toggle stays at col 5, "_" at 6, "@" at 7, DONE at
8–9 — so the toggle never moves and the bottom row is still the
same on both pages. "<" and ">" are ASCII punctuation, so the
shared 5×7 font already draws their labels; no font change
rides this step.

**The model** (`VrKeyboard`, `VrKeyboardEdit`, same file): two
new key kinds (CURSOR_LEFT / CURSOR_RIGHT) press to two new
edits of the same names. They neither use nor clear shift —
moving the caret is not typing — so an armed shift survives a
cursor move and still capitalises the next letter.
`applyKeyboardEdit` grows a cursor-aware form that returns a
`KeyboardEditResult` (the new text + the new cursor): a
character inserts at the cursor and the cursor steps past it,
backspace deletes the character before the cursor (nothing at
the start of the field), the cursor keys move the cursor one
step, clamped at the field's ends, and DONE still carries no
text change. A cursor outside the text clamps into it first.
The old end-of-field form stays as a delegating overload — a
character appends, backspace drops the last character, a cursor
move returns the text unchanged — so the step-5 checks keep
passing unchanged.

**The caret** (`renderKeyboardPixels`, same file): the keyboard
state carries the field's cursor, and the rasterizer draws a
vertical bar in the value colour at the cursor's slot — between
characters, or at the start / end — so the wearer always sees
where typing lands, even for an empty value. When the value is
longer than the box, the window follows the cursor: the window
starts at the cursor's slot when the cursor is past the last
visible slot, and at 0 otherwise — so typing at the end of a
long password scrolls the value with the caret instead of
hiding it past the box edge. The password still draws squares,
never glyphs, with the caret between the squares.

**Wiring** (`QuestVrActivity.kt`, `LoginFormPixels.kt`): the
form snapshot carries each text field's caret
(`LoginFormState.cursors`, read from the EditTexts'
selectionStart on the UI thread — a field with no selection
reads as the end of its text), and the pixels provider passes
the keyboard field's cursor into the keyboard state, so the
caret the panel draws is the flat field's caret. `onPanelClick`
applies the edit at the field's live cursor on the UI thread
and sets the selection to the result's cursor — a flat-form
selection collapses to its start before the edit applies (the
VR keyboard never creates a selection, so that only fires for
one the flat form left behind). The keyboard state machine
itself owns no cursor — the EditText does — so `reset()` is
unchanged.

## What a click does (honestly, after step 7)

A click on a text field focuses it and opens the VR keyboard;
a click on a key types it (or deletes, or moves the cursor, or
closes the keyboard on DONE, or flips the keyboard's page on
SYM / ABC); a click on a checkbox toggles it; a click on LOG IN
logs in. The panel shows the keyboard while typing, so the
wearer types what they see — the layout the rasterizer draws
is the layout the hit test uses, and the caret in the value box
is the field's caret. Every printable ASCII character is now a
key on one page or the other, and every one of them inserts at
the cursor, so no character and no edit needs the flat form
anymore.

## What does NOT ride this path

- **Calibration is not here.** The avatar root is still the
  LOCAL origin (docs/M3-SAMPLING.md) — the pose's yaw is
  relative to the play-space origin, not calibrated to the
  wearer's body. The snap-turn offset adds to that yaw; it does
  not re-base it.

## Honest gaps (owed, not hidden)

- **Thumbstick axis signs are the OpenXR convention, not a
  measured fact.** +Y forward / +X right is what the spec's
  Touch profile says; a real Quest confirms it (or flips it in
  one place: `TouchLocomotion.step`).
- **The jump latch length is a guess at the sim's behaviour.**
  A 1.2 s UP_POS hold guarantees the press reaches an
  AgentUpdate; whether a held UP_POS re-jumps on landing is a
  first-run-on-grid tuning item, and the latch is the knob.
- **The local turn pivots on the head, the grid turn on the
  position.** The wearer's feet swing a few centimetres around
  the head's vertical line on a snap turn, where the grid
  avatar turns in place about its position. Standing still the
  head is nearly above the pelvis, so the swing is small; a
  lean makes it bigger. Turning the local body about the pelvis
  instead would break the head anchor (the mesh head would no
  longer land on the tracked head) — the head is the tracked
  truth, so the head wins.
- **Nothing here has seen a live signal.** The actions, the
  bindings, the suggestion fallback, and the per-frame reads
  are host-verified against the stock loader (which has no
  runtime) — the real Touch profile on a Quest is the first
  run that proves any of it. UNVERIFIED-ON-DEVICE until a real
  Quest runs it.
- **The aim pose's -Z forward is the OpenXR convention, not a
  measured fact.** The spec says the aim pose looks down -Z;
  a real Quest confirms the laser leaves the controller the
  way the ray says (or flips it in one place:
  `panelRayHit`).
- **The trigger thresholds (0.75 press / 0.25 release) are a
  guess at the trigger's travel.** A real Quest confirms a
  full squeeze crosses 0.75 and a relaxed finger falls under
  0.25; the constants are the knob.
- **The form's font is uppercase-only.** The shared 5×7 font
  has no lowercase, so the panel shows "JOE RESIDENT" where
  the flat form shows "Joe Resident". The values are the same;
  the case is the panel's. A lowercase font is a follow-up,
  not this step.
- **The panel re-renders on every form change, and the native
  upload is 2 MB per frame either way.** The placeholder
  already uploaded a full frame per rendered frame; the live
  pixels cost the same upload plus a Kotlin render that the
  unchanged-state cache skips. While the wearer points, the
  hover moves every frame and the render runs every frame —
  the cost is the same order as the fill it replaces.
- **The system keyboard is unverified.** Clicking a field
  focuses the real EditText and asks for the keyboard; whether
  Meta's VR keyboard appears, and whether it types into the
  field, is a first-run-on-hardware item. The VR keyboard
  (step 5) is the in-VR typing route that does not need it.
- **The keyboard covers every printable ASCII character and
  edits at the cursor.** Letters, digits, space, and all 32
  punctuation marks are keys on one page or the other; 0 lives
  on the letters page only (the symbols page's row 3 holds `~`
  plus the digits 1–9). A password with any symbol types in VR
  now, and a typo in the middle of a value is fixed in VR too —
  the "<" / ">" keys move the caret and characters insert there.
  A flat-form selection still collapses to its start before a
  VR edit applies (the VR keyboard never creates a selection).
- **A long key label can spill past its key at very small panel
  sizes.** "SHIFT" fits the real 1024×512 panel; at a 256-wide
  render it is wider than its key. The real panel is the size
  that matters; the spill is cosmetic, never a crash.

## Verification — step 7 (host — no runtime, no headset)

- ProbeHarness section 49 (17 checks): the "<" / ">" cursor
  keys sit on the bottom row of both pages (SPACE narrows to
  three columns, the toggle stays at col 5); `keyAt` hits each
  cursor key's centre on both pages; the cursor keys press to
  CursorLeft / CursorRight edits; the cursor keys neither use
  nor clear shift (an armed shift still capitalises the next
  letter after a move); a character inserts at the cursor
  mid-field, at the start, and at the end; backspace deletes
  the character before the cursor and is a no-op at the start
  of the field; cursor moves step one and clamp at the ends
  with the text unchanged; a cursor outside the text clamps
  into it first; DONE carries no text change at a cursor; the
  end-of-field overload still appends and drops the last, and
  cursor moves change nothing through it; `cursorOf` reads the
  snapshot cursor, defaults to the end, and clamps; the caret
  draws at the cursor in the value box (start, middle, end);
  the caret draws for an empty value; the caret draws between
  the password squares; a long value windows to the caret at
  the end; a long value with the cursor at the start keeps the
  caret at the start; a cursor outside the value clamps in the
  render. Two existing checks moved with the layout: the
  section-39 SPACE width ("SPACE is wide", five columns → three)
  and the section-48 bottom-row check (five keys → seven, same
  rects on both pages); the password-squares check now renders
  with the cursor at the end (72 squares + the 63-pixel caret).
- Harness total: 870 checks (was 853). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 23/23 + 25/25, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 19/19 + 20/20, filament
  13/13 + 19/19, quad 36/36 + 37/37, face 18/18 + 19/19.
- One fix between verify runs: the harness's new `cursorOf`
  check failed to compile — the extension needs an explicit
  import in ProbeHarness.kt (the activity already had it); no
  source change. The full verify then passed on its first
  complete pass.

## Verification — step 6 (host — no runtime, no headset)

- ProbeHarness section 48 (22 checks): the 32 punctuation
  glyphs are all non-blank and distinct; unknown characters
  still map to the blank space; the letter and digit glyphs are
  unchanged by the new rows; the symbols layout rects are inside
  the panel and do not overlap; `keyAt` hits each symbol key's
  centre and misses the gaps / title / value box / status /
  edges / a NaN UV on the symbols page; every ASCII punctuation
  mark has a key on one page or the other; the symbols page adds
  exactly the 28 marks the letters page lacks (including "~");
  the symbols page carries digits 1–9 and 0 stays on the letters
  page; the bottom row is the same on both pages except the
  toggle label; MODE flips the page and back and is a state-only
  press; shift survives a page flip and a symbol press, then
  capitalises; `reset()` returns to the letters page and clears
  shift; symbol chars press through unchanged with shift armed;
  the "!" label draws inside its key; the "." key label draws
  now, not a blank key; the "@" label draws on both pages; the
  ABC toggle wears the teal fill on the symbols page and SYM
  does not on the letters page; the symbols render keeps the
  border, the title, and the value; the symbols render at a small
  size keeps the border and the title; the same rect is SHIFT on
  the letters page and "~" on the symbols page; DONE closes the
  keyboard from the symbols page too.
- Harness total: 853 checks (was 831). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 23/23 + 25/25, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 19/19 + 20/20, filament
  13/13 + 19/19, quad 36/36 + 37/37, face 18/18 + 19/19.
- The full verify passed on its first complete pass; no fixes
  between verify runs this run.

## Verification — step 5 (host — no runtime, no headset)

- ProbeHarness section 39 (21 checks): the layout rects are
  inside the panel and do not overlap; `keyAt` hits each key's
  centre and misses the gaps / title / value box / status /
  edges / a NaN UV; the rows are in order (digits above letters
  above the bottom row); shift is one-shot (the next letter
  capitalises, then shift clears); shift does not change digits
  or symbols; shift toggles off on a second press, and space
  and backspace do not clear it; backspace removes the last
  character and is empty on an empty field; DONE returns the
  Done edit and applies no text change; char edits append at
  the end; a char key with no character is no edit; `valueOf`
  reads each text field and nothing for the rest; the render
  returns width × height × 4 RGBA bytes at any size; the corner
  is the accent border and the gradient matches the
  placeholder's; the title draws TYPE USERNAME centred; the
  value line draws the username text; the password value draws
  squares, never glyphs (exactly two 6×6 squares for a
  two-character password); the hover lightens the hovered key;
  the armed SHIFT key wears the teal fill, disarmed it does
  not; the DONE key wears the teal fill and SPACE is wide; a
  small render keeps the border and the title.
- Harness total: 683 checks (was 662). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  13/13 + 19/19, quad 36/36 + 37/37.
- One fix between verify runs: the first run failed to compile
  — `VrKeyboardKey` was not imported in the harness (the other
  keyboard types were); the import was added, no source change.
  The shared-helper extraction (PanelPixels.kt) changed no
  form behaviour: the section-38 form checks pass unaltered.

## Verification — step 4 (host — no runtime, no headset)

- ProbeHarness section 38 (20 checks): the layout rects are
  inside the panel and do not overlap; `fieldAt` hits each
  field's centre and misses the gaps / title / edges / a NaN
  UV; the render returns width × height × 4 RGBA bytes at any
  size; the corner is the accent border and the gradient
  matches the placeholder's; the title draws LINKPOINT centred;
  the labels draw next to their boxes; the username value draws
  and lower case renders uppercased; the password renders as
  filled squares, never glyphs; the focus ring is teal around
  the focused field only; the hover lightens the hovered field
  and outlines it; the checkbox check draws inside the box when
  checked; the button is teal with dark text, dimmed while
  logging in; the status draws when set and nothing when empty;
  the status error is red, info is grey; the value clips at the
  box edge, never spills; the controller uses supplied pixels
  and falls back to the placeholder (wrong-size pixels, no
  provider, both paths failing); the native quad rejects a
  wrong-size pixel buffer without a native call; the frame loop
  delivers a panel click to the handler once (and never
  repeats a held trigger); a small render keeps the border and
  the title.
- Harness total: 662 checks (was 642). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  13/13 + 19/19, quad 36/36 + 37/37 (was 34/34 + 35/35).
- One fix between verify runs: the first run failed one check —
  the password-square check expected the squares at x + 8, but
  the renderer's padding is width-proportional (16 px at 1024
  wide — it scaled by width through `pxScale`, which reads
  misleadingly). The renderer now computes the padding
  explicitly as 8 px at 1024 wide, and the check's x + 8 is
  right; no check change.

## Verification — step 3 (host — no runtime, no headset)

- ProbeHarness section 37 (20 checks): the ray hits the panel
  centre (u = v = 0.5, 1.2 m); the four edges map to the UV
  edges (left u = 0, right u = 1, top v = 0, bottom v = 1); a
  ray past the edge, parallel to the panel, away from it, or
  from behind it misses; an invalid aim is no hover and no
  laser; a trigger press while hovering fires exactly one click
  with the hover UV and the right hand; a held trigger never
  repeats; release re-arms the next press; a press while not
  hovering fires nothing; a press that starts off-panel fires
  nothing when it lands on-panel; the nearer hand wins, a tie
  goes right; the laser ends at the hit while hovering and at
  3 m off-panel; the laser plan aims the cube along the beam
  (centre, length, thickness, +X along the ray) and rejects a
  degenerate beam; the sampler steps the pointer only while the
  panel is up; the frame loop mirrors the sampler's state (hover
  u = 0.72, v = 0.5); reset clears the clicks and the trigger
  state.
- Harness total: 642 checks (was 622). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  13/13 + 19/19, quad 34/34 + 35/35.
- One fix between verify runs: the first run failed one check —
  my "press while not hovering" expectation was wrong (the left
  controller at the origin hovered the panel, so hovering was
  true — the pointer was correct; the check now points both
  hands off-panel). No source change.

## Verification — step 2 (host — no runtime, no headset)

- ProbeHarness section 36 (14 checks): zero yaw is identity
  for a point and for a rotation; +30° rotates +X toward +Y
  and −30° toward −Y; the pivot point itself does not move;
  the turn rotation composes on the outside (`yawOf` adds the
  offset, wrapped); the turned anchor + turned head rotation
  keep the mesh head pinned to the tracked head; the pelvis
  moves with the body (a leaned pose proves it); the draw plan
  turns a READY attachment's world position about the head
  pivot and pre-multiplies its rotation; zero yaw leaves the
  plan unchanged; no pivot turns nothing; a proxy limb keeps
  its distance from the head line while its angle and rotation
  gain the offset; the locomotion intent's snap-turn offset
  turns the local avatar and keeps the head pinned; 180°
  flips the facing.
- Harness total: 622 checks (was 608). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  13/13 + 19/19, quad 34/34 + 35/35.

## Verification — step 1 (host — no runtime, no headset)

- ProbeHarness section 35 (19 checks): the old 371-field wire
  is malformed; a garbage tail number / button mask is
  malformed; centred sticks send no flags; the dead zone
  swallows small deflections; forward / back / strafe map to
  the AT and LEFT flags; full deflection runs (FAST_AT /
  FAST_LEFT, diagonal sets both); snap turn right steps −30°
  once per arm (held stick does not repeat, re-arm + cooldown
  gates the second step); snap turn left steps +30°; the
  cooldown paces repeated steps; B toggles flying on and off
  (a held B does not re-toggle); right-stick Y flies up / down
  only while flying; A latches the jump for 1.2 s, then expires;
  X / Y / menu are reported but unbound; the freshness window
  matches the pose rule; the yaw offset turns the posed body
  (+30° body, −30° head-relative); the region connect sends
  posed updates carrying the move flags + the yaw offset
  (`agentUpdatesWithMovement ≥ 1`); a stale intent sends zero
  flags but keeps the yaw offset; the frame loop mirrors the
  sampler's intent (AT_POS + FAST_AT at full deflection).
- Harness total: 608 checks (was 589). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  13/13 + 19/19, quad 34/34 + 35/35.
