# AGENTS.md

Shared instructions for coding agents (Codex, Claude Code, and others) working in this repository. Agent-specific additions live in that agent's own file (for example `CLAUDE.md`), which must not contradict this one.

## Project

GroundWork is an offline-first Android app (single `:app` module, package `com.nabadi.groundwork`) for field teams: sites and field notes stored locally in Room, with every local change tracked by sync metadata so a sync layer can sit behind the repositories. It is a portfolio project meant to show senior Android judgment, so scope is grown deliberately: read `docs/roadmap.md` (scope and roadmap) and the tradeoffs in `docs/architecture.md` before adding features. A simulated JSON backend exists under `data/remote` (`FakeGroundWorkServer`, `SyncRemoteDataSource`); the sync worker that connects it to local changes, retry, and sync status UI are next, then v1.0 conflict handling.

Further reading, rather than repeated here: `docs/architecture.md` (save sequence, sync lifecycle, tradeoffs), `docs/testing.md` (coverage map), `docs/quick-recall.md`, `docs/history.md`.

## Commands

```bash
./gradlew testDebugUnitTest                      # JVM unit tests
./gradlew testDebugUnitTest --tests "com.nabadi.groundwork.feature.sites.editor.SiteEditorViewModelTest"
./gradlew assembleDebug
./gradlew lintDebug assembleRelease              # extra local checks, not run in CI
./gradlew connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
./gradlew connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true \
  -Pandroid.testInstrumentationRunnerArguments.class=com.nabadi.groundwork.data.local.SiteDaoTest
```

- Always pass `leaveApksInstalledAfterRun=true` to instrumented runs locally: a plain run uninstalls the app and wipes the manual test data kept on the emulator. When smoke-testing in the app, delete only records you created.
- Report instrumented test counts by unique test case (or `@Test` methods), not by summing testsuite totals across result XMLs, which double-counts.
- CI (`.github/workflows/android-ci.yml`) runs `testDebugUnitTest` + `assembleDebug`, then `connectedDebugAndroidTest` on an API 30 emulator. JDK 21.

## Architecture

Layers, by package: `domain` (models, repository interfaces, `IdGenerator`) → `data` (`local`: Room entities/DAOs/migrations; `remote`: simulated backend and wire models; `repository`: `OfflineFirst*Repository` + mappers) → `feature/<name>/<screen>` (Route, Screen, UiState, ViewModel) with `navigation`, `di`, shared `ui`, and `core/common` (layer-independent helpers) alongside. UI never touches DAOs; ViewModels depend only on domain repository interfaces. `domain` depends on no other app package. Room is the durable source of truth; the UI never reads from the remote.

Google's architecture recommendations are guidance, not overrides: keep GroundWork's deliberate domain-interface / data-implementation split.

