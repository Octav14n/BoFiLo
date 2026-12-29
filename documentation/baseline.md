# Current behavior and evidence

Paths below are relative to app/src/main. Kotlin paths start at java/eu/schnuff/bofilo. These names identify evidence only.

## Entry and presentation

| Surface | Observable contract | Evidence |
| --- | --- | --- |
| Android share target | ACTION_SEND or `eu.schnuff.bofilo.action.download`, MIME `text/plain`, string Intent.EXTRA_TEXT. The whole string goes to scheduling. A brief message acknowledges scheduling and the share activity closes. | AndroidManifest.xml, ShareUpdateActivity.kt |
| External marker removal | `eu.schnuff.bofilo.action.unnew` with a URI string in EXTRA_TEXT. No MIME filter on this action. | ShareUnNewActivity.kt |
| Main screen | First observation reschedules unfinished entries. The floating button reads the first plain-text clipboard item on tap. | MainActivity.kt |
| Story list | Title and URL, waiting indicator, active chapter count with unknown-total fallback, force tint on supported versions, final maximum. Actions restart, force, remove marks and delete history. Missing association prevents marker removal from the row. | ui/StoryView.kt, MainActivity.kt |
| Global actions | Open settings, clear story rows, show browser, close console. Console visibility follows settings and output. Removing rows does not explicitly delete EPUBs or cancel workers. | MainActivity.kt, persistence/storylist/StoryListViewModel.kt |

## One normal update

1. `download/StoryDownloadService.kt` reuses a URL row or creates it, clears finished when needed and sets the force flag. A unique WorkManager request keeps existing work. The worker repeatedly reads oldest unfinished rows first. The list shows unfinished first and newest first within each group. Foreground notifications show title or URL and chapter progress.
2. The worker runs Python through Chaquopy with the app cache as working directory. It reloads a changed private personal.ini. `download/StoryDownloadHelper.kt` first tries the associated document, stages an existing EPUB locally and supplies its name to FFF. Otherwise it starts with the URL. On a generated filename callback it can still find and stage an exact child of the source folder, falling back to the destination folder when no source is set. This lookup can establish a URI.
3. python/helper.py loads FFF's defaults and passes personal configuration to the CLI. requirements.txt pins 4.63.0. Normal mode uses `--update-epub`, forced mode uses `-U --force`. Both use `--non-interactive --progressbar` and optionally `--save-cache`. Treat these as comparison inputs when testing a different FFF version.
4. Adapter and story wrappers report the adapter URL, title, filename and chapter counts. URL replacement removes and reinserts a row. Zero chapter callbacks are ignored by the Android helper. Standard output and errors feed the console. Adult confirmation depends on settings. Interactive login is unsupported and the helper directs users to personal.ini.
5. The Python wrapper signals success on normal CLI return and failure on caught exceptions. With success and a destination, the helper checks positive complete counts, nonempty staging file and modification time against the original before writing. It updates an original **in place**, even in a separate source folder, or creates an EPUB in the destination. `download/StoryWriteService.kt` copies bytes, requests scanning for file paths and deletes successful staging files. It does not record the newly created URI.
6. Existing-file writes can be asynchronous. The helper marks a row finished even when checks skip the write or the failure branch runs. Failure **or no destination** clears the association and attempts to delete the staged file. The copy loop retries exceptions indefinitely.

Marker removal runs separately via `download/StoryUnNewService.kt`. It copies the selected document into cache, invokes FFF with `--unnew` and copies back. A history row is optional. Shared working directory, global Python hooks and same-name staging files create potential interference across operations.

## Browser-assisted retrieval

In helper.py, adapter-domain selection and request URL prefix checks both affect routing. Intended sites include www.fanfiction.net, archiveofourown.org, www.royalroad.com and www.literotica.com. The Literotica adapter check includes a scheme unlike the others. Verify actual routing with fixtures before claiming coverage. Other traffic uses FFF's normal fetcher.

`download/StoryDownloadGeckoHelper.kt` uses a shared JavaScript-enabled desktop GeckoView session with optional user-agent override. The extension forwards rendered HTML and challenge messages. The helper launches GET only, polls a shared queue, ignores the supplied page URL when consuming HTML and has no overall deadline. A challenge message or a particular no-JavaScript body triggers a notification. CaptchaActivity exposes the session to the user. There is no general browser transport contract for POST, headers or binary responses.

For data layout and discrepancies between stored values and behavior see [migration](migration.md).
