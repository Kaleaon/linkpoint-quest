# Bug reporting — Quest gap (Dec 18, 2026)

Status: **no posting path exists in this shell yet.** Code search
(Dec 18, 2026) found no diagnostics reporter, no collector
endpoint, and no bug-report queue in `Kaleaon/linkpoint-quest`;
crash handling is native/XR session code only. Nothing posts, so
Quest crashes are invisible to the collector today. This doc pins
the exact gap and the target shape; it does not claim delivery.

## Target (mirror Android, do not invent a new scheme)

- Endpoint: `https://bug-report-endpoint.kalaeon.workers.dev/report`
  (the live collector Worker Android ships against; the old
  Vercel ingest URL is dead — do not use it).
- Auth: `Authorization: Bearer <key>`, key injected at build time
  via `BUG_REPORT_KEY` env/property/.env into `BuildConfig`
  (Android `app/build.gradle.kts` pattern). **Never hardcode or
  commit the key value.** Send the key only to the default
  endpoint, never to a user-overridden one.
- Capture: uncaught-exception handler + `ApplicationExitInfo`
  (REASON_CRASH / CRASH_NATIVE / ANR / LOW_MEMORY) on next launch,
  redacted before persist/upload, disk queue with bounded count/
  bytes, schema-v1 JSON payload (Android `BugReportModels.kt`).
- Persisted breadcrumbs + session context (incl. current screen)
  attached to exit-info reports, gated to the exit's time window
  (Android `PersistedSessionContext`, Dec 18, 2026).
- Native fingerprint seeds on the tombstone head (signal, fault
  class, top frames), never title alone (Android Dec 18, 2026).

## Why not implemented in the Dec 18 pass

Quest has no diagnostics surface to repoint — this is a new
subsystem (capture, queue, upload, settings toggle), and the
shell is UNVERIFIED-ON-DEVICE (no real Quest run yet). Landing
an untested reporter blind would risk the XR session code it
hooks. It should land as its own scoped slice with harness
checks, then a device verdict.
