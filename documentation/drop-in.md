# In-place Android upgrade contract

These requirements apply even if every implementation technology changes. A user installs one release APK over an existing production installation, keeps the launcher entry and private data, and can continue using existing books. No legacy checkout, intermediate app build, account, network migration, uninstall or manual database transfer is required.

## Verified reference

The following values were obtained from the [published arm64 release](https://github.com/Octav14n/BoFiLo/releases/tag/CIBuild_2026.12.21_20-30) with Android build tools and a file digest. They describe one artifact. Recheck all supported distribution channels before publishing.

| Field | Value |
| --- | --- |
| Asset | `BoFiLo_v10.0244-arm64-v8a-release.apk` |
| File SHA-256 | `1649b87e80b09b7045e1de63d71a8dfbc4209a85419a8fa423c5db3c3cfb382f` |
| Signing certificate SHA-256 | `569ac1391760ecb8cab1ccabe04968bc2d37853f26bcf153762f4d9a6de0980e` |
| Verified embedded signatures | v2 and v3 |
| Release application ID and label | `eu.schnuff.bofilo`, BoFiLo |
| versionCode / versionName | 10 / 10.0244 |
| Target API / architecture | 37 / arm64-v8a |

Use the **certificate** digest for candidate comparisons. The file digest identifies only the old fixture. The keystore checksum in CI serves a third purpose. Preserve access to the original private signing key in protected infrastructure independently of the source reset. A fingerprint cannot sign an update. Block distribution if the key is unavailable or the certificate differs. See [Android update rules](https://developer.android.com/google/play/app-updates) and [app signing](https://developer.android.com/studio/publish/app-signing).

Keep the release ID exactly, with no suffix. Reserve a strictly increasing versionCode above the highest verified production code across channels, including custom builds. Use the same code for all architecture variants of one release. The observed 10 is a lower bound. The legacy environment override permits other codes. A local debug build used code 20 under `eu.schnuff.bofilo.debug`, a separate installation. Keep debug isolated and never treat it as upgrade evidence.

Preserve API 26 minimum, target at least 37, arm64-v8a and x86_64 coverage and a universal APK containing both. Include the FFF runtime and required native dependencies for each. Legacy compile SDK was 37 minor 2. Verify final packaged binaries, including optimized callbacks, offline startup and configuration loading.

## Android-facing entry points

All names below are relative to `eu.schnuff.bofilo`. Preserve exported names through handlers or aliases. Match observable navigation and task behavior. Revalidate external input even on warm launches. Use string extra `android.intent.extra.TEXT` for both URL and document commands.

| Component | Legacy contract |
| --- | --- |
| .MainActivity | Launcher, singleTask. Filter actions android.intent.action.MAIN and android.intent.action.VIEW with category android.intent.category.LAUNCHER. No general web deep link. Warm intents also handle the share commands. |
| .ShareUpdateActivity | android.intent.action.SEND or eu.schnuff.bofilo.action.download with text/plain, categories DEFAULT and MAIN in android.intent.category. URL text. |
| .ShareUnNewActivity | eu.schnuff.bofilo.action.unnew with the same categories, no MIME filter. Serialized document URI string. Check authority to modify and confirm target. |
| .SettingsActivity | Explicit settings launch, parent .MainActivity. |
| .CaptchaActivity | Explicit browser interaction, singleInstance, excluded from recents. Reconnect only to a valid interaction or show a safe idle state. |

Both share handlers use singleTask, noHistory, exclusion from recents and their full component names as separate task affinities. Acknowledge and close without leaving a duplicate main task. Test explicit and implicit cold and warm delivery. Keep legacy notification channels so user choices remain meaningful.

| Purpose | Channel ID | Notification ID | Legacy importance |
| --- | --- | --- | --- |
| Download | StoryDownloadProgress | 3003 | LOW |
| Remove marks | StoryUnNewService | 3001 | LOW |
| Browser interaction | StoryDownloadInteraction | 1 | MAX |

The reference declares internet, notification, wake lock, data-sync foreground service, legacy external read/write and all-files permissions. The merged APK also requests network state, boot reception, audio settings modification and an app-specific receiver permission. The old manifest requests legacy external storage. Treat these as historical context. Choose permissions from actual needs, test denied access and preserve usable document grants. Broad filesystem access cannot be assumed.

## First execution after replacement

1. Put a durable migration barrier in front of every entry point, including automatic worker initialization, background callbacks and share targets. Persist incoming commands separately with stable IDs until activation. Preserve the legacy stores before any new default settings, schema creation or cache cleanup can overwrite evidence.
2. Follow [migration](migration.md) even when the first launch is offline. Distinguish a missing migration marker on a restored installation from a clean install. Recheck grants and verify external references without editing books. Keep source and target stores distinct.
3. Legacy WorkManager 2.12.0 used unique work derived from qualified class names under `eu.schnuff.bofilo.download`. StoryDownloadService used KEEP and drained database rows. StoryUnNewService used APPEND_OR_REPLACE with string input `eu.schnuff.bofilo.download.extra.uri`. Prevent old dispatch from writing. Reconstruct downloads from imported rows once. Marker removal has no equivalent durable story flag. Surface unresolved interrupted operations for user review and manual retry. Never blindly replay a mutation or edit scheduler internals.
4. Discard stale active-job indicators and reconcile notifications. Browser sessions may need a new manual login. Release buffered requests through normal deduplication after activation. Keep independent history access available during permission repair.
5. For a failed rollout, stop distribution and issue a corrective build signed with the same key and a higher code. It must understand both the original snapshot and any activated target generation. Do not rely on downgrading or reinstalling.

## Release evidence required

On disposable devices install the verified old release, populate settings, INI, completed and unfinished stories, external books and grants. Record synthetic expected values and book digests. Exercise each supported ABI and universal transitions, minimum and target APIs, and representative older schemas. Use a protected signed candidate in a controlled environment.

```sh
sha256sum old.apk
apksigner verify --verbose --print-certs old.apk
apksigner verify --verbose --print-certs candidate.apk
aapt2 dump badging candidate.apk
adb install old.apk
# Populate fixtures before replacement.
adb install -r candidate.apk
adb shell am start -n eu.schnuff.bofilo/.MainActivity
```

Check signer, package, code and ABI before installation. Repeat with share as first entry, worker wakeup, denied notifications, unavailable provider, interrupted migration and restored backup. Require one installed production package, unchanged application UID during ordinary replacement, matching inventory and bytes, working launcher and external actions, no duplicate writes and successful subsequent EPUB update. Run [all acceptance cases](delivery.md). Archive sanitized evidence per artifact. A synthetic same-key test pair can run in ordinary CI but cannot replace the production-signed upgrade rehearsal.
