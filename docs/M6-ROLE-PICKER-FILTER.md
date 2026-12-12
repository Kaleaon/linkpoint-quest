# M6 step 257 — filter the role pickers by their displayed rows

Landed Dec 11, 2026. Remote:
cac411247cba4af6e47d7082a51c65a9402ffed2.

## Why this step

Survey first: no remaining detail view fits the
page-and-filter shape cleanly — the friend /
group-invite / lure / request / notice / role /
profile / object details already page and filter
a body (their headers clip, but a second band
would double-page), the membership detail's free
band is filled by TITLE / NOTICES / MEMBERS /
ROLES, and the group powers views and
script-question pick stay passed over (filtering
could hide a granted bit). The role pickers —
a member's assign picker (step 72) and an
invite's starting-role picker (step 152) — paged
nine rows a page with no filter, so finding one
role in a long list meant paging through all of
it: the members list's gap (step 220) one view
over, with the FILTER band already free on both
pickers (INVITE never drew there). This step
gives both pickers the members list's filter
shape over their displayed rows. No wire, no
re-ask of the grid; assigning, inviting, PREV /
NEXT and BACK are untouched.

## What landed

- Model in `VrGroupMembersPanel.kt`:
  `rolePickerFilter` / `RolePickerFilterTap` /
  `rolePickerFilterTap` / `rolePickerFilterApply`
  / `rolePickerFilterStatus`, cap 63. Blank is
  the identity, order untouched; otherwise
  trimmed, case-insensitive substring of each
  displayed haystack alone, never concatenated:
  the name, the title, the "(count)" the row
  shows, and — only while the role stands in the
  assign picker's assigned set — "(IN ROLE)", so
  "in role" narrows to the roles this login
  assigned. The description and the powers are
  detail-only, never row text, so neither is a
  haystack; the role id never is either. A role
  arriving under a standing query is narrowed
  the same way.
- Geometry: FILTER draws at the members list's
  own rect, the left half of the band between
  the rows and the footer, so the hand finds it
  in one place on the list and both pickers; the
  band's right half stays empty (no invite on a
  picker). Lit while a query stands. The title
  counts matches against the listed roles —
  "(m/listed)", plus "OF total" while the list
  is partial — then the page. NO MATCHES only
  while a query stands over a landed list; a
  landed-empty list unfiltered keeps NO ROLES
  YET, and LOADING... outranks both while the
  reply is out.
- Panel: `rolesFilterQuery` + `rolesMatchedCount`
  state, picker-only. Matches drive the picker
  pages and PREV/NEXT bounds; row taps and NEXT
  resolve against the filtered page.
- Keyboard: `ROLE_PICKER_FILTER` zero-rect,
  label FILTER, 63 cap, distinct from
  GROUP_MEMBERS_FILTER (step 220) and
  GROUP_ROLES_FILTER (step 222). Second FILTER
  tap or blank DONE clears + page reset; status
  FILTER "q": N OF M against the listed roles.
  Page clamp written back in the pixels provider
  for both pickers.
- Clear semantics: one query for one open picker
  (the pickers never stand together) — STANDS
  across the keyboard round-trip, picker paging,
  a role reply landing and a failed assign /
  invite send (the picker stays open for the
  retry), and CLEARS on picker BACK, a fresh
  picker open of either kind (the same picker
  starts whole), an invite sent or refused, the
  member or group leaving under it (incl. eject
  success via the pixels provider's fallback),
  the list's BACK, a fresh list open, chat-panel
  close incl. Exit VR and fresh login — the last
  four through clearGroupInvite, which every
  members-view close already calls — so a query
  typed on one picker never narrows another's
  roles. All rolesAssignOpen /
  groupInviteRolePending / groupMembersOpen /
  membersGroupId / membersMemberId assignment
  sites were surveyed.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 311 (10 checks, harness 3846
total; no older check re-pinned): matching
(blank identity, trimmed case-insensitive, order
kept, id and description never haystacks);
"(IN ROLE)" matches only assigned roles, never
across a haystack boundary; tap toggle + DONE
apply (trimmed, blank-clears, 63 cap, status
words); title counts matches against listed,
then the grid total, then the page; FILTER band
is the list rect, no hit collisions;
ROLE_PICKER_FILTER zero-rect, distinct from
GROUP_MEMBERS_FILTER and GROUP_ROLES_FILTER;
filtered roles page the matches, order unchanged;
NO MATCHES distinct from empty, match and
loading; FILTER lit under a query on both
pickers; assigned mark renders only on assigned
rows under a query.
verify.sh exit 0, "M2 verify OK" (~20 min) on
run 3, all ten PASS, warnings pre-existing
(run 1 section 311 PASS, one unrelated connect
flake; run 2 harness fully PASS, killed by
SIGTERM during the android compile stage).
Gate OK, remote tree == local tree
(1743b83a684e145205def7d9af77551eac5ffb24),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
