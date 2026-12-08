# Changelog

All notable changes to **Codelabs C** are documented in this file.

## [v0.0.3] - 2026-12-08

### Added
- Added an **About & Update** page (`AboutActivity`) displaying app version info, automatic GitHub update checks, release notes from `CHANGELOG.md`, in-app APK download progress with cancellation, and direct Android APK installation via a built-in `ContentProvider` (`ApkUpdateFileProvider`, `GitHubAppUpdater`, `AppUpdateInfo`, `AppUpdater`).
- Added automatic silent update detection on startup with a dismissible update notification banner, `i●` top bar badge, and file menu indicator (`MainActivity`).

## [v0.0.2] - 2026-12-08

### Added
- Added `HOME` (smart line start), `END` (line end), `ALL` (select all), and `DEL` (forward delete / delete selection) buttons to the editor symbol bar (`SymbolBarView`, `CodeEditorView`, `MainActivity`).

## [v0.0.1] - 2026-12-06

### Fixed
- Fixed a brief blue background flash before the on-screen keyboard appears when tapping the code editor (`MainActivity` now syncs `windowBackground` with the active theme and `styles.xml` uses a dark default window background).
- Improved terminal output streaming responsiveness and `STOP` process termination handling for high-output loops (`TccCompilerRunner`, `IdePresenter`, `TerminalPanelView`).

### Changed
- Set initial semantic release version to `v0.0.1` (`versionCode: 1`).
- Replaced the bundled PDF ebook link in `README.md` with official C programming documentation and tutorial links while the dedicated Codelabs C ebook is being written.
