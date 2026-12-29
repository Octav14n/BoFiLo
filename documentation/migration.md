# Legacy data and migration contract

## Locate the installation

Build configuration declares release ID `eu.schnuff.bofilo` and debug suffix `.debug`. Resolve private locations through the installed app's context. Keep release and debug fixtures separate. Require an in-place upgrade following [the compatibility contract](drop-in.md). Do not require an intermediate release, uninstall, data clearing or manual export.

The manifest enables backup. backup_descriptor.xml includes shared preferences, files/personal.ini and databases. Treat restored data as potentially incomplete. External books, provider access and transient cache contents require independent checks.

## SQLite inventory

Logical database name `word_database`, normally `databases/word_database`. Room version 3, schema export disabled. See AppDatabase, story entity and DAO and directory index. The following is a logical reconstruction. Verify actual column metadata against release samples before shipping.

### story_list_item

| Column | SQLite type | Nullable | Interpretation and target mapping |
| --- | --- | --- | --- |
| url | TEXT PK | no | Exact current row identity. Keep raw string and provenance. May already be an adapter URL. |
| title | TEXT | yes | Display hint. May contain an exception message. Retain verbatim, allow URL fallback. |
| uri | TEXT | yes | Serialized document reference. Preserve raw value, initially unverified. |
| progress | INTEGER | yes | Last observed chapter count, Android Int. Keep as historical snapshot. |
| max | INTEGER | yes | Last reported total, Android Int. Preserve unknown separately from zero. |
| finished | INTEGER | no | Boolean 0 pending, 1 terminal with unknown outcome. Constructor default false. |
| created | INTEGER | no | Signed Long Unix milliseconds. Creation, start and URL replacement can reset it. Use for legacy ordering, never infer original download date. |
| forceDownload | INTEGER | no | Boolean, default false in code. Carry pending intent only for unfinished rows. Preserve terminal values as provenance. |

Version 1 has the first seven fields according to the migration chain. Version 2 adds `file_wrapper_cache_item` with TEXT NOT NULL columns `childId`, `parentUri`, `filename` and ordered composite primary key (childId, parentUri). Version 3 adds `forceDownload INTEGER NOT NULL DEFAULT(0)` to story_list_item. A fresh schema need not have the upgraded SQL default. Do not rely on column order or constructor defaults in SQL. Discard the directory index and rebuild on demand from accessible providers. Ignore framework bookkeeping tables.

Read PRAGMA user_version and table_info for each expected table on a consistent snapshot. For versions 1 and 2 use the projection below. For version 3 replace the constant expression with the stored column.

```sql
SELECT url, title, uri, progress, "max", finished, created,
       0 AS forceDownload
FROM story_list_item
ORDER BY finished ASC, created DESC, url ASC;
```

The URL tie-breaker is proposed for deterministic import. The old queue uses created ascending. URL conflicts can already have replaced earlier data. Missing historical aliases cannot be reconstructed reliably. The old first-screen reschedule can reset forced mode. Use the actual snapshot.

## Preferences and files

Default Android SharedPreferences, normally `shared_prefs/<applicationId>_preferences.xml`. Read typed values and track absence independently of defaults. Sources include Constants, Settings, preference UI and SettingsActivity.

| Key | Type and absent value | Migration |
| --- | --- | --- |
| pref_default_directory | string, absent | Output directory reference |
| pref_default_src_directory | string, absent | Optional search directory, otherwise use output |
| pref_default_src_directory_enabled | boolean, false | Controls picker availability. Old worker uses a stored source even when disabled. Preserve both fields and request a choice on mismatch before writing. |
| pref_is_adult | boolean, false | Preserve explicit preference. Missing or invalid means false. |
| pref_show_console | boolean, true | Diagnostic panel preference |
| pref_save_cache | boolean, false | FFF cache option, independent of EPUB storage |
| pref_cache_saf | boolean, false | Directory lookup optimization. Retain preference as a hint only. |
| pref_webview_ua | string, "none" | Runtime override, absent from current preference screen. "none" means engine default. Review compatibility before applying. |
| pref_dev_personalini | action | Import button. Read the actual file separately. |

* `filesDir/personal.ini` is a private copy of a selected document. Preserve exact bytes, comments, unknown sections and line endings. Protect as potentially containing credentials. Validate with the selected FFF version in isolation before activation. On parse failure retain the original and request correction. Never log contents or silently replace it with defaults.
* Directory selection takes persistent read/write access to the picked tree and stores a **child-documents listing URI** built from the tree ID. It can later store a `file://` URI instead. Preserve encoded strings. Distinguish tree, listing and individual document URIs. Compare provider authority and tree identity with actual grants, resolve through the provider and test capabilities. Never infer filesystem paths from opaque document IDs.
* External EPUBs are user data. A null story URI is common even after successful creation. A stored URI may be stale, inaccessible or shared. Verify a readable book's embedded source identity where available. Offer explicit relinking for missing or ambiguous matches. A filename alone cannot authorize overwriting. Leave unrelated books untouched.
* Cache may contain staged EPUBs, partial files and FFF caches. Do not adopt them automatically. Offer recovery of validated orphan copies separately before cleanup. Do not replay old scheduler data, browser profiles, cookies, logs or live progress objects. Reconstruct intent from story rows.

## Restartable import

1. **Fence writers.** Before ordinary startup or old work dispatch, block enqueue and legacy restart logic. Drain or isolate running writes. Take a consistent SQLite snapshot including committed WAL data using database facilities. Copying just the main file while live is unsafe. Snapshot preferences and configuration under the same barrier. Keep protected originals unchanged.
2. **Inspect.** Distinguish a clean install from partial restore. Inventory each source independently. Stop incompatible database import on unknown versions, corruption or missing required columns. Preserve evidence and expose recovery. Never use destructive schema fallback. Missing optional index data only needs a rebuild.
3. **Stage.** Assign a persistent import ID to the snapshot. Record one outcome per (import ID, exact URL) atomically with the target record. Import valid rows without network access. Quarantine invalid identities or flags with their raw data. Preserve anomalous counts but hide misleading percentages. Keep differing records that resolve to the same identity for review. Never replace newer target edits on replay.
4. **Map.** For finished=1 create legacy history with outcome unknown, no scheduled work. For finished=0 stage one paused normal or forced job, ordered oldest first. Reset live progress on actual restart. Imported associations have separate access states. Migrate settings and configuration once with independent checkpoints.
5. **Reconcile.** Account for every source row as imported, quarantined or awaiting conflict resolution. Count inaccessible documents separately. Compare raw values, settings presence and private file bytes. Present counts, missing permissions, source conflicts and pending jobs. Permit history access even if a provider is offline.
6. **Activate.** Commit a single active generation marker after verification. Only then allow scheduling. Resume reviewed pending jobs once prerequisites and user confirmation are satisfied. Deduplicate by imported job ID across recreation. A crash before activation resumes staging. A crash after activation only reconciles outstanding work.
7. **Recover.** Before activation, abandon a failed generation and retry from the preserved snapshot. Afterwards freeze writes and export new changes before any rollback. Switching stores cannot reverse external document edits. Use the publication journal for those. Retire protected snapshots only after acceptance and a documented retention decision.

Example fixture — v3 row `("https://example.org/s/7", NULL, NULL, 2, 8, 0, 1700000000123, 1)` in projection order yields one paused forced job with historical 2/8, no verified book and the exact millisecond timestamp. Restarting import twice yields the same job. Changing finished to 1 in an independent fixture yields history only.
