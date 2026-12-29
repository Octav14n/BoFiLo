# Proposed target design

Read [revised priorities and release gates](priorities.md) first. R1, L1–L3, Q3, I0 and B4–B5 are required for the first release. I1 and A1-list are follow-ups.


The application coordinates user intent, work and durable files. FFF owns site adapters, story metadata, chapter processing, EPUB generation, updates and removal of new-chapter marks. Android supplies entry points, document access, lifecycle and user interaction. Keep framework objects outside domain contracts.

## State and ownership

| Record | Minimum information | Invariant |
| --- | --- | --- |
| Story | stable ID, submitted URL, aliases, optional canonical URL and title, ordering timestamp, optional book link | A canonical URL event never changes the stable ID. |
| Book | opaque reference, display name, provider capabilities, verified identity, revision evidence, access state | A reference can outlive permission. Recheck before writing. |
| Job | ID, optional story ID, optional book ID, operation, enqueue time, effective settings revision, state, attempt, outcome | Download requires a story. RemoveMarks requires a book. Force belongs to one job. |
| Attempt | job ID, generation, owner, phase, last chapter snapshot, interaction deadline, error category | Only the current owner can advance state. |
| Publication | operation ID, expected original revision, staged content digest, recovery copy, actual target reference, commit status | Recovery can distinguish a completed write from an unstarted one. |
| Settings | output, optional enabled source, consent and diagnostics flags, retrieval options, private configuration reference | Snapshot at attempt start. Recheck revoked access and consent before continuing. |

Store durable facts separately from live console output, browser sessions, staging handles and rebuildable indexes. Keep legacy provenance as described in [migration](migration.md). Display unfinished stories first, then history, newest activity first per group. Claim eligible jobs oldest first with a stable tie-break. Start with one active FFF invocation across all operations until isolation tests justify more.

## Contracts

These are logical requests and results. Choose call, message or process boundaries during implementation.

| Boundary | Inputs | Outputs and obligations |
| --- | --- | --- |
| Intake | share, paste, row action or explicit document action | Validated command or actionable rejection. Confirm external document mutation. |
| State store | enqueue, claim, compare-and-advance, resolve alias, commit publication, import | Atomic changes, uniqueness and observable snapshots. Reject stale generations. |
| Execution host | wake request, job ID, stop signal | Claim durable work, expose foreground progress, reconcile interruption. Multiple wakeups are safe. |
| Book access | resolve reference, list candidates, stage, validate, publish, recover | Capabilities, isolated local input, actual output reference or typed error. No domain assumption of a path. |
| FFF adapter | operation, URL or staged EPUB, isolated workspace, configuration snapshot, retrieval callback | Identity, title, proposed filename, counts, diagnostic and interaction events. Exactly one classified result. |
| Retrieval | request ID, attempt ID, method, URL, required response type, deadline | Ordinary FFF retrieval, rendered document with final URL, user interaction or explicit failure. |
| Presentation | snapshots, action availability and transient events | Render screens and notifications. Send commands without owning running jobs. |

## Scheduling and state transitions

* Trim surrounding whitespace. Accept one unambiguous supported web URL. Ask for correction on empty, mixed or multiple inputs. Preserve meaningful query and path components. Let FFF establish identity.
* Persist before acknowledging. Coalesce identical pending commands. Upgrade queued normal work to forced on explicit request. A normal duplicate never clears force. During a running normal job, offer one forced follow-up. Serialize writes affecting the same document even across aliases.
* On canonicalization, attach the alias atomically. If two stories converge, merge only compatible links and work. Pause for review when verified books differ. Never silently drop an association.
* Reconcile pending work on launch and after worker exit. Make the final queue check and wakeup obligation durable so a concurrent enqueue cannot be lost.

