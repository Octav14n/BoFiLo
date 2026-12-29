# Decision process and delivery plan

Read [revised priorities and release gates](priorities.md) first. R1, L1–L3, Q3, I0 and B4–B5 are required for the first release. I1 and A1-list are follow-ups.


## Phase 0 — Establish evidence

Build synthetic fixtures from the [baseline](baseline.md) and [migration contract](migration.md). Obtain sanitized upgrade samples from available release builds. Label reconstructed schemas separately. Use controlled pages and EPUBs with known chapter lists, identities and new markers. Record the old result, intended result and explanation for each difference. Start with FFF 4.63.0 for comparison. Keep release data and real credentials out of the repository.

Current build settings include minimum API 26, target 37, arm64-v8a and x86_64. Treat them as a compatibility baseline. Preserve this device coverage for the replacement. Run the upgrade and pipeline gates in [drop-in](drop-in.md) and [automation](automation.md) before release.

## Phase 1 — Resolve technology risks

Use the same fixtures for each candidate. Reject choices that cannot preserve data, run FFF or complete the essential Android flows. For survivors record device, build, cold and warm timings, peak memory, package size, failure behavior, maintenance burden and implementation complexity. Repeat measurements on a lower-resource device. Record a decision per row with context, alternatives, evidence, limitations and a reason to revisit.

| Decision | Candidate approaches | Smallest useful experiment and decision gate |
| --- | --- | --- |
| Upgrade implementation | Compatibility entry points or equivalent new handlers | Enforce [the fixed release identity](drop-in.md), rehearse signed upgrade and restore, and reconnect a revoked folder. |
| Persistence | Transactional relational store, document store with atomic batches, journal plus snapshots | Import 10,000 synthetic rows, race claims and canonical merges, interrupt activation. Require consistent replay and responsive ordered reads. Measure write amplification during progress. |
| UI | Declarative native, view-based native, portable toolkit with Android integration | Render the same large queue, rotate during progress, reopen a challenge from notification and test screen-reader focus. Reject lost commands and duplicated jobs. |
| Python integration | Embedded runtime with direct calls or isolated on-device process with versioned messages | Package FFF and dependencies for each ABI. Exercise metadata, filename lookup, callbacks, cancellation, exceptions and repeated configuration changes. Verify runtime isolation and dependency upgrades. |
| FFF integration | CLI adapter or library adapter | Compare generated and updated EPUB contents, no-op detection, forced behavior, marker removal and callback stability across versions. Minimize reliance on private hooks. |
| Browser | System-provided embedded renderer or bundled engine, external handoff only if continuation is demonstrable | Test JavaScript, redirect, challenge continuation, delayed and stale pages, profile clearing and process loss. Require correlated HTML delivery and bounded cancellation. |
| Background execution | Persistent scheduled work, user-initiated foreground execution or coordinated combination | Share while closed, background during a long update, deny notifications, stop process and enqueue during shutdown. Verify observable recovery with one writer. |
| Document access | Provider-first access, app-managed library with explicit export, optional direct-file adapter | Compare large directories, removable media and slow providers. Require migration of both URI families, safe in-place updates and actual destination capture. |
| Configuration and backup | Private versioned copy or managed configuration with lossless original | Round-trip unknown INI keys and non-ASCII text. Rehearse restore without grants. Document sensitive-data handling and retention. |

## Delivery dependencies

2. **Domain and migration rehearsal.** Implement contracts with deterministic fake clock, engine, store and provider. Build a read-only legacy inventory and staged importer. Pass M1–M4 and Q1 before enabling real writes.
3. **First Android flow.** Connect share, folder selection, durable queue, real FFF, validated new publication, notification and history. Pass A1, F1 and Q2. Verify a second launch finds the book.
4. **Maintenance.** Add filename discovery, forced update, marker removal, configuration and publication recovery. Pass F2–F4, P1 and P2 before allowing replacement of user books.
5. **Interactive retrieval.** Connect browser routing, challenge UI, cancellation and diagnostics. Pass B1–B3 and U1. Document actual supported site and request combinations.
6. **Upgrade and release.** Run the full matrix on a clean install, signed upgrade and restored installation. Rehearse rollback and compare inventory counts. Block rollout on unexplained missing rows, overwritten originals, duplicate output or unverified success. Release incrementally with a documented recovery procedure.

## Acceptance matrix

| ID | Scenario | Required observation |
| --- | --- | --- |
| M1 | Fresh v3, upgraded v3, v1 and v2, null fields and equal timestamps | Exact source accounting, correct default force and stable order |
| M2 | Kill after each import checkpoint and repeat launch | One active generation, no duplicated jobs, no pre-activation writes |
| M3 | Disabled source with stored URI, missing grant, invalid INI and missing preferences | Explicit conflict and repair options, raw values retained, safe defaults |
| M4 | Unknown schema, corrupt snapshot, WAL-only changes, partial restore and stale directory index | Compatible committed data survives, unsupported input preserved, no destructive reset |
| A1 | Cold and warm share, custom actions, paste, invalid or ambiguous text | One acknowledged command per valid intent, useful rejection otherwise |
| Q1 | Duplicate URLs, canonical collision, queued force followed by normal share | One eligible job per intent, force preserved, incompatible links held for review |
| Q2 | Process death during download and last-second enqueue | No stranded work or stale progress, next eligible job runs once |
| F1 | New story with unknown count, provider changes name | Valid EPUB, recorded actual URI, accurate final state |
| F2 | Existing central book by link or filename, unchanged and forced cases | Correct FFF mode, original target preserved, no duplicate, unchanged bytes on no-op |
| F3 | Remove markers by row and external URI, repeat operation | Markers removed, chapter content preserved, no extra book |
| F4 | Missing destination, login required, adult confirmation off, invalid configuration | Actionable blocked state, no silent fallback or lost association |
| P1 | Disk full, truncated EPUB, same-name unrelated book, external edit | No unsafe overwrite, explicit recovery or failure |
| P2 | Kill before and after provider write and before state commit | Readback reconciles publication, recovery copy available until verified |
| B1 | Ordinary FFF request, intended browser hosts, lookalike origin and unsupported method | Correct routing or explicit unsupported result |
| B2 | Manual challenge, notification denied, rotation and return | Same session reachable, only matching result resumes work |
| B3 | Late response, navigation mismatch, cancellation and timeout | No cross-job content, bounded wait, next job can proceed |
| U1 | Hide console, inspect diagnostics, clear history and use assistive navigation | No sensitive payloads, accessible status and intact external books |

Use unit tests for transitions and mapping, adapter contract tests for every candidate, real FFF integration tests for EPUB semantics and device tests for Android lifecycle, grants and provider behavior. Keep live-site checks optional and separate from deterministic regression tests.
