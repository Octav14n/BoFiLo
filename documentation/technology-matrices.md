# Technology choices for BoFiLo v2

Read [revised priorities and release gates](priorities.md) first. R1, L1–L3, Q3, I0 and B4–B5 are required for the first release. I1 and A1-list are follow-ups.


Status: proposed for evaluation. Android, FanFicFare, [in-place upgrades](drop-in.md) and [migration](migration.md) are fixed. Everything below can change on evidence. Reject any stack that loses upgraded records, cannot ship both ABIs on the required Android range, cannot complete a browser-assisted update or can overwrite the wrong book. A high score cannot waive a gate.

## What to learn from YTDLnis

Reviewed [YTDLnis at 1903dfd](https://github.com/deniscerri/ytdlnis/tree/1903dfd5e1dcb694b82b0623fc9d1ed6ae68bea3) by source inspection. This is a design reference. No implementation or assets are needed from it.

| Evidence | Decision for BoFiLo |
| --- | --- |
| [Build variants](https://github.com/deniscerri/ytdlnis/blob/1903dfd5e1dcb694b82b0623fc9d1ed6ae68bea3/app/build.gradle#L179-L192) select different runtime dependencies across distribution channels. | Keep one engine interface and one pinned bundled runtime for the first release. Add distribution variants only for demonstrated constraints. |
| [RuntimeManager](https://github.com/deniscerri/ytdlnis/blob/1903dfd5e1dcb694b82b0623fc9d1ed6ae68bea3/app/src/main/java/com/deniscerri/ytdl/core/RuntimeManager.kt) and [Python package](https://github.com/deniscerri/ytdlnis/blob/1903dfd5e1dcb694b82b0623fc9d1ed6ae68bea3/app/src/main/java/com/deniscerri/ytdl/core/packages/Python.kt) locate tools and configure Python paths and certificates. | Centralize initialization, runtime diagnostics and version reporting. A custom executable distribution entails packaging and compatibility work. FFF also needs synchronous host callbacks. |
| [DownloadWorker scheduling](https://github.com/deniscerri/ytdlnis/blob/1903dfd5e1dcb694b82b0623fc9d1ed6ae68bea3/app/src/main/java/com/deniscerri/ytdl/work/DownloadWorker.kt#L156-L245) tracks active slots, handles priority and uses per-item directories. | Give each attempt an isolated directory. Start with one execution slot. Let waiting jobs release the slot when their live session ends. |
| [Execution and publication](https://github.com/deniscerri/ytdlnis/blob/1903dfd5e1dcb694b82b0623fc9d1ed6ae68bea3/app/src/main/java/com/deniscerri/ytdl/work/DownloadWorker.kt#L288-L544) surface progress, move files and create history. | Show separate downloading and saving phases. Use structured FFF events and verify output before committing history. Keep identity stable across repeated updates. |
| [Download configuration sheet](https://github.com/deniscerri/ytdlnis/blob/1903dfd5e1dcb694b82b0623fc9d1ed6ae68bea3/app/src/main/java/com/deniscerri/ytdl/ui/downloadcard/ConfigureDownloadBottomSheetDialog.kt) separates configuration from the main list. | Offer a per-story action sheet with current document, destination, operation and retry reason. Preserve immediate sharing for unambiguous ordinary requests. |

## A. Python runtime and FFF integration

Scores are engineering hypotheses from 1 (poor fit) to 5 (strong fit). Weighted total = sum of score times percentage divided by 100. No measurements are implied. Isolation means failure containment and cancellation, not a security sandbox.

| Candidate | Bidirectional calls 30% | Isolation 25% | Packaging ease 20% | Maintenance 15% | Startup 10% | Total |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Chaquopy in main app process | 5 | 1 | 5 | 4 | 5 | 3.85 |
| Chaquopy in private Android service process | 4 | 5 | 4 | 3 | 3 | 4.00 |
| Bundled Python executable with message protocol, inspired by YTDLnis | 3 | 5 | 2 | 2 | 3 | 3.15 |
| Custom CPython embedding via JNI in main process | 4 | 1 | 1 | 1 | 4 | 2.20 |

**First experiment:** compare the first two with the same Python adapter. Prefer the service process if cancellation and crash recovery improve and device memory remains acceptable. Choose in-process if cooperative cancellation demonstrably unblocks stalled work and the second process causes unacceptable memory pressure. Try the executable route if [Chaquopy](https://chaquo.com/chaquopy/doc/current/android.html) fails packaging or dependency tests. Re-score if isolation is less important than maintenance.

Keep the store and provider writes in the coordinator process. Use a private bound service for the separate-process option, with small versioned messages carrying job ID, attempt ID and request ID. Pass HTML and book bytes via private files or descriptors. Avoid large IPC payloads. A worker thread may await a browser reply with a deadline. Neither the UI thread nor the IPC dispatcher may block. A service disconnect invalidates the outstanding generation.

| FFF boundary | Advantage | Cost and selection rule |
| --- | --- | --- |
| CLI invoked inside a narrow Python module | Closest comparison with documented normal, forced and unnew modes | Start here for parity. Reject if success, error and unchanged cannot be distinguished reliably. |
| Python library adapter | Direct metadata, chapter and request events | Prefer for structured progress if contract tests cover FFF internal changes. Keep hooks scoped to an attempt. |
| Text-only CLI subprocess | Simple one-way tasks | Insufficient alone for interactive browser and filename callbacks. Requires a separate control channel. |

Pin FFF 4.63.0 for parity experiments. Test a newer version separately with the same books before selecting the shipping pin. Verify Pillow, SQLite-related imports, native libraries and 16 KB page-size compatibility in optimized packages.

## B. Application, UI and persistence

| Requirement | First choice | Alternatives and trade-offs | Decision test |
| --- | --- | --- | --- |
| Android host | Kotlin, coroutines, explicit constructor injection | Java reduces coroutine tooling but requires more cancellation plumbing. Flutter adds another runtime and platform channels for workers, documents and Python. | Cold share to durable enqueue while UI is closed. |
| Screens | Compose Material 3, ViewModel, immutable StateFlow projections | XML Views and RecyclerView provide explicit view control with more binding work. Choose if large-list or accessibility tests favor them. | Rotate during progress, navigate back, check screen reader and scrolling with 10k rows. |
| Stories, aliases, jobs and write journal | Room over SQLite, exported schemas and transactions | SQLDelight favors explicit SQL and multiplatform reuse. Direct SQLite offers control with manual mapping. JSON snapshots complicate concurrent claims and indexed queries. | Race two claims, merge aliases, interrupt import and verify replay. |
| Preferences | Typed DataStore for independent UI choices, transactional store for operational settings | A single Room settings record simplifies atomic import. SharedPreferences suits legacy reading. | Choose one store if a split requires cross-store commits. Preserve private INI separately. |
| Legacy reader | Read-only SQLite snapshot and typed preference reader | Rebuilding old Room entities adds schema-validation dependencies. Automatic destructive fallback loses data. | Compare fresh and upgraded v3 plus v1/v2 fixtures, nullable fields and WAL state. |
| Test automation | Host runner with ADB and separate UI Automator driver | Compose tests cover new screens. Instrumentation inside the replaced app cannot own an uninterrupted upgrade. | Execute both [archived lanes](upgrade-test.md) without consulting target storage. |

## C. Background work and files

| Option | Useful when | Limitation or decision |
| --- | --- | --- |
| WorkManager with foreground execution for long work | Durable wakeups, retry and recovery across restarts | First prototype. Test scheduling delay, quotas and stop callbacks. Keep claims in the app store. |
| User-initiated data transfer job | Explicit long-running user transfers on eligible Android versions | Evaluate on API 34+ if delayed starts or quotas affect downloads. Retain fallback for older devices and non-user recovery. |
| Direct dataSync foreground service | Immediate user-visible work where start is permitted | Requires lifecycle, time-limit and restart handling. Adopt only if the other hosts fail the interaction tests. |
| Storage Access Framework plus private staging | User-controlled folders, removable and cloud providers | Default. Test stale grants, slow listing, failed replacement and changed document IDs. |
| Direct filesystem adapter | Directly writable local sync folders | Prefer for the central local library when authorized. Request relinking when unavailable. Avoid requiring all-files access for new installs. |
| Private library plus export | Reliable internal transactions | Optional recovery destination. Alone it fails the existing external update workflow. |

Validate execution choices against [Android transfer guidance](https://developer.android.com/develop/background-work/background-tasks/data-transfer-options) and [long-running workers](https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/long-running). A process boundary supplies isolation. It does not keep work alive by itself.

## D. Browser integration

| Path | Rendered document | User interaction | Cost and decision |
| --- | --- | --- | --- |
| FFF native fetcher | Raw response only | Configuration-based | Default for ordinary requests. Preserve HTTP method and content semantics. |
| Android WebView | JavaScript DOM extraction | Same visible session | Browser implementation only in builds without GeckoView. Device engine varies. Reject on failed required-site, redirect or background interaction cases. |
| GeckoView with scoped extension | DOM message channel | Same embedded session | Compatibility reference. Bundled engine adds size and update responsibilities. Select if it covers required flows more reliably. |
| Custom Tabs or external browser | No general page-body return | Excellent for opening a page | Auxiliary handoff only. Cannot satisfy FFF's rendered HTML contract alone. |

Compare both embedded engines using the same controlled dynamic pages, delayed redirects, stale navigation, manual challenge, cancellation and binary-response refusal. Then check permitted representative pages for the four [baseline domains](baseline.md). Record engine version, navigation outcome, APK size delta, peak memory and completion time. Never forward unrelated page content. Separate JS rendering from FFF parsing and keep user interaction explicit.

## Decision record

For each row record owner, date, exact versions, device and ABI, fixture IDs, observed failures, median and slowest of five cold and five warm runs, memory and installed-size delta, choice, rejected option and reversal trigger. Compare like-for-like release builds. Hard gates precede scores. Revisit only the affected boundary when a gate fails.
