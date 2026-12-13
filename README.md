# Codelabs C

Minimalist native Android C IDE powered by **TinyCC (`tcc -run`)** — built directly on Android (Termux) with zero Gradle overhead, 100% offline compilation, and an interactive terminal for `printf` / `scanf`.

- **Version**: `v0.0.10` ([Changelog](CHANGELOG.md))
- **Package**: `com.icl.codelabs_c`
- **Target ABI**: `arm64-v8a` (Android 7.0+ / API 24–34)
- **APK Size**: ~2.5 MB (includes TinyCC binary + standard C headers)

<p align="left">
  <a href="https://github.com/ogibinedi/icl-codelabs-c/raw/main/codelabs-c-android/CodelabsC-arm64.apk">
    <img src="https://img.shields.io/badge/Download_APK-v0.0.10-008800?style=for-the-badge&logo=android&logoColor=white" alt="Download APK v0.0.10" />
  </a>
  <a href="CHANGELOG.md">
    <img src="https://img.shields.io/badge/Changelog-v0.0.10-555555?style=for-the-badge&logo=github&logoColor=white" alt="Changelog" />
  </a>
  <a href="codelabs_bahasa_c.pdf">
    <img src="https://img.shields.io/badge/Ebook_PDF-Belajar_Bahasa_C-AA0000?style=for-the-badge&logo=adobeacrobatreader&logoColor=white" alt="Download Codelabs C Ebook (PDF)" />
  </a>
  <a href="#c-learning-resources">
    <img src="https://img.shields.io/badge/Learn_C-Official_Docs_%26_Tutorials-0000AA?style=for-the-badge&logo=c&logoColor=white" alt="Learn C Programming" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT License" />
  </a>
</p>

## Screenshots

<p align="center">
  <img src="sc_codelabs_01.png" alt="Codelabs C Screenshot 1" width="45%" />
  <img src="sc_codelabs_02.png" alt="Codelabs C Screenshot 2" width="45%" />
</p>

## Features

- **5 Tema Warna**: Classic Blue, Dark, Dracula, Nord, dan Gruvbox Dark. Ketuk `Theme` untuk berganti cepat, tekan lama untuk memilih tema dari dialog.
- **C Code Editor**:
  - Pixel-aligned sticky line numbers with tap-to-jump (Go to Line), active line & matching bracket (`{}`, `()`, `[]`) highlights
  - Error & warning line highlights synced with TinyCC diagnostics
  - Real-time C syntax highlighting (keywords, types, functions, preprocessor directives, strings, numbers, comments)
  - Auto-indent, smart Enter inside `{}` blocks, auto-close brackets & quotes (`{}`, `()`, `[]`, `""`, `''`)
  - Inline **Find & Replace** (case-sensitive toggle, next/prev, replace all), **Toggle Comment (`//`)**, **Auto-Format (`FMT`)**, and **Word Wrap** toggle
  - **Function Outline**: daftar definisi fungsi di file aktif beserta nomor baris, langsung lompat ke fungsi yang dipilih
  - **Undo / Redo** (`↶` / `↷`) with cursor restoration
  - **Adjustable Font Size** (11sp – 20sp, saved across sessions, scales editor, gutter & terminal)
- **Offline C Auto-Suggestion**:
  - VS Code-style floating inline autocomplete popup anchored near the cursor while typing, with syntax-colored kind badges and matched-prefix highlights
  - Suggests `#include <...>`, local workspace `"header.h"` headers, C keywords, types, standard library functions (`printf()`, `scanf()`, `malloc()`, `sqrt()`, etc.), and identifiers from the current file
  - Select suggestions with `↑` / `↓` and press **Enter** (or tap a suggestion row) to accept
