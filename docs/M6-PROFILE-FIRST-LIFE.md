# M6, step 97 — the first-life picture (Dec 7, 2026)

Landed Dec 7, 2026 (remote
21bab8c2707936bb406a6b3a94ac67574fb524f9). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The profile picture step (step 96,
docs/M6-PROFILE-PICTURE.md) put the resident's face on
the profile view and left the first-life picture as a
later chunk: stock viewers show it on a separate tab, and
this box was the profile picture. VR could read a
resident's about text, born-on date, partner and URL, and
see their profile picture — but never their first-life
face or words, the half of a profile that says who they
are outside the grid. This step closes the gap: the 1ST
LIFE toggle in the title row flips the same panel to the
first-life tab, the box carrying the first-life picture
and the ABOUT block the first-life about text.

## What landed

- The pure-Kotlin `profilePictureIdFor`
  (`app/linkpoint/quest/xr/VrProfilePicture.kt`): the asset
  id the picture box shows — the first-life picture
  (`flImageId`) while the first-life tab is showing, the
  profile picture (`imageId`) otherwise; null when there
  is no record, or when the tab's id is the zero UUID, so
  a resident with no picture on that tab reads "NO
  PICTURE" there, never a fetch. The cache is keyed by
  asset id, so the two tabs' pictures never collide and a
  re-baked picture is a new id either way.
- `profileFirstLifeVisible` — the toggle shows exactly
  while a record stands. Loading and failed never show
  it: the request in flight is the record the tab would
  read, and a failed first request owns the rows' area
  until one lands.
- The 1ST LIFE toggle (`ProfilePanelLayout.firstLifeButton`):
  the top-left button in the title row, 192×32 px at the
  default panel size (x 48..240, y 16..48) — left of the
  centred "PROFILE" title (7 chars at title type, 168 px
  wide, x 428..596) and far left of the picture box
  (x 824..976), so it covers nothing the view already
  draws. Lit while the first-life tab shows, plain teal
  on the profile tab. `ProfilePanelHit.FirstLife` flips
  the tab on the tap, back on the next one; the hit test
  carries the same record rule the renderer draws on, so
  a tap in the title row's left button without a record
  is no hit.
- The ABOUT block follows the tab: the label reads
  "1ST LIFE:" and the lines are the first-life about text
  (wrapped, capped at four lines, the same wrap and the
  same full width below the picture box) while the tab
  shows; a blank first-life about reads "1ST LIFE: -"
  on the label row and draws no lines below it. The NAME
  / BORN / PARTNER / URL rows never change with the tab —
  they identify the resident either way.
- The picture box follows the tab too: the "NO PICTURE"
  rule reads the tab's id, so a resident with a profile
  picture but no first-life picture reads "NO PICTURE"
  on the first-life tab instead of "LOADING" forever —
  the step-96 rule read `imageId` only, which was the
  tab's id only on the profile tab. A failed fetch still
  reads "NO PICTURE", and a fetch in flight still reads
  "LOADING", on either tab.
- The edit halves hide while the first-life tab shows:
  EDIT ABOUT / EDIT URL rewrite the profile about and
  URL, never the first-life text, so a first-life tab
  must not offer them — the band is empty there, and a
  tap in it is silence (the activity guards the dispatch
  on the same tab the renderer draws on). RETRY and
  REFRESH are untouched by the tab: they re-ask the
  record, and the record is the same on either tab.
- The activity wiring (`QuestVrActivity.kt`): the
  `profileShowFirstLife` flag, read by the pixels
  provider and written by the click dispatch; the fetch
  tick rides the same `TextureFetcher` through the
  tab's id (`profilePictureIdFor`), so the first-life
  picture fetches over GetTexture the baked-texture way
  and lands on the panel the frame it decodes — and
  `refreshProfile` clears the failure for the first-life
  id too, so a re-ask retries it. The flag resets
  whenever the profile closes (BACK, the chat panel
  closing, a fresh login) and whenever a profile opens,
  so a reopened profile always opens on the profile tab.

## What is NOT here

- Editing the first-life text from VR landed as step 98
  (docs/M6-OWN-PROFILE-FIRST-LIFE.md): EDIT 1ST LIFE full
  width in the edit band on our own first-life tab, the
  same AvatarPropertiesUpdate carrying the whole record
  back with only the first-life about new.
- Editing the first-life picture landed as step 100
  (docs/M6-OWN-PROFILE-FIRST-LIFE-PICTURE.md): tap the
  picture box on our own first-life tab, the texture
  picker opens at the Textures folder, and a texture row
  pictures that texture through the same
  AvatarPropertiesUpdate carrying the whole record back
  with only the first-life picture new.
- The publish flags landed as step 99
  (docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md): the PUBLISH /
  MATURE toggles flanking BACK on our own profile's
  BACK row, on both tabs.
- No trunk file changed, so no SEAM entry is owed. The
  fetch is the trunk's `TextureFetcher` over GetTexture
  — the baked-texture path (M3,
  docs/M3-BAKED-TEXTURES.md), the same shape as the
  profile picture (step 96), with a different asset id —
  and the picture is the full-resolution decode, never
  the predictive preview mip: the box is 152 px, and
  the fetcher's 512 px cap already bounds the decode.

## Verification

Host-verified by ProbeHarness section 151 (9 checks,
harness 2189 total): the toggle geometry (192×32 at
x 48, y 16, clear of the title at x 428 and the picture
box at x 824, its bottom clear of the ABOUT label row);
the visibility rule; the picture-id selection (the
profile id on the profile tab, the first-life id on the
first-life tab, null for a zero id on either tab and for
no record); the hit test (the toggle flips only while
it shows, the title area is no hit); the render (the
first-life tab shows the first-life about and the
profile tab the profile about — a blank first-life about
leaves the ABOUT area empty while the profile about
fills it; the first-life picture blits into the box;
a zero first-life id reads NO PICTURE where a fetch in
flight reads LOADING; the edit halves fill the band on
the profile tab and leave it bare on the first-life
tab; the toggle is lit on the first-life tab, plain on
the profile tab, and absent while the profile loads).
Still owed: first run on a Quest.
