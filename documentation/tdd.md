# Test-first development

The initial scaffold has no production classes or launcher. Both flavor names reserve the browser choice. Neither browser is bundled yet. Version code 21 is for development only.

Build the shells and run the local tests from the project root.

```sh
./gradlew assembleGeckoDebug assembleWebviewDebug
./gradlew --continue testGeckoDebugUnitTest testWebviewDebugUnitTest
```

Initial red baseline per flavor: four manifest checks fail on missing components, ten behavior cases fail on absent test subjects. No test is skipped. EntryPointsTest inspects the shared source manifest only. Retain device-level intent checks in the upgrade plan.

For each change select a failing example, confirm its reason, add the minimum behavior, rerun both variants and refactor while preserving passing cases. Add a failing test before implementing any new requirement or bug fix. Never disable a test to pass CI.

BehaviorTest contains test-only contracts. As real classes become available replace the subject lookup for that contract with direct construction or register a thin test adapter in src/test/resources/META-INF/services using the fully qualified interface name. Production classes must not depend on test interfaces. Adapters only translate inputs and outputs. Confirm that assertions actually exercise production behavior before counting a case as green.

Start with StoragePolicy, then RoutingPolicy, DownloadQueue and LegacyImport. Add integration fixtures before implementing filesystem access, Android grants, database reads and browser lifecycle. Local policy tests alone cannot establish upgrade compatibility.