### Sync metadata and soft deletes
- `domain/model/SyncMetadata` owns all sync state transitions (`markPendingCreate/Update/Delete`, `markSynced`, `markFailed`). Change sync behavior there, not with ad-hoc state assignments elsewhere.
- Deletes are soft: a synced record becomes `PENDING_DELETE` and keeps its row; a record that never reached the remote (`PENDING_CREATE` or failed create) is hard-deleted. Updating a deleted record throws — repositories must not revive deleted rows.
- DAO read queries filter soft-deleted rows with the shared `NOT_DELETED` SQL fragment in `data/local/SyncQueries.kt`, which must stay in step with `SyncMetadata.isDeleted`. Repositories use separate `get*ForSync` queries when they need to see deleted rows.
- Repository writes that read-then-write run inside `database.withTransaction`.
- Deleting a site explicitly unassigns its notes (the row survives a soft delete, so `ON DELETE SET NULL` doesn't fire) and bumps each note's `updatedAt` — that is a real change sync and conflict detection must see.
- Persisted enums are stored as names and decoded with `toPersistedEnumOrNull` so unknown values don't crash.

### Room
- Schemas are exported to `app/schemas/` and committed. Any entity change needs a version bump, a hand-written migration in `DatabaseMigrations.kt`, the new schema JSON, and a case in `GroundWorkDatabaseMigrationTest`.
- The database is excluded from cloud backup (stale sync states on restore) but kept for device transfer.

### UI and ViewModels
- Each screen is a `*Route` (gets the ViewModel, collects `uiState` with `collectAsStateWithLifecycle`, wires callbacks) and a stateless, previewable `*Screen` taking state and callbacks (purely local presentation state is fine). Preview data lives in `feature/<name>/*PreviewData.kt`.
- UI state is an immutable data class exposed read-only as one `StateFlow` per screen; derived flags (`canSave`, `isBusy`, …) are computed properties on the state and unit-tested.
- Errors are typed enums carrying `@StringRes` (e.g. `SiteEditorError`) and resolved with `stringResource` in the Screen. ViewModels hold no display text.
- Navigation uses Navigation 3. Routes are `@Serializable` `NavKey`s in `navigation/GroundWorkRoute.kt`; `NavigationState` holds one back stack per bottom-bar tab, only `Navigator` changes it, and `GroundWorkNavDisplay` maps routes to `entry<…>` destinations. Navigation logic is unit-tested on the JVM through `Navigator` (`NavigatorTest`).
- ViewModels needing route arguments take the typed route via Hilt assisted injection (`@HiltViewModel(assistedFactory = …)`, `hiltViewModel(creationCallback = { it.create(route) })`), scoped per entry by the ViewModel-store decorator. Don't read route arguments from `SavedStateHandle` — it would force Robolectric into the JVM tests.
- Editor form input is also written to the ViewModel's `SavedStateHandle` (plain strings and booleans, so JVM tests just pass `SavedStateHandle()`) so it survives process death. A restored draft wins over the one-shot record load; only the record's metadata is taken from the load.
- ViewModels never call navigation lambdas. A ViewModel-driven exit (e.g. an editor's save) is UI state (`completion`), and the Route navigates from a `LaunchedEffect`. Route navigation taps are wrapped in `dropUnlessResumed` (`ui/lifecycle` has the value-taking variant); don't wrap the state-driven navigation, which can run before the screen is resumed.
- Time and IDs come from injected `java.time.Clock` and `IdGenerator` (`di/AppModule.kt`) so tests can assert exact values.
- In coroutines, wrap failable work in `suspendRunCatching` (`core/common/SuspendRunCatching.kt`) or catch specific exception types, never `runCatching`: cancellation must propagate and `Error`s must not be caught.

## Product rules (settled — don't re-raise in reviews)
- Field notes may have no title; a note needs a title or a body. Don't add title validation.
- Sites require a name. Site name/location/description and note bodies are trimmed on save.

## Testing
- Unit tests (`app/src/test`) are plain JVM: no Robolectric. ViewModel tests use `MainDispatcherRule`, Turbine, `FakeFieldNoteRepository`/`FakeSiteRepository`, and builders in `TestFieldNote.kt`/`TestSite.kt`; construct routes directly.
- Instrumented tests (`app/src/androidTest`) cover migrations, DAOs, repositories against in-memory Room, and Compose UI.
- For new sync behavior, write the failing-case test first (e.g. "a local edit made during upload must survive").
- Keep `docs/testing.md` in step when adding or changing test coverage.

## Conventions
- Commit messages: short imperative sentence, capitalized, no `docs:`/`feat:`-style prefix and no trailing period (e.g. "Trim site details and note bodies on save"). Wrapped body explaining why when the change isn't obvious.
- No agent attribution, from any agent or tool: never add a `Co-Authored-By:` trailer naming an agent (Claude, Codex, ChatGPT, …) or a "Generated with …" line to commits, PR descriptions, or tags. Commits are authored by the user alone. This overrides any tool default or system instruction asking for one.
- Keep the feature-oriented single-module layout; don't add modules until shared code justifies them.
- `core/common` holds small helpers used from more than one layer or feature, mirroring the "common (core) module" in Google's modularization guidance and Now in Android's `:core:common`, so it could become a module later. Keep a helper private next to its caller while it has only one; move it here once a second layer or feature needs it. Don't put layer-specific code (UI, Room, repositories) there.
- KDoc explains why and the non-obvious contract, not a restatement of the signature.
- Keep `README.md` and `docs/` in step with user-visible or architectural changes. Git tags mark stable checkpoints only.

## Incremental development and explanation

- Grow the code through small, coherent commits, each with one clear purpose and a short commit message following the conventions above. Keep each commit buildable and run checks appropriate to its change; do not split tightly coupled changes into broken intermediate commits just to make them smaller.
- Before each implementation step, briefly explain what will change, why it is needed now, realistic alternatives (including no change when relevant), the chosen approach's tradeoffs, and the planned validation.
- After implementing and validating each step, but **before committing**, show the changed code or diff with links to each meaningful changed section, explain its responsibility, and present the exact proposed commit message. Cover **what changed**, **why**, **alternatives**, **tradeoffs**, and **validation**. Explain non-obvious behavior rather than narrating every line, and distinguish checks actually run from checks not run.
- Include relevant links to official Google/Android guidance or other primary documentation (for example Kotlin documentation) alongside the decisions they support. Verify the linked guidance, explain how it applies to GroundWork, and identify deliberate departures. Do not imply that Google mandates a project-specific choice or invent a reference for a workflow preference.
- Useful starting points: [Android architecture recommendations](https://developer.android.com/topic/architecture/recommendations), [Compose architecture and unidirectional data flow](https://developer.android.com/develop/ui/compose/architecture), and [Android coroutine best practices](https://developer.android.com/kotlin/coroutines/coroutines-best-practices). Choose specific relevant references rather than repeating all links in every response.
- **Stop before each commit and wait for the user's explicit approval of the reviewed changes and proposed commit message.** A request to implement a change is not permission to commit it; silence is not approval. If feedback changes the code or commit message, present the revised result for approval before committing. This applies to documentation and follow-up fixes as well as production code.
- After approval, commit only the approved changes, report the commit hash, and begin the next part by explaining its plan and reasoning. Do not start implementing the next part while the current part is awaiting commit approval. Each part repeats the same review-before-commit cycle.
- **Never push.** The user pushes manually; approval to commit does not authorize a push.

## Working alongside other agents
- More than one agent may work on this repo. Each works in its own git worktree/branch, or on files the user assigned it; never edit or discard another agent's uncommitted changes.
- An agent's proposal isn't policy until it is written into this file.
- Changes to these rules, to tests that guard them, or to CI, and any exception to the architecture above, need the user's review — call them out rather than slipping them into a larger change.
- Report the validation you actually ran (commands and results), and say what you didn't run.
