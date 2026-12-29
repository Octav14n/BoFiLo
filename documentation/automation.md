# GitHub automation and release engineering

## Active v2 workflow

The Android workflow builds debug, release and instrumentation APKs for both flavors on pull requests and pushes to master. Only master pushes publish the signed universal Gecko variant and SHA256SUMS as a GitHub prerelease at the triggering SHA. Debug builds stay in Actions artifacts. Signing is isolated from Gradle and PRs. Retain the five original signing secrets listed below. The built-in GitHub token needs contents write for releases. The old TOKEN and branch writeback are unnecessary.

Android code = 1000 + [GitHub run number](https://docs.github.com/en/actions/reference/workflows-and-actions/variables), name = 2.0.CODE. PRs can leave gaps. A rerun retains its code and cannot overwrite a published tag. Do not republish stale runs after newer releases. Keep the workflow identity stable. Before resetting or replacing it increase the offset above every previous release code. [Concurrency queue](https://docs.github.com/en/actions/how-tos/write-workflows/choose-when-workflows-run/control-workflow-concurrency) serializes master runs. Local development defaults to code 21.

Use [the Gradle version catalog](https://developer.android.com/build/migrate-to-catalogs) for plugins and Android libraries. Renovate monitors Gradle, wrapper, Actions and the TestPyPI pin in app/requirements.txt. Enable the hosted Renovate app on the repository and keep master as default branch. The Python pin is preparatory until the engine is integrated. Do not publish this development shell to existing users as a usable upgrade.

During RED, unit test failures are advisory. Device tests are compiled only. Before distribution remove continue-on-error, add the signed device gates and remove the preview warning only after signed upgrade acceptance. The following legacy details are historical.


Read [revised priorities and release gates](priorities.md) first. R1, L1–L3, Q3, I0 and B4–B5 are required for the first release. I1 and A1-list are follow-ups.


Historical configuration at revision `48f5e67` in Octav14n/BoFiLo. This inventory is sufficient to reconstruct the intended delivery process without retaining the old workflow or build scripts. Hosted settings, installed apps, branch protections, secret availability and actual job permissions cannot be inferred from repository files.

## GitHub Actions as configured

The sole workflow, `.github/workflows/android.yml`, is named **Build & Publish Debug APK**. It publishes both variants. Pushes to `master` and manual workflow_dispatch runs trigger the same chain. No pull-request trigger, branch restriction on manual runs, explicit permissions, concurrency group, environment approval, test, lint or upgrade job is declared. All three jobs use ubuntu-latest.

### 1. apk — Generate APK

1. actions/checkout@v6, actions/setup-python@v6 with Python 3.13, then `python -m venv venv`. actions/setup-java@v5 installs Zulu JDK 17. Create local.properties, run gradle/actions/setup-gradle@v4 and make gradlew executable.
2. Decode the signing store to the checkout's parent directory, verify it with `sha256sum -c`, then append the absolute releaseStoreFile path and three signing properties to gradle.properties. The release signing configuration is conditional on releaseStoreFile. It enables v2, v3 and v4. The publication glob includes APKs only.
3. Run `./gradlew assembleRelease --stacktrace` followed by a separate `./gradlew assembleDebug --stacktrace`. Release minification is enabled with obfuscation disabled and download callbacks kept. Release tasks enable ABI splitting plus universal output. Standalone debug builds produce a single APK.
4. actions/upload-artifact@v7 uploads `app/build/outputs/apk/debug/BoFiLo*.apk` as apkDebug and `app/build/outputs/apk/release/BoFiLo*.apk` as apkRelease.

Historical build inputs include Gradle 9.9.4, Android Gradle Plugin 9.5.3, JVM 17, KSP 2.3.6, Chaquopy 17.2.0 and Python 3.13. The build looks for venv/bin/python. Python requirements include a local apsw package, FanFicFare 4.63.0 and unpinned Pillow. GeckoView uses a dynamic `+` version from Mozilla's Maven repository. Re-evaluate these dependencies in the new design. The old local package is unavailable after the reset.

### 2. release — Release APK

Depends on apk. Download both artifacts into the working directory via actions/download-artifact@v8. Generate a tag using runner time in `CIBuild_YYYY.MM.DD_HH-MM` format and list APKs. softprops/action-gh-release@v3 uses the TOKEN secret as GITHUB_TOKEN to publish `./BoFiLo_*.apk` to a GitHub prerelease named PreRelease. Generated release notes and fail_on_unmatched_files are enabled. The workflow does not explicitly bind target_commitish or check the complete variant set. No store upload is defined.

### 3. versioning — Increase Version

Depends on apk and release. A new actions/checkout@v6 checkout increments the numeric VERSION_BUILD line in app/version.properties with GNU sed, commits as github-actions[bot] with email `41898282+github-actions[bot]@users.noreply.github.com` and message `Increase Version [skip ci]`, then runs git push. This job relies on checkout credentials and repository write access. A push failure can happen after publication.

### Version behavior

* At the inspected revision VERSION_BUILD is 244. The Android versionCode comes from decimal environment variable `bofilo_gVersionCode`, default 10. The workflow sets no override. versionName combines that code, a dot and the build counter padded to at least four digits. Archive base is `BoFiLo_v<versionName>`.
* The old build computes the name before incrementing the file when an assemble task is ready. Two separate invocations share a workspace. Starting at 244 yields release 10.0244 and debug 10.0245. The fresh versioning checkout commits only one increment. The [reference prerelease](https://github.com/Octav14n/BoFiLo/releases/tag/CIBuild_2026.12.21_20-30) contains these names with arm64-v8a-release, x86_64-release, universal-release and debug suffixes ending in .apk.
* Neither counter commits nor timestamp tags advance Android versionCode. Concurrent runs can race on the branch or minute-level tag.

### External inputs to preserve before resetting the repository

| Legacy Actions secret | Purpose |
| --- | --- |
| SIGN_KEYSTORE | Base64-encoded original release keystore, decoded as ../keystore.jks |
| SHA256SUMS | Checksum input naming the decoded file for sha256sum verification |
| RELEASE_STORE_PASSWORD | Store access, same-named build property |
| RELEASE_KEY_ALIAS | Existing release signing entry, same-named property |
| RELEASE_KEY_PASSWORD | Signing entry access, same-named property |
| TOKEN | GitHub release publication credential |

Verify continued authorized access to the original signing material and independent secure backup before cutover. Keep values outside documentation, source, caches, artifacts and logs. A new repository needs separately provisioned access. Retain the release channel and tag history for users and fixture discovery.

## Renovate as configured

The root renovate.json declares the schema at https://docs.renovatebot.com/renovate-schema.json and extends `config:recommended`. Exactly one local package rule combines the following conditions.

| Property | Value |
| --- | --- |
| matchUpdateTypes | minor and patch |
| matchCurrentVersion | `!/^0/` |
| automerge | true |

The negative regular expression checks the **current version string** for a leading zero. For example, 1.2.3 to 1.3.0 or 1.2.4 qualifies. 0.9.0 to 0.9.1 and 1.2.3 to 2.0.0 receive no automerge authorization from this rule. The expression is a textual prefix test. Inspect resolved versioning for nonstandard formats. The rule has no package, manager or platform restriction. No local schedule, grouping, dashboard override, reviewer policy or explicit required checks are configured. Preset and hosted settings still apply. See [Renovate matching](https://docs.renovatebot.com/configuration-options/#matchcurrentversion) and [automerge](https://docs.renovatebot.com/configuration-options/#automerge).

No Renovate runner is declared in Actions. Verify installation, repository access and resolved configuration separately. A merge to master can trigger signing and publication. The historical workflow provides no pre-merge verification for this path.

## Proposed replacement gates

1. Rebuild automation from scratch. On pull requests run deterministic tests, dependency checks, migration fixtures, synthetic signed upgrades and optimized bridge smoke tests without production secrets. Pin build inputs and record resolved FFF, renderer, runtime and tooling versions.
2. Require those checks before merge. Validate Renovate configuration and dry-run dependency discovery for the chosen stack. Test representative minor, patch, major and 0.x proposals. Require human review for runtime, FFF, renderer, migration and signing-sensitive changes even when the old rule would allow automerge.
3. Permit production signing only for a trusted, reviewed revision. Serialize publication, allocate a monotonic code once, use the same release metadata across variants and bind a unique tag to that revision. Isolate signing from untrusted builds and verify the [release certificate](drop-in.md) independently.
4. Stage all expected APKs privately. Reject missing, unsigned, incompatible or mislabeled outputs. Run the signed upgrade rehearsal before public distribution. Publish the exact tested bytes with checksums, revision, version and release notes. Clearly distinguish the debug package. Keep recognizable release asset suffixes.
5. On retry compare existing tag, revision and artifact digests. Never silently replace different public bytes or reuse a published code. Keep the release ledger independent of source-file increment commits. Test failed upload, duplicate run and failed signing paths before enabling unattended publication.

The replacement uses [R1](priorities.md) for FanFicFare. Confirm TestPyPI selection in bot logs and installer provenance. No scheduled GitHub Actions polling or separate stable channel is planned.

## Release security checklist

* Configure [GitHub environment protection](https://docs.github.com/en/actions/reference/workflows-and-actions/deployments-and-environments) for release-signing. Allow only the master branch, excluding tags. Store the five signing inputs there and remove repository-level duplicates after confirming a protected backup. Existing secret values cannot be copied out of GitHub. Re-provision from the secure originals. Verify the signing certificate before retiring any prior configuration. No manual gate is required for automatic master builds.
* Restrict pushes to trusted maintainers. Require review of workflow and build changes where possible. Keep default token permissions read-only, enable secret scanning and push protection where available. Check other workflows before revoking the legacy TOKEN. Never use production credentials in pull-request tests. See [GitHub secure use](https://docs.github.com/en/actions/reference/security/secure-use).
* Build receives no signing inputs. Signing runs without repository token permissions, checks package and version before decoding the key, then verifies the certificate in a separate step. Publication receives only the signed APK and checksum. The checksum detects transfer errors. It cannot establish trust in the build source. Keep all test fixtures synthetic, including logs and screenshots.
* App backup is disabled for this scaffold. Before storing real credentials use private no-backup storage, verify device-transfer behavior and implement the protected recovery path in priorities.md. Android cleartext traffic is disabled. Enforce transport policy separately for Python and other native networking. See [Android backup behavior](https://developer.android.com/identity/data/autobackup).

## Production signing rehearsal

Before the first master push of the v2 workflow, set the repository Actions **variable** BOFILO_SIGN_ONLY to true. This suppresses the signed artifact upload and publication on pushes. It has no effect on the legacy workflow. Once the new workflow is on master, Actions → Android → Run workflow → master always performs a signing rehearsal regardless of that variable. Other branches cannot sign. Check the build and sign jobs, the certificate verification summary and the skipped publish job. Only synthetic tests and unprivileged build outputs belong in the build job.

Remove the variable when ready to resume publication on subsequent master pushes. A rehearsal checks effective secret values, not whether GitHub resolved them from the environment or repository. It does not exercise release write permissions. A manually dispatched run must never publish.
