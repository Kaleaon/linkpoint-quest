# M3 capture seams at session attach (landed Dec 4, 2026)

The first M3 capture chunk: the attach instance now enables the
capture extensions the runtime offers, reads each one's
system-properties support flag, and resolves the three-state
tracking capabilities — so the shell knows, before any frame
runs, which capture sources are live. Nothing here has seen a
live signal yet: per-frame sampling (action sets, hand trackers,
eye-gaze + body spaces feeding the solver) is the next chunk.
Everything remains UNVERIFIED-ON-DEVICE until a real Quest runs it.

## What the attach does now

1. **Extension selection (native, `xr_session.cpp`).**
   `xrEnumerateInstanceExtensionProperties` runs once; the
   enabled list is `XR_KHR_vulkan_enable2` plus the capture
   extensions the runtime enumerated, in pinned order — eye gaze
   (`XR_EXT_eye_gaze_interaction`), hand tracking
   (`XR_EXT_hand_tracking`), body tracking
   (`XR_FB_body_tracking`). The selection rule is a pure function
   (`select_capture_extensions`, `xr_session.h`) — only enumerated
   extensions are enabled, duplicates collapse, unknown extensions
   are ignored — and the host test unit-checks it in both builds.
   A missing capture extension never fails the attach: it simply
   is not in the enabled list.
2. **Support flags (native).** After `xrGetSystem`, the attach
   reads `XrSystemProperties` with the property structs chained
   only for the enabled extensions —
   `XrSystemEyeGazeInteractionPropertiesEXT.supportsEyeGazeInteraction`,
   `XrSystemHandTrackingPropertiesEXT.supportsHandTracking`,
   `XrSystemBodyTrackingPropertiesFB.supportsBodyTracking`. The
   query is best-effort like the system name: if it fails, the
   capture facts stay unreported (`capture_known` false) and the
   attach still proceeds — the session is about rendering; capture
   is best-effort.
3. **Wire (JNI).** `nativeAttachRaw()` grew `String[7]` →
   `String[13]`: the six capture flags (enabled + supported per
   source) as `"1"` / `"0"` / `""`. `""` is unknown — the Kotlin
   parser (`parseNativeAttach`) reads anything but `"1"` / `"0"`
   as null, never as a guessed boolean. An old 7-field array
   degrades to loader-missing, never a partial answer.
4. **Resolution (Kotlin, `quest/xr/CaptureCapabilities.kt`).**
   `resolveTrackingCapabilities(model, attachFacts, permissions)`
   runs the core `resolveCapability` helper per source:
   - Eye tracking: hardware gate is Quest Pro only (the M1 table);
     extension fact is the attach's enabled + supported pair.
   - Hand tracking: hardware gate is any known Quest model;
     extension `XR_EXT_hand_tracking`.
   - Body tracking: hardware gate is any known Quest model —
     Meta's body-tracking doc says `XR_FB_body_tracking`
     reconstructs the body from headset + hands/controllers, so it
     "works on these older headsets as well" (Quest 2 included);
     the runtime's `supportsBodyTracking` flag is the final truth.
   - Controllers: ABSENT-unknown here — Touch presence is a
     runtime interaction-profile fact, probed when the action sets
     are created (the sampling chunk), not at attach.
   Permissions come from the activity, read live at attach time
   (`CapturePermissions`: eye / hand / body). The core helper
   gained an optional `extensionAbsentDetail` so the resolver can
   say precisely why an extension fact is absent — "was not
   enumerated" vs "offered but the runtime reports unsupported"
   vs "the attach reported no capture facts" — instead of one
   shared wording for three different situations.
5. **Session + activity.** `QuestVrSession` resolves
   `captureCapabilities` on a successful attach (from the probe
   report's headset model + attach facts + permissions) and
   clears them on `reset`; a failed attach leaves the previous
   capabilities untouched (NONE on the first run). The activity
   passes the permission reader, shows the capabilities in the
   probe panel once attached (never the pre-attach NONE), and the
   manifest declares the hand + body permissions/features:
   `com.oculus.permission.HAND_TRACKING` +
   `oculus.software.handtracking`, `com.oculus.permission.BODY_TRACKING`
   +
   `com.oculus.software.body_tracking` (Meta's Movement
   body-tracking doc gives those two lines verbatim, and says the
   body permission is install-time — granted automatically once
   declared; the resolver still asks the OS rather than assuming).
   Meta's own docs spell the hand feature two ways (Unity setup:
   `oculus.software.handtracking`; Qt quick-start:
   `oculus.software.hand-tracking`); the Unity spelling is used.
   The feature declarations are advisory (`required=false`) — a
   wrong spelling would only be ignored by the installer, and the
   permissions are the functional part.

## Verification

`hidden_files/verify.sh` — ProbeHarness section 23 (model tables,
resolution cases incl. Quest 2 body tracking, permission-denied,
enumerated-but-unsupported, no-facts, unknown model, the detail
override, the 13-field parser incl. the old-7-field degrade, and
the session wiring: attach resolves, failed/unwired attach leaves
NONE, reset clears) + the host session test (selection-rule unit
checks + a failed attach reports no capture facts, stub + real)
+ android compile clean + NDK compile clean (real + stub). The
enablement + system-properties query only run on a live runtime,
so no host build can exercise them — the selection rule is what
this VM can prove, and the doc says so.

## Honest gaps (the next chunk)

- **Per-frame sampling is NOT here.** No action sets, no hand
  trackers, no eye-gaze / body spaces, no solver feed, no
  One-Euro filtering (that lands with the first live signal).
  The capabilities say what *could* be captured; nothing has
  been captured.
- **Controllers stay unknown** until the action-set chunk probes
  the Touch interaction profile.
- **The OS permission prompt flow** (asking the user in Settings
  / on first use) and the **in-viewer toggles** are later M3
  items; the manifest + permission reads are the groundwork.
- **Manifest feature spellings** are taken from Meta's docs
  (see above), not verified against a device install.
