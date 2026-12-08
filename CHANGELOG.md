# Changelog

All notable changes to **Codelabs C** are documented in this file.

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