| From | Event | Next state and side effect |
| --- | --- | --- |
| Queued | claim | Preparing, reserve workspace and validate prerequisites |
| Preparing | ready | Running, invoke FFF |
| Preparing or Running | permission, configuration, identity or challenge needed | WaitingForUser, expose reason and action |
| WaitingForUser | resolved | Resume matching live request or requeue a fresh attempt if context expired |
| Running | verified no change | Unchanged, preserve existing link and bytes |
| Running | candidate produced | Validating, inspect output |
| Validating | valid and destination unchanged | Publishing, persist write intent |
| Publishing | verified readback | Saved, commit actual reference and result together |
| Any pre-publication phase | cancellation | Canceled, release resources and keep original |
| Any active phase | transient failure | RetryWaiting with bounded backoff, then Queued or Failed on exhaustion |
| Any active phase | permanent error | Failed with reason and recovery action |
| Publishing | interruption, cancellation or uncertain write | Reconcile before retry, failure or cancellation |

Proposed starting policy for tests is three total attempts with 10 and 60 second retry delays, a 60 second rendered-page deadline and five minutes for manual challenges. Tune from device measurements. Missing permissions and invalid configuration require user action. A timed-out challenge releases the engine and remains resumable by a fresh request. Never retry a write with unknown effects. On process loss invalidate old callbacks, reclaim abandoned attempts and recover publications first.

## Book workflows

1. **Resolve.** Require an output folder only for new books. Allow explicitly selected writable EPUBs anywhere. Check the linked book first. On missing access offer reconnect. Without a link, use the shared identity and filename index in the central library. Support lookup before FFF decides whether to update, via a metadata phase or a synchronous callback. Check embedded identity or request confirmation. Resolve collisions before selecting a write target.
2. **Stage.** Copy a verified existing book to a unique private workspace. Record its revision. Reject unsafe names, insufficient space and incomplete copies. Run ordinary or forced FFF update against the staged book or URL. Force changes the FFF update policy only. For RemoveMarks stage the specified book and invoke FFF's unnew operation without requiring an output folder.
3. **Classify.** Distinguish changed, explicitly unchanged, interaction required, canceled and failed. Test the chosen FFF version's no-update signals. An ambiguous return with no valid output requires diagnosis. Chapter counts, timestamps and normal CLI return alone cannot establish success.
4. **Validate.** Check readable EPUB structure, package document, expected content and story identity where available. Compare with the staged input. Reject unexpected empty or truncated output. Keep the original unchanged on failure.
5. **Publish.** New books go to output with MIME `application/epub+zip`. Updates and marker removal target the verified original, outside the library only on explicit document operations. Recheck its revision. Prefer atomic replacement where supported. Otherwise preserve a verified recovery copy before any overwrite. If safe restoration is unavailable, offer a separate copy or stop. Capture provider-assigned names and references.
6. **Recover.** Reopen and compare with staged bytes before committing Saved. After a crash, matching target bytes allow finalization without rewriting. An unchanged original permits retry. Divergence requires review or explicit restoration. For ambiguous new-file creation locate the recorded candidate before creating another. Clean only owned temporary files after resolution.

## Browser and interaction

Prefer normal FFF retrieval where sufficient. Configure rendered retrieval per exact origin and tested request type. Preserve request semantics or return unsupported. Never translate a body-bearing request into navigation. Validate final origin and correlate responses with the active attempt, request and navigation. Ignore stale frames and unrelated pages.

Show the requesting site and a route to the same live session from the app and notification. Let the user handle challenges directly. Offer retry and cancel. Resume only after a matching usable page arrives. Keep an in-app route when notifications are unavailable. Define session lifetime and clearing behavior before shipping. Keep credentials, cookies, HTML and private configuration out of diagnostics.

## User experience and intentional changes

* Empty history explains folder selection, sharing and explicit paste. Show title or URL, status text, force mode, chapter counts when known and distinct saved, unchanged, failed and legacy-unknown states. Use text alongside color and announce meaningful state changes to assistive technology.
* Offer retry, forced update, remove marks, reconnect, cancel and forget where applicable. Explain unavailable actions. Confirm bulk clearing and resolve active jobs before forgetting. Forgetting removes history only. Keep the browser accessible during interaction and the optional console bounded and redacted.
* Settings show effective source and output, access status, configuration import and validation, adult confirmation defaulting off and diagnostic options. Honor source disablement after resolving legacy conflicts. Require explicit confirmation for external document operations.
* Relative to the baseline, require destination setup, preserve links on failure, record new output references, bound waits, distinguish successful publication and protect against ambiguous overwrites. These changes prioritize recoverability over exact reproduction of legacy failure behavior.
