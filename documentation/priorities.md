# Revised product decisions and acceptance gates

See [platform adapters](platform-adapters.md) for binding requirements and mandatory S1 and G1 tests.
This document takes precedence over earlier proposals. Preserve [upgrade compatibility](drop-in.md). The first release must handle externally managed libraries, direct document updates, external readers, user-controlled browser routing and rapid upstream delivery. Guided INI editing and author-page discovery are optional follow-ups. All timing targets below are proposed engineering budgets, not measured results.

## R1. Event-driven TestPyPI updates

Keep the existing dependency bot as the sole version detector. Preserve a discoverable requirements.txt with one exact FanFicFare pin. Verify the installed bot and resolved registry in a dry run. The old local Renovate rule alone does not establish a TestPyPI source. Configure only the FanFicFare dependency to use the [TestPyPI simple index](https://test.pypi.org/simple/fanficfare/) through a scoped registry rule. Check [Renovate requirements support](https://docs.renovatebot.com/modules/manager/pip_requirements/). Resolve the selected FFF distribution explicitly from TestPyPI with a recorded digest. Resolve its locked dependencies separately from stable sources. Test that a newer TestPyPI-only version actually builds and is reported inside the APK.

| Trigger | Use | Trade-off |
| --- | --- | --- |
| Existing bot opens or refreshes a requirements PR | Required checks on pull_request, then release on protected branch push after merge | Preferred. Detection latency depends on the bot. |
| External upstream notifier sends repository_dispatch | Request a bot refresh if available | Only useful with a reliable TestPyPI event source. Extra infrastructure and authorization. |
| workflow_dispatch with explicit version | Emergency rerun or dependency PR when bot is delayed | Manual fallback. Same verification gates. |

No scheduled Actions polling. Keep one distribution channel. Run both ABI builds, FFF callback, browser, document and migration tests on the exact candidate without signing secrets. Require explicit review for FFF changes, overriding generic automerge. Sign the reviewed revision in the protected release job. Deduplicate by revision and pin. Show installed engine version. Recover by reverting the pin and publishing a higher Android code. Test unavailable packages, duplicate events and broken dependencies.

## L1–L3. Shared library and direct document updates

One user-selected shared directory is the destination for **every ordinary download**. The primary scenario is a local folder synced by another app. External in-place update via a shared or picked EPUB is a separate, exceptional command. Its URI is scoped to that operation and must never redirect future ordinary URL shares outside the library. Preserve legacy source settings as lookup hints only. Ask before copying a source-only book into the library or explicitly updating it outside. Never silently fall back to private storage.

The folder is maintained by the user and a separate sync client. Books can arrive without app history. Keep history and library membership independent. An incoming URL should find a desktop-created FFF EPUB even after a filename-template change.

| Access strategy | Known filename | Changed filename | Decision |
| --- | --- | --- | --- |
| Repeated directory traversal or per-child metadata calls | Linear work, potentially many provider calls | Requires inspection | Exclude from interactive path |
| SAF tree with local index | Indexed candidate plus document validation | Match by indexed story identity | Portable fallback and provider-backed folders |
| Already accessible filesystem directory | Direct child lookup | Same identity index required | Preferred for a directly writable local sync folder |
| Individual document grant | Direct reference | Independent of folder | Required for explicit update |

**Local backend.** Check actual read, create and replacement capabilities. A tree grant does not imply raw path access. Use [all-files access](https://developer.android.com/training/data-storage/manage-all-files) only as an explicit option for eligible builds where needed. Scope operations to the selected root, reject escaping symlinks, and fall back to a tree grant on refusal. Look up known filenames directly and maintain a background index keyed by root and relative path with independent story identities.

**External changes.** Treat the directory as authoritative for presence and the database as authoritative for history. Coalesce file events while running. Treat notifications as hints. Reconcile on startup, resume, return from offline, suspicious misses and user refresh. Use a generation per scan. Only mark absent after a complete successful scan. A missing root means unavailable. Revalidate candidates even when the path is unchanged. Handle sync temporary files, replacement at the same path, rename, move in or out, deletion and duplicate conflicts. Preserve history after deletion. Never recreate a deleted book in the background. Recheck before writing and refuse conflicting changes. Include process-offline mutations in L1 and L2.

1. For SAF, on folder selection start a cancellable background inventory using [child document queries](https://developer.android.com/reference/android/provider/DocumentsContract). Stream a narrow projection of document ID, display name, MIME type, size, last modification and flags. Avoid per-row wrappers. Distinguish partial or loading cursors, offline results and complete scans. Keep the last complete generation until reconciliation succeeds.
2. Store a rebuildable index keyed by provider, tree and opaque document ID. Index both exact display name and FFF-normalized story URL non-uniquely. Retain revision hints, identity provenance and last verified generation. Do not construct document IDs by concatenating paths. Provider search is an optional accelerator with exact child and identity verification.
3. Populate identities lazily from EPUB package metadata and FFF's own update-source extraction. Prioritize filename candidates. Offer a resumable full identity scan with explicit cloud data-cost notice. A provider may download the whole EPUB to inspect metadata. Never open thousands of files on a share action.
4. For ordinary URL shares resolve only verified central-folder links, identity matches and FFF-proposed filenames. Keep explicit document operations separate. Revalidate actual identity before writing. Watch provider changes where supported, refresh on resume and offer manual refresh. Invalidate stale hits. A negative lookup in an incomplete or stale index is inconclusive. Offer refresh, pick existing or explicitly create. Avoid silent duplicates. Multiple matches require selection.
5. For **Update EPUB** use [ACTION_OPEN_DOCUMENT](https://developer.android.com/training/data-storage/shared/documents) with read and write access where available. Persist granted access if supported. Accept an external document through Open with or Share using a content URI and its actual grants. Confirm the target. No default folder or prior history is required. Stage privately, extract the source with FFF and update that staged EPUB. Unknown source, read-only access or invalid book requires user action.
6. Recheck the original against a digest of the staged input before publication, including same-size changes. Serialize all writes to the same book. Follow the [publication journal](design.md). Prefer preserving the original URI and name. Verify readback before Saved. A provider may lack atomic compare-and-swap. Document the residual sync race and preserve a recovery copy. Never silently relocate a failed update.
7. For **Open in reader**, issue ACTION_VIEW with application/epub+zip, a content URI and temporary read grant. Use a scoped FileProvider for eligible local paths or a temporary readable copy if the original grant cannot be delegated. Handle no reader, revoked access and stale links. See [Android file sharing](https://developer.android.com/training/secure-file-sharing/share-file).

**L1:** Test 2,000 and 10,000 entries on local storage and a real sync provider. Collect cold inventory time, provider calls, bytes and p50/p95 over 30 warm hits and misses. Target local index lookup p95 below 100 ms independently of provider latency. Warm hits must avoid a directory scan. Queue acknowledgement must not wait for indexing. Include offline and stale misses.

**L2:** Place a PC-generated FFF book without history, share the URL, verify updated original, unchanged unrelated files and no duplicate. Repeat after rename, external replacement, duplicate identity and concurrent sync modification. Test interrupted inventory and a changed filename template.

**L3:** Update an EPUB outside both folders with no configured destination. Verify the original URI and updated chapters, unchanged bytes on no-op, recovery after interruption, explicit read-only error and opening in an external reader with read access only.

## B4–B5. User-controlled browser routing

| Packaging | Benefits | Trade-off | Recommendation |
| --- | --- | --- | --- |
| WebView only | Smallest bundled footprint | Device-dependent behavior and previously reported challenge loops | Benchmark challenger |
| GeckoView only | Reproducible bundled engine, legacy reference | Larger package, engine updates require releases | Initial compatibility baseline |
| Separate APK variants | Smaller WebView-only download | Switching builds, update-channel complexity, more migration tests | Only if size data justifies a light edition |

An engine switch does not guarantee acceptance. [Cloudflare documents limitations of embedded browsers](https://developers.cloudflare.com/cloudflare-challenges/reference/supported-browsers/). Support normal interactive completion. Do not disguise clients, automate challenge solving or transfer browser credentials between engines.

**B4:** Settings allow add, edit, disable, reset and test per-site rules. Expose exactly Standard (FFF native) and Browser. When GeckoView is packaged always use it for Browser, otherwise use system WebView. Never persist engine names in rules. Default to native for new sites. Seed editable compatibility rules for the four [legacy sites](baseline.md), flag unverified coverage. Match normalized exact origin first, then explicitly enabled subdomain rules by specificity, then global default. Show the effective route and reason before retry. Apply to page discovery and chapter requests independently. Re-evaluate redirects. Never send unrelated origins, binary resources or unsupported POST traffic through HTML navigation. Preserve explicit choices across upgrades and ask before any unsupported fallback.

**B5:** Detect likely challenges using navigation state, recognizable page signals and missing expected content. Notify once, show the same live session and offer manual completion. Resume only on a correlated usable response. After two repeated challenge cycles or the interaction deadline, pause and offer retry, settings or cancellation. Allow opening the site externally for diagnosis without promising session continuity. Test false positives, redirects, expired sessions, denied notifications and restart. Compare success rate, loops, time to usable content, memory and APK delta per engine. Compare separate prototype builds. Prefer one GeckoView build initially.

## Q3. Site-aware scheduling

Start with two global download slots after proving isolation, maximum one active story per site. Use the FFF site identity with a registrable-domain fallback and group known aliases. Schedule fairly across eligible sites, FIFO within each site. Serialize writes per book. Use isolated Python workers if mutable process state cannot be separated. Until proven safe, run a single worker.

Use one shared per-site request budget across normal, browser, list and retry paths. Respect stricter FFF/site delays, serialize chapter fetches per site, honor Retry-After and back off with jitter on throttling. Count actual request destinations as well as story ownership. Browser navigation is gated separately from engine-managed page resources. A challenge pauses that site without starving others. Persist cooldowns across restarts. Test A1, A2, B1 and an A alias: B1 runs alongside A1, A2 waits, and a 429 delays only the affected site. Verify cancellation releases claims.

## I0. Configuration storage required at launch

Treat the entire INI as sensitive, including custom sections and comments. Keep original bytes encrypted in private storage using authenticated encryption with an Android Keystore key and unique nonce per write. After validation pass the complete decoded text to [FFF passed_personalini](https://github.com/JimmXinu/FanFicFare/blob/main/fanficfare/cli.py) in memory. Do not extract credential fields. Verify every engine version and operation uses that path. Avoid logging INI, exception payloads and runtime arguments. Preserve background execution by default. Optional biometric unlocking implies paused unattended jobs.

During migration encrypt and verify a byte-identical recovery copy before removing legacy plaintext after activation. Exclude plaintext and device-bound secrets from backup. The original user-selected import file remains under user control. Provide explicit portable password-protected backup and warn about plaintext export and lost device keys. Test interrupted import, malformed configuration and key loss. Never replace unreadable data with empty settings.

## Optional follow-ups

**I1 — Personal configuration.** Keep import, validation and protected private storage mandatory. Add guided settings for common FFF options and site credentials plus an advanced editor. Use the actual installed FFF parser to preview effective values for a URL and EPUB format. Preserve comments, case, multiline values, unknown keys, section order and additive settings. Respect [FFF section precedence and special cases](https://github.com/JimmXinu/FanFicFare/wiki/INI-File). Validate a draft before atomic activation and retain the prior valid revision. Protect the entire configuration at rest with an encryption key managed by [Android Keystore](https://developer.android.com/privacy-and-security/keystore). Pass decrypted configuration in memory. Mask values, exclude sensitive material from logs and automatic backup, explain device-key loss and provide explicit protected export. Test round-trip editing, invalid drafts, missing keys and migration of legacy plaintext.

**A1-list — Author pages.** Offer an explicit Discover stories action. Use [FFF list or normalize-list](https://github.com/JimmXinu/FanFicFare/blob/main/fanficfare/cli.py) for preview, then enqueue one ordinary job per selected canonical URL. Compare results with --download-list combined with --update-epub. Preserve per-book routing, conflict handling and retries. Show found, existing, selected, skipped and failed counts. Do not promise every page of a paginated author profile. Test duplicate links, zero matches, partial failure, cancellation, process death and a repeated batch.
