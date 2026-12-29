# Repeatable APK upgrade test

Run this as a black-box regression after the rewrite. The driver belongs outside both apps. Use a host-side runner, ADB and a separate Android UI Automator test package. The runner must survive replacement of the app under test. Implement separate legacy and candidate screen readers returning the same logical records. Never use database tables, internal files or implementation class names as the pass criterion.

## Frozen inputs

The [APK directory](apks/) contains builds from commit `48f5e675e8ab7f8e2f87d5a21887ed39e1d95925` made in an isolated checkout with local versionCode override 20. Debug was assembled first, then release, which explains the consecutive build counters. Both contain arm64-v8a and x86_64. Verify the [checksums](apks/SHA256SUMS) before every run.

| Lane | Frozen old build | Required replacement |
| --- | --- | --- |
| debug | [20.0244 debug](apks/BoFiLo_v20.0244-debug.apk) | eu.schnuff.bofilo.debug, debug candidate |
| release-test | [20.0245 universal release, test-signed](apks/BoFiLo_v20.0245-universal-release-test-signed.apk) | eu.schnuff.bofilo, optimized release candidate signed for testing |

Both fixtures use the local Android debug certificate with SHA-256 `daed82bf689c3cf243274a2103ef6a2de4dbc29340b3e786a8ed52b6cf4bb11c`. The release build uses the release code and packaging with a test signature applied after assembly. **Never distribute these fixtures as production updates.** Use the same test key for the respective candidate and a strictly higher versionCode (at least 21). No private keys belong in this directory. On another machine without that key, sign disposable copies of both sides with one dedicated test key after verifying the archived originals. Keep originals immutable. Run a separate [production signer rehearsal](drop-in.md) before shipping.

The APKs exceed ordinary GitHub Git file limits. This directory uses scoped Git LFS attributes. Preserve the actual binary objects when moving documentation to a new repository. Verify checksums after transfer. A pointer-only checkout cannot run these tests.

## Harness to build

Provide one command accepting device serial, lane, old APK, candidate APK, fixture list and evidence directory. Run each lane independently from a clean disposable emulator clone. Start with x86_64 API 37.2, English locale and a fixed screen configuration. Record the system image revision and driver version. Never clear a developer's personal emulator. Lock one device per run. Use the same clean snapshot **only before** each lane.

1. **Preflight and install.** From apks run `sha256sum -c SHA256SUMS`. Check both APKs with `apksigner verify --print-certs` and `aapt2 dump badging`. Require matching certificate, package, compatible ABI and increasing code. Assert package absent, then run `adb -s "$SERIAL" install "$OLD"`. Verify installed identity and record UID and firstInstallTime. Keep the fixture offline after emulator provisioning.
2. **Configure storage.** Launch the app. Accept notification permission if offered. Use the settings UI, Default directory and system picker to select an empty writable subfolder of Documents unique to this lane. Handle legacy storage access prompts on the disposable device. Verify actual write access. Keep the same folder and grants through the update. Disable the optional console to simplify row capture and test a non-default preference.
3. **Download three stories per APK.** Use FanFicFare 4.63.0's built-in test1 adapter. It generates metadata and chapter text locally. Send each of the following URLs through the actual Android share handler, in order, waiting for completion before the next. Do not visit the domain in a browser. This exercises the app's queue, FFF and EPUB writer independently of live-site changes. Separate live-site smoke tests may supplement this suite.

```sh
# PKG is the lane's installed application ID. Run once per SID (31, 32, 33).
adb -s "$SERIAL" shell am start -W -a android.intent.action.SEND \
  -t text/plain -p "$PKG" --es android.intent.extra.TEXT "http://test1.com?sid=$SID"
```

4. **Establish the baseline.** Bring the launcher back after each share. Poll up to 180 seconds per story. Locate each legacy list row by its URL and read sibling title and progress_text, scrolling as needed. Expect Test Story Title 31, 32 and 33 with nine chapters each. Require no pending indicators and exactly three distinct readable EPUBs. Use a separate observer with access to the selected test folder to verify ZIP integrity, EPUB package source and chapter content. Require stable sizes and SHA-256 across two reads two seconds apart. A toast or finished flag alone is insufficient. Stop and report a setup failure if any download failed. Reopen after force-stop and collect the persisted baseline again.
5. **Replace in place.** Save before.json on the host. Force-stop the app and run `adb -s "$SERIAL" install -r "$NEW"` on the same device. Never uninstall, clear data, restore a snapshot, seed a target database or submit the URLs again. Assert installation success, correct new version, unchanged UID and firstInstallTime. Resolve the launcher normally. Wait for migration completion with a 120-second deadline. Keep network disabled.
6. **Compare.** Capture after.json through the candidate UI or its user-facing history export. Inspect all history, including off-screen rows. Match by canonical story URL, independent of order, file path, database, target ID and UI labels. Require the exact three identities, each once, with matching titles and chapter totals, zero active jobs and no failed or pending entries. A terminal legacy outcome of unknown is valid. Compare EPUBs by embedded source and digest, verify the same output folder and console setting, and require no extra files. A null legacy book URI is valid. Verify an existing link if present and allow explicit relinking for missing associations.
7. **Verify persistence.** Force-stop, relaunch twice and reboot once. Repeat the same assertions each time. The import must neither duplicate entries nor restart downloads. Only after these checks, request an update of story 32 through its row. Require one logical entry, a usable original book and no duplicate EPUB. Preserve the baseline evidence from before this mutation.

### Logical evidence format

Save one record per observed row, including duplicates. Normalize only display formatting and map completed or legacy-unknown states to terminal. Read the actual title and total from the UI or supported details view, never fill missing values from expected fixtures. Example fragment for one row and its independently observed file follows.

```json
{
  "rows": [
    {"url":"http://test1.com?sid=31","title":"Test Story Title 31","chapters":9,"state":"terminal"}
  ],
  "books": [
    {"source":"http://test1.com?sid=31","sha256":"<observed digest>"}
  ]
}
```

Compare multisets of row tuples and book tuples within each lane. Different runs may contain different EPUB timestamps. Never compare the generated file bytes against a previous run's downloads. If the new UI omits chapter totals, provide an accessible history detail or export before marking the test passed.

### Controls and reporting

* In a separate negative-control clone, keep the EPUBs but remove one history row through the old UI before upgrading. Expect only two history rows and all three books. This detects a replacement that merely scans the library. In a second clone temporarily detach the output provider after capturing the baseline. All three history entries must remain available.
* Exercise interrupted first startup, a second launch via share and a repeated installation of a newer candidate in separate runs. Use bounded waits for observable state. Never retry by silently recreating missing downloads.
* Report setup, installation, migration and functional failures separately. Save APK digests, device identity, per-step timings, before/after JSON, row-level differences, screenshots and sanitized logs per lane. Fail CI on a missing lane, timeout, unreadable evidence or any mismatch. Require both lanes to pass twice from fresh clones before accepting the harness.

This is a test specification. The candidate app and its screen reader must exist before executing the complete regression.
