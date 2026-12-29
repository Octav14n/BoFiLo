# BoFiLo v2 implementation backlog

Read [revised priorities and release gates](priorities.md) first. R1, L1–L3, Q3, I0 and B4–B5 are required for the first release. I1 and A1-list are follow-ups.


Start with this file and the [technology matrices](technology-matrices.md). This backlog orders the broad phases in [delivery](delivery.md). The [design](design.md) defines behavior, [drop-in](drop-in.md) fixes compatibility and [migration](migration.md) defines the importer. Work from these documents and the two archived APKs. Build fresh source and build scripts. Keep production credentials outside the project.

## First milestone

Demonstrate an upgrade on a disposable emulator before building the full UI. Install each old APK, download three test stories, capture their history, install a minimal candidate and show all three persisted entries offline. This isolates installation and data risks before browser or runtime decisions become expensive. This milestone is a partial rehearsal. Full acceptance also requires editing a migrated book.

## Proposed boundaries

Start with logical packages in one application module. Split builds only when platform dependencies or test isolation justify it.

| Boundary | Owns | Dependency rule |
| --- | --- | --- |
| Domain | Story, book, job, attempt, publication and transition rules | Pure values and decisions, no platform imports |
| Coordinator | Commands, claim loop, recovery, cancellation and progress | Depends on interfaces defined by use cases |
| Storage and legacy | New records, settings, old snapshot reader, import checkpoints | Only legacy reader knows old tables or keys |
| Engine and renderer | Python adapter, request routing and manual interaction | Renderer receives individual requests. Engine never owns final file writes. |
| Documents | Capabilities, staging, validation, publication and repair | Only this boundary modifies user books |
| Android host | Entry points, execution host, notifications, screens | Routes commands and renders observable state |
| External test driver | Install, share, capture, replace, compare | Operates independently of either app process |

## Work packages

Each package should produce a reviewable change with automated checks. IDs in the last column refer to the [acceptance matrix](delivery.md). Keep experimental implementations behind interchangeable interfaces until the corresponding decision is recorded.

| ID | Depends on | Deliverable | Exit evidence |
| --- | --- | --- | --- |
| P00 | — | Verify archived hashes, test signer availability, device image and release identity. Create an isolated emulator profile and set up version allocation. | Both old APKs install separately. Record package, UID, signer and code. |
| P01 | P00 | Implement host driver through baseline capture using [upgrade-test](upgrade-test.md). Repeat from a clean clone. | Two independent runs per lane produce three readable books and persisted rows. Keep sanitized JSON and failure artifacts. |
| P02 | P00 | Bootstrap minimal Android project, debug and optimized test builds, compatible entry points, migration barrier and PR checks. | Both packages update in place with code above 20. No old data touched during shell startup. A1 routing subset. |
| P03 | P02 | Implement job transitions with fake clock, identity resolution, atomic claims and a transactional store prototype. Establish schema export and upgrade tests. | Q1 and interrupted claim replay. Record storage decision. |
| P04 | P01, P03 | Implement staged importer and read-only history screen. Complete comparison and negative controls in the external driver. | M1–M4 and first milestone. Reruns preserve user changes. |
| P05 | P02 | Package FFF, exercise normal, forced and unnew modes on private fixtures. Compare in-process and service execution using the same events. | Both ABIs run optimized code. Record cancellation, crash recovery, configuration isolation and no-change classification. |
| P06 | P05 | Compare WebView and GeckoView through a single request interface with delayed pages and visible user interaction. | B1–B3 on fixtures. Record per-domain limitations before selecting engine. |
| P07 | P03 | Implement folder picker, legacy references, per-attempt workspace and journaled EPUB publishing. Inject failures around each write. | P1, P2, unchanged original after interruption or documented recovery. |
| P08 | P04, P05, P07 | Connect share to stored job, execution host, FFF, validated publication and history. Reconcile startup and queue shutdown. | A1, F1, Q2. First complete new download survives process recreation. |
| P09 | P08 | Add source discovery, forced updates, marker removal, INI validation, consent, retry and cancellation. | F2–F4. Full offline upgrade test includes updating migrated story 32. |
| P10 | P06, P09 | Integrate browser interaction, notification fallback, settings, bounded console, history actions and accessible status. | B1–B3 and U1 through real UI. No stalled request blocks later jobs. |
| P11 | P10 | Implement [release gates](automation.md), signed production rehearsal, rollback exercise and device matrix. | All acceptance IDs, both test lanes twice, independently verified production signer and release inventory. |

P01 and P02 can proceed independently after P00. Begin P05 as soon as the shell builds. P06 and P07 can use fake counterparts. If browser feasibility fails, resolve that result before finalizing the runtime. Never defer all migration work until release.

## Additional required work in the existing packages

| Packages | Deliverable | Gate |
| --- | --- | --- |
| P02, P05, P11 | Connect TestPyPI dependency PR checks and protected merge events, exercise version compatibility, automate signed delivery after approval | R1 |
| P03, P07 | Prototype the provider index before committing to a storage implementation. Benchmark external changes and large folders. | L1 |
| P07–P09 | Match desktop books, update selected documents anywhere and open externally | L2, L3 |
| P06, P10 | Persist site rules, compare both renderers and bound manual challenge waits | B4, B5 |
| P03, P05, P08 | Shared site throttling, isolated execution slots and fair queue tests | Q3 |
| P04, P05 | Whole-file INI encryption, migration and in-memory adapter | I0 |
| P02, P06, P10 | Build-exclusive browser implementations and viewless GeckoSession handoff | G1 in [platform adapters](platform-adapters.md) |
| P03, P07, P09 | Direct-first storage with verified SAF fallback | S1 in [platform adapters](platform-adapters.md) |
| After P11 | Guided configuration and author-page queue expansion | I1, A1-list |

## Screen and interaction plan

* **First launch after upgrade:** show import progress and retained history. List unresolved folders and pending jobs separately. A queued share survives leaving this screen. A clean install goes directly to folder setup.
* **Home:** default to one list with active work above history. Provide queue and history filters, explicit paste and settings. A row shows title, site, chapter progress, state and next available action. Avoid a mandatory configuration screen for every share.
* **Story actions:** show the linked book and effective write destination before force or marker removal. Distinguish forgetting history from modifying a file. Show recovery options for ambiguous matches.
* **Interaction:** display the requesting origin, live browser, retry and cancel. Returning from a notification restores the pending request. Never assume a recreated session completed it.
* **Settings:** show destination, effective source, configuration validation, consent, diagnostics and runtime versions. Keep credentials and book contents out of logs.

## Implementation discipline

For each package, state the contracts affected, write the failing acceptance example, implement the smallest complete change, run the relevant checks and record limitations. For experiments retain measured results and a short decision record. Keep the historical baseline immutable unless new evidence emerges. Update the design and test expectations together when behavior changes.

A candidate is ready only when the legacy data survives independently of external files, existing EPUBs remain usable, signed replacement works and interrupted operations recover without duplicate writes. A successful build alone satisfies none of these gates.
