# Mandatory platform boundaries and browser lifecycle

Applies to P02, P05–P10 and release checks. Keep implementation classes outside domain records, worker inputs and saved preferences. The following module names are proposals. Independent replacement and backend selection are requirements.

## Storage adapter selection at runtime

Use a LibraryAccess facade with DirectFiles and SafDocuments implementations. Both ship together. The facade owns resolution and exposes opaque folder and document handles. The coordinator owns conflict policy and the publication journal. Python receives private staged files only.

| Operation | DirectFiles | SafDocuments |
| --- | --- | --- |
| Open root and report capabilities | Verify authorized path, containment and actual access | Verify tree grant, provider availability and supported operations |
| Find and inventory | Direct child lookup, background directory scan | Indexed lookup, narrow child cursor |
| Observe | File events and generation reconciliation | Provider notifications when supported and generation reconciliation |
| Read and stage | Stream from verified file | Stream through content resolver |
| Publish and verify | Compare original, replace safely, reopen | Check grant and revision, use provider capabilities, verify actual URI and bytes |

1. Keep both references for the same selected folder when available. Prefer direct access when authorized and usable. A tree grant need not expose a path. Never derive paths from opaque provider IDs or equate roots by display name.
2. On direct access denial before writing, resolve the verified equivalent SAF handle. If absent, offer a tree picker and confirm the mapping. If neither works, retain the job and history. Treat offline storage and missing books separately from access denial.
3. Pin the backend during publication. After an uncertain write, reconcile via the journal before changing backend or retrying. Share a logical book lock across backend aliases. Revalidate identities after changing backend. Never scan both representations as separate libraries.
4. An explicitly shared EPUB may have only a document grant. Honor its scope and lifetime, persist only when offered, and request a new grant if needed. Do not silently redirect to the central directory.

**S1 gate:** Run L1–L3 through both adapters. Revoke direct access before lookup and halfway through a write. Test missing tree permission, same-name different roots, provider-only roots and restored direct access. Require one logical book and zero unintended writes.

## Browser adapter selection at build time

Provide browser-api, browser-gecko and browser-webview. Have the composition root bind exactly one implementation per variant. Proposed Gradle dimension browser with flavors gecko and webview. Example tasks are assembleGeckoDebug and assembleWebviewRelease. Depend on GeckoView and package its extension only in the gecko flavor. WebView uses the system component. Keep ABI splits and debug/release signing orthogonal. Preserve production application ID and legacy component names. Qualify artifact filenames by engine. Publish only one default production variant initially.

Persist only Standard or Browser per site. Keep engine-specific profiles private to the adapter. Switching builds preserves route preferences but may require fresh interactive login. Verify the webview APK lacks Gecko native libraries, extension assets and classes. Test both optimized builds and a same-signer higher-code engine switch.

| Browser contract | Semantics |
| --- | --- |
| start(request) | Return opaque interaction handle. Correlate attempt, request and navigation. |
| observe(handle) | Loading, needs user, page ready, failed, canceled or expired. Never persist HTML in job state. |
| attach(handle, host) | Present the existing live page on the UI thread, one host at a time. |
| detach(handle, host) | Remove only the matching presentation. Ignore stale host teardown after rotation. |
| cancel / dispose | Stop work, remove delegates, release UI and engine resources exactly once. |

The browser runs in the app process, separate from isolated Python workers. The coordinator owns live handles independent of activities. Use private IPC for an isolated worker, blocking only its request thread with a bounded wait. A retained browser session does not provide Android background execution rights. Use the execution host in [design](design.md).

## GeckoView evidence and decision

Mozilla documents [GeckoSession](https://mozilla.github.io/geckoview/javadoc/mozilla-central/org/mozilla/geckoview/GeckoSession.html) independently of a [GeckoView](https://mozilla.github.io/geckoview/javadoc/mozilla-central/org/mozilla/geckoview/GeckoView.html). In the inspected source, [open](https://github.com/mozilla-firefox/firefox/blob/4f8f30701bae255263db10dd41e299b5e62f8b20/mobile/android/geckoview/src/main/java/org/mozilla/geckoview/GeckoSession.java#L1872-L1885) initializes page-loading objects asynchronously on the UI thread. It takes a runtime and requires no parent view. [releaseSession and setSession](https://github.com/mozilla-firefox/firefox/blob/4f8f30701bae255263db10dd41e299b5e62f8b20/mobile/android/geckoview/src/main/java/org/mozilla/geckoview/GeckoView.java#L499-L590) separate session lifetime from presentation.

**Design decision:** remove the transparent browser bootstrap from the proposed startup path. The short Android share receiver may still be an activity for intent compatibility. Its sole responsibility is durable intake and acknowledgement. Loading a document and obtaining a DOM are distinct from painting pixels on a display. The APIs do not promise every page will execute identically without a surface, viewport or foreground app. Confirm against the pinned shipping version. Avoid treating setActive as a background execution guarantee.

### From cold request to visible interaction

1. On a browser-routed request, initialize or reuse one GeckoRuntime in the app process with application context on the main thread. Install the bundled extension once and await readiness. Create the session, register progress, navigation, crash and session-specific messaging delegates, open it and load the URI. No GeckoView or Activity is created by the worker.
2. Obtain the document via the scoped extension. Verify sender, request generation, frame and allowed final origin. A page-stop callback alone does not establish usable content. Distinguish delayed DOM updates, navigation errors and user challenges. Return validated content directly if ready.
3. On interaction required, retain the live session, suspend the matching request within its deadline and expose a notification and in-app action. Use an explicit immutable activity PendingIntent carrying only an opaque ID. Respect [Android background launch restrictions](https://developer.android.com/guide/components/activities/background-starts). Never open a UI unprompted.
4. The user opens the interaction screen. Resolve the ID against an outstanding request. On the UI thread create a visible GeckoView with the activity context, for example inside Compose AndroidView. Call view.setSession(existingSession). Do not open a second session, reload the URL, render saved HTML or copy cookies. Present origin, cancel and retry actions.
5. On rotation release the old view with releaseSession before attaching the new one. On completion deliver a single validated response to the waiting caller. Detach the view, close the session when no longer needed and dismiss the notification. Closing the screen alone never signals success. A stale ID after process death offers a fresh attempt. Never claim restoration of a live challenge.
6. WebView must meet the same public contract using its own view lifecycle. It has no equivalent detachable GeckoSession. Test view ownership, context cleanup and reattachment independently. If a page needs a foreground display, surface a user-initiated visible continuation with a bounded timeout.

### G1 gate before adopting the viewless path

Run on API 26 and target API with the exact packaged engine in an optimized APK. Use controlled synthetic pages and record timings, lifecycle events and navigation IDs without page content. 

* Start from a scheduled worker in a cold process without a resumed activity. Separately test a share followed immediately by returning to another app, screen off and normal foreground operation.
* Compare static HTML, deferred JavaScript, redirects, layout-dependent content and an interactive test page. Record document visibility, viewport and callback completion. Compare with a visible control run.
* Put a random marker in page memory before the interaction. Attach the visible view from the notification, rotate and complete a manual action. Assert the same marker and navigation, no second initial request and one result. Repeat with notifications disabled using the in-app action.
* Exercise renderer crash, process death, cancellation, timeout, late replies and an unrelated queued site. No leaked activity, stale completion or indefinitely blocked worker is acceptable.
* If only the visible control succeeds, classify the site as requiring interaction and measure the actual failing step. A transparent startup activity is not a general remedy. Record any version-specific workaround only after a reproducible comparison.
