# Changelog

All notable changes to **Codelabs C** are documented in this file.

## [v0.0.10] - 2026-12-13

### Added
- **Debugger Sederhana (Breakpoint + Lanjut/Stop)**: Tekan lama gutter editor untuk memasang/menghapus breakpoint (titik merah), lalu pilih **File > Debug: Jalankan (Breakpoint)...**. Karena TinyCC tidak menyediakan debug info seperti `gdb`, `DebugInstrumenter` menyisipkan `fprintf` + `fflush` + `getchar()` pada baris breakpoint di file scratch tersembunyi. Prefix ditulis pada baris yang sama dan file asli ditandai dengan `#line`, sehingga nomor baris source dan pesan error tetap akurat.
- **Debug Bar**: Bar khusus di atas terminal menampilkan baris yang sedang berhenti, tombol **Lanjut ▶** untuk meneruskan eksekusi, dan **Stop** untuk menghentikan sesi. Editor otomatis menyorot dan menggulir ke baris breakpoint tanpa memindahkan kursor atau membuka keyboard.
- **Debug: Hapus Semua Breakpoint** di menu File untuk membersihkan titik merah pada file aktif.

### Changed
- `WorkspaceRepository`/`FileWorkspaceRepository` mendapat `writeScratch()` untuk file debug sementara, dan file berawalan titik (`.`) tidak lagi muncul di daftar file/tab/autocomplete.
- Breakpoint mengikuti file saat di-rename, dibersihkan saat file dihapus/di-import/di-format ulang dengan template, dan sesi debug otomatis berhenti ketika berpindah file.

### Catatan
- Breakpoint hanya dipasang di baris pernyataan yang diakhiri `;`, di dalam badan fungsi, dan bukan `else`/`case`/`}`, supaya instrumentasi tidak merusak sintaks.
- Posisi breakpoint disimpan selama aplikasi berjalan (belum persisten setelah restart).

## [v0.0.9] - 2026-12-13

### Added
- **5 Tema Warna + Pemilih Tema**: Tambahan **Dracula**, **Nord**, dan **Gruvbox Dark** di samping Classic Blue dan Dark. Ketuk `Theme` untuk berganti cepat, atau tekan lama untuk membuka dialog **Pilih Tema** dan melihat daftar tema yang tersedia. Pilihan tema tetap tersimpan di `SharedPreferences`.
- **Diagnostik Ramah Pemula**: Aturan lint baru di `BeginnerDiagnostics` mendeteksi `scanf` yang lupa `&`, jumlah argumen `printf`/`scanf` yang tidak cocok dengan format, pemakaian `gets()` yang berbahaya, dan assignment (`=`) di dalam kondisi `if`/`while`. Semua peringatan tampil dengan format `file:line: warning: [lint] ...`, ikut menandai gutter, dan bisa diketuk untuk lompat ke baris. Selain itu `TccErrorHints` menerjemahkan error TinyCC yang umum menjadi petunjuk singkat berbahasa Indonesia saat baris error diketuk.
- **Outline Fungsi**: Menu **File > Outline Fungsi...** menampilkan daftar definisi fungsi pada file aktif beserta nomor barisnya, lalu melompat langsung ke fungsi yang dipilih. Komentar, string, dan prototype diabaikan.
- **Mode Latihan Soal**: Menu **File > Latihan Soal (Codelabs)...** berisi 6 soal pemula (Halo Codelabs, Jumlah Dua Bilangan, Ganjil/Genap, Luas Persegi Panjang, Faktorial, Rata-rata Array). Setiap soal punya starter code, input uji, output yang diharapkan, dan petunjuk. Tombol **Cek** menjalankan program dengan input soal secara otomatis (`sendInputAndClose`), lalu membandingkan output dengan normalisasi spasi/newline. Status selesai ditandai `✓` dan tersimpan antar sesi.

### Changed
- `ThemePalette` sekarang menyimpan daftar tema di `ALL`, sehingga `next()` dan pemilih tema otomatis mengikuti daftar yang sama.
- `CompilerRunner` menambah `sendInputAndClose(String)` agar program latihan menerima seluruh input sekaligus lalu EOF, tanpa menggantung menunggu ketikan pengguna.

## [v0.0.8] - 2026-12-13

