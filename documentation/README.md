# BoFiLo reimplementation plan

Read [test-first development](tdd.md) before implementing any behavior.
See [the Material You UI plan](ui.md) for screen states, accessibility and device test gates.
Read [revised priorities and release gates](priorities.md) first. R1, L1–L3, Q3, I0 and B4–B5 are required for the first release. I1 and A1-list are follow-ups.


BoFiLo lets someone share a story from a browser, obtain an EPUB, update an existing copy and remove new-chapter marks. Its history doubles as a download queue. A user's library may exist independently of that history.

**Project boundary** — Build from scratch in an empty repository containing only this documentation directory. Recreate code, resources, build configuration, CI and tests independently. Historical paths and identifiers are provenance, never required source files. The compatibility contracts take priority over proposed improvements. The archived APKs are black-box test fixtures only. Production signing credentials remain external.

**Fixed constraints** — Deliver an Android app and use FanFicFare (FFF) for story handling and EPUB operations. Ship an in-place update to existing release installations with automatic, lossless migration of user data. Everything else, including language, UI toolkit, runtime boundary, browser, scheduler and data store, is open.

## Reading order for implementation agents

See [mandatory storage and browser adapters](platform-adapters.md) for runtime fallback, build flavors and the GeckoView lifecycle.

Start execution with the [implementation backlog](implementation-plan.md). Use the [technology matrices and YTDLnis comparison](technology-matrices.md) before choosing a stack.

1. [Drop-in compatibility](drop-in.md) fixes installation identity, entry points and upgrade gates.
2. [Current behavior and evidence](baseline.md) describes the source at Git revision `48f5e67`. Use it for characterization tests. Observations come from static inspection, without a device run or production database.
3. [Target design](design.md) defines proposed behavior, contracts and failure handling. Keep these semantics independent of technology choices. Explicit changes to the baseline require product review before release.
4. [Legacy data and migration](migration.md) specifies how to read existing installations, reconcile files and recover from interrupted imports. Read this before designing the new store.
5. [Decisions and delivery](delivery.md) lists experiments, dependencies and acceptance tests. Start with phase 0. Record decisions as evidence becomes available.

6. [Automation](automation.md) describes GitHub Actions, signing inputs, publication and Renovate.
7. [Upgrade regression](upgrade-test.md) defines both archived APK lanes and the storage-independent migration checks.

Within each task, identify the affected contracts and test IDs, add a failing example, implement the smallest complete flow and report which checks ran. Keep compatibility readers separate from new writes. Update the baseline only for new evidence about the old app. Record target changes in the design and tests together.

**Scope** — Include shared-library matching, standalone EPUB updates, external reader handoff, configurable retrieval and automated upstream delivery. Cloud synchronization itself remains with the user’s provider. Guided INI editing and author-page batches are planned extensions.
