# M6, step 67 — the member-to-profile jump, from VR (Dec 7, 2026)

Remote: 4011d0a2c42d2f0a85d8418a978f3075a0aaa275 (tree 61556d490a919714497edebcc6984956998be4a6, parent 115c1444cba63a164afe2257dada7b27ab1e4f44).

The member detail names a member and stops. This step
adds the jump: a PROFILE button on the detail opens
that member's profile — the step-46 profile view, so the
wearer gets OFFER TELEPORT, MUTE and PAY for the member
from their detail, and BACK on the profile returns to
the member underneath it. Still UNVERIFIED-ON-DEVICE:
first run on a Quest.

## Where the profile lives

No new wire, no new model, no new view: the profile
view is step 46's (`VrProfile` + `VrProfilePanel`,
`AvatarPropertiesRequest` Low 169 /
`AvatarProperties` Low 171, the region connect's
`requestProfile` / `onProfile`), and the member's id
is the detail's own row id. The step is a jump, not a
second profile: `openProfile` takes the member id, the
profile cache answers from the same store the IM
thread's PROFILE button reads, and the same request
goes out when the member has no cached profile. No
SEAM entry is owed — no trunk file changed, no new
wire.

## The button

PROFILE is full width in the composer band between the
five detail lines (ending y 300) and BACK (starting y
392): `PanelRect(0.0469f, 0.625f, 0.9062f, 0.1016f)` —
the MEMBERS button's shape on the membership detail, on
the profile view's own composer-row band. It draws
teal, with the hover fill + outline, only while a
member stands: a button for nobody opens nothing, and
the provider falls back to the list when the member
leaves the store under the view anyway. `hitAt` checks
PROFILE before BACK — the rects do not overlap, so the
order is only a guard.

## The layering

The profile branch sat below the members branch in both
the pixel provider and the click dispatch (it was added
at step 46, over the IM thread only), so a profile
opened from a member detail would never have shown —
the members view wins every frame it is open. This
step moves the profile branch above the members branch
in both places, so the profile sits over the members
view like over the IM thread, and over the membership
view, the group view and the friends view with it. The
move is safe because no view above the profile can open
while the profile is open — clicks go to the profile
branch first — and no view below it can open a profile
except the IM thread and the member detail, the two
openers. BACK on the profile closes it and the opener
stands underneath: the IM thread, or the member detail.
A leave landing while the profile is open closes the
members view underneath (the step-66 leave handler);
BACK then returns to the membership detail, never a
dead view — leaving a group does not invalidate a
resident's profile, so the profile itself stays open.

## The dispatch

The member-detail click branch gains the PROFILE hit:
the id comes from the listed join — the live store plus
the live names, the pixels provider's own source — not
the stored id alone, so a member who left the store
under the view falls back to the list instead of
opening a stale profile. The open member's id is the
profile's peer id: the profile view's OFFER TELEPORT,
MUTE and PAY all act on it, exactly as from an IM
thread. The members view stays open underneath the
profile, like the membership view stays open under the
notices and members views; the fresh-login clear drops
the profile with the rest.

## What this step does not do

- No GroupMemberData capability path — the base's
  large-group LLSD POST. A group over 255 members
  still reads as the reply's first 255, the title
  naming the total.
- No member actions — no kick, no role change, no
  invite from the list. The view is still a read,
  plus the profile's own answers.
- No change to the profile view itself — it does not
  know, or need to know, which view opened it.
- No Layer 2 — a member's pose stream is a separate
  surface; the profile shows who they are, not how
  they move.

## Verification

Host-verified by ProbeHarness section 121 (3 checks,
harness 1883 total): the detail hit test (PROFILE at
the composer band's centre, BACK below it, null in the
two gaps around the button, on the detail lines, on
the title, and for a non-finite UV), the render (the
PROFILE button teal while a member stands, never
without one, never on the list view), and the hover
(the hover fill on PROFILE, BACK's own teal below it).
The branch reorder is compile-verified by the Android
kotlinc phase — the harness covers no activity wiring.
Still owed: first run on a Quest.