### Added
- **Terminal Input Otomatis**: Kolom input terminal sekarang nonaktif secara default dan baru aktif saat kode C benar-benar membaca `stdin` (`scanf`, `getchar`, `gets`, serta `fgets`/`fscanf`/`getc`/`fgetc`/`getline`/`fread` yang memakai `stdin`). Deteksi dilakukan oleh `StdinDetector` yang mengabaikan komentar dan string literal, lalu disinkronkan saat file dibuka, diedit, dan dijalankan.

## [v0.0.7] - 2026-12-13

### Added
- **SimpleLinter**: TinyCC tidak punya `-Wunused-variable` maupun `-Wuninitialized`, jadi `SimpleLinter` memindai isi editor dan melaporkan dua kasus paling umum sebagai warning gaya `tcc` (`file:line: warning: [lint] ...`), sehingga `TccDiagnosticParser` bisa menandai gutter dan mendukung tap-to-jump. Linter hanya berjalan saat toggle warnings aktif.

## [v0.0.6] - 2026-12-09

### Added
- **Lightweight Menu Icons**:
  - Added 19 `24dp` `VectorDrawable` icons (`res/drawable/ic_menu_*.xml`) and a reusable `ViewHolder`-based `IconMenuAdapter` for crisp, zero-bloat menu rendering.
  - Wired theme-tinted icons into the file dropdown menu, tab long-press action menu, and editor/compiler settings dialog in `MainActivity` (with danger tint for file deletion and warning/update status accents).

## [v0.0.5] - 2026-12-09

### Added
- **Closable File Tabs**:
  - Added a per-tab `✕` close button (`FileTabBarView`) and **"Tutup Tab"** long-press action (`MainActivity`) so opened `.c` / `.h` tabs can be closed without deleting files from the workspace.
  - Added persisted open tab tracking (`PreferencesRepository`, `SharedPrefsRepository`, `IdePresenter`) that auto-saves active unsaved edits when closing a tab, enforces keeping at least 1 tab open, and keeps `#include "*.h"` autocomplete aware of all workspace headers.

### Changed
- **VS Code-Style Inline Autocomplete Popup**:
  - Replaced the bottom horizontal `SuggestionBarView` with a floating `SuggestionPopupView` anchored directly to the typing cursor inside the editor (`MainActivity`, `CodeEditorView`, `ThemePalette`).
  - Added syntax-colored kind badges (`fn`, `kw`, `ty`, `pp`, `hdr`, `var`), matched-prefix highlighting, smart above/below and horizontal viewport clamping, and typing-only activation (automatically dismissing on cursor movement, outside editor touches, or Back press).

## [v0.0.4] - 2026-12-08

### Added
- **Compiler Diagnostics & Execution Enhancements**:
  - Added `TccDiagnosticParser` & `CompilerDiagnostic` to parse TinyCC error and warning lines, highlight affected lines/gutter indicators in `CodeEditorView`, and provide tap-to-jump directly on terminal error/warning lines or via the terminal diagnostic strip (`TerminalPanelView`).
  - Added execution duration timing (`ms` / `s`) to terminal status and completion messages.
  - Added optional compiler warnings toggle (`-Wimplicit-function-declaration`, `-Wdiscarded-qualifiers`) and persisted CLI program arguments (`argc`/`argv` via menu or long-pressing `▶ RUN`) with `CompilerOptions`.
- **Editor Productivity & Highlights**:
  - Added active line & active gutter line number highlighting, plus `CBracketMatcher` for matching `{ }`, `( )`, `[ ]` highlights while ignoring strings and comments.
  - Added inline `FindReplaceBarView` (find next/prev, case-sensitive `Aa`, replace, replace all, match highlights), **Go to Line** (menu & gutter tap), **Word Wrap** toggle, **Toggle Comment (`//`)**, and **Auto-Format (`FMT`)** via `CCodeFormatter`.
- **Workspace & Multi-File Support**:
  - Added horizontal `FileTabBarView` with unsaved file indicator (`*`), `+` quick-create button, and long-press actions (Rename / Delete).
  - Added file renaming (`WorkspaceRepository.rename`), workspace `-I` include path so `.c` files can `#include "header.h"` locally, `#ifndef` header template generation, and `.h` header autocomplete suggestions.
- **Offline C Learning Tools**:
  - Added `CCheatsheet` and `CCheatsheetDialog` (Format I/O, Tipe Data, Operator, Stdlib C, Tabel ASCII) with one-tap snippet insertion.
  - Expanded `CodeTemplate` with 6 new templates: Pointer & Fungsi, Struct & Array, Bubble Sort, Rekursi, Argumen CLI (`argc`/`argv`), and File I/O (`fopen`).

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