- **Quick Navigation & Symbol Bar**: One-tap `↶`, `↷`, `←`, `→`, `↑`, `↓`, `HOME`, `END`, `ALL`, `DEL`, `//`, `FMT`, `TAB`, `{ }`, `( )`, `;`, `#`, `"`, `'`, `< >`, `&`, `*`, `=`, `/`, `%`, `\n`
- **Bundled TinyCC (`tcc -run`)**: Instant in-memory C compile & execute with bundled standard C headers, `-lm` math library, local workspace `-I` header resolution, optional compiler warnings toggle, and configurable CLI `argc`/`argv` arguments (long-press `▶ RUN`)
- **Interactive Terminal**: Real-time `stdout`/`stderr` streaming, unbuffered I/O for `scanf`/`fgets`, input field that auto-enables only when the C code reads `stdin`, execution duration timing, tap-to-jump on error/warning lines + diagnostic navigation bar, `STOP` button to kill running programs, and expandable/collapsible panel
- **Beginner-Friendly Diagnostics**: `[lint]` warnings untuk `scanf` tanpa `&`, jumlah argumen format yang tidak cocok, `gets()`, dan assignment di dalam kondisi — plus petunjuk error TinyCC berbahasa Indonesia saat baris error diketuk
- **Debugger Sederhana**: Tekan lama gutter untuk breakpoint, jalankan lewat **File > Debug (Breakpoint)**, lalu **Lanjut/Stop** dari debug bar. Editor menyorot baris yang berhenti, lengkap dengan output `[DBG]` di terminal
- **Latihan Soal (Challenge Mode)**: 6 soal pemula dengan starter code, input uji, dan output yang diharapkan. Tombol **Cek** menjalankan program otomatis, membandingkan output (normalisasi spasi), dan menyimpan progres `✓` antar sesi
- **Workspace, Tabs, Export/Import & Offline Learning**: Closable file tabs (`✕`) with persisted open-tab state and unsaved `*` indicator, create/rename/open/delete `.c` and `.h` files, **Export / Import** via Android Storage Access Framework, 9 built-in starter templates, and **Offline C Cheatsheet** (Format I/O, Tipe Data, Operator, Stdlib C, Tabel ASCII)
- **About & In-App Self-Update**: Automatic update notifications on startup, changelog preview, and direct in-app APK download & installation from GitHub

## Architecture

The Android app follows **Clean Architecture** and **DRY** principles under `codelabs-c-android/src/com/icl/codelabs_c/`:

```text
codelabs-c-android/
├── AndroidManifest.xml
├── build.sh                        # Standalone Termux build script (aapt2 + javac + d8 + zipalign + apksigner)
├── assets/
│   └── tcc_sysroot.zip             # Bundled TinyCC runtime & standard C headers
├── lib/arm64-v8a/
│   ├── libtcc.so
│   └── libtcc_bin.so               # TinyCC executable
├── res/                            # Strings, styles, vector launcher icon
└── src/com/icl/codelabs_c/
    ├── domain/                     # Pure Java entities & port interfaces (no Android imports)
    │   ├── model/                  # SourceFile, CodeTemplate, CompletionItem
    │   └── port/                   # WorkspaceRepository, PreferencesRepository, CompilerRunner, AutoCompleteEngine
    ├── data/                       # Concrete adapters (filesystem, SharedPreferences, TinyCC runner, C autocomplete)
    └── presentation/               # MVP presenter, ThemePalette, modular UI views & UiFactory
```

## Build Directly on Android (Termux)

### Prerequisites

```bash
pkg install -y openjdk-21 aapt aapt2 d8 apksigner tcc
```

### Build & Sign APK

```bash
cd codelabs-c-android
./build.sh
```

The signed APK is generated at `codelabs-c-android/CodelabsC-arm64.apk`.

### Install on Device

```bash
cp codelabs-c-android/CodelabsC-arm64.apk /sdcard/Download/
```

Then open `CodelabsC-arm64.apk` from your Android File Manager.

## C Learning Resources

> **📘 Codelabs C Ebook is now available:** *[Belajar Bahasa C dari Nol sampai Mahir](codelabs_bahasa_c.pdf)* (PDF, Bahasa Indonesia, CC BY-SA 4.0) — bundled in this repository and free to download. You can also use these official references and tutorials to learn C:

- **[Belajar Bahasa C dari Nol sampai Mahir](codelabs_bahasa_c.pdf)** — Dedicated C programming ebook for Codelabs C, from zero to advanced (PDF, Bahasa Indonesia, CC BY-SA 4.0).
- **[cppreference — C Reference](https://en.cppreference.com/w/c)** — Comprehensive reference for the ISO C language and standard library.
- **[GNU C Reference Manual](https://www.gnu.org/software/gnu-c-manual/gnu-c-manual.html)** — Official GNU reference manual covering C syntax, types, and language constructs.
- **[ISO/IEC JTC1/SC22/WG14 (C Standards Committee)](https://www.open-std.org/jtc1/sc22/wg14/)** — Official portal for the ISO C standard working group and specifications.
- **[Beej's Guide to C Programming](https://beej.us/guide/bgc/)** — Free, modern online guide to C programming from fundamentals to advanced topics.
- **[Learn-C.org](https://www.learn-c.org/)** — Interactive C tutorial for practicing basics step by step.
- **[W3Schools C Tutorial](https://www.w3schools.com/c/)** — Beginner-friendly structured C programming tutorial with examples.

## License

This project is licensed under the [MIT License](LICENSE). Bundled [TinyCC](https://bellard.org/tcc/) binaries and runtime headers remain under their respective open-source licenses (LGPL). The bundled ebook [Belajar Bahasa C dari Nol sampai Mahir](codelabs_bahasa_c.pdf) is licensed under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
