# Tehreer-Android

[Tehreer-Android](https://github.com/Tehreer/Tehreer-Android) is the Kotlin wrapper of [Tehreer-Core](https://github.com/Tehreer/Tehreer-Core): the library module `tehreer-android` (Kotlin and JNI, package `com.mta.tehreer`, `minSdk` 23) and the `demo` app (Jetpack Compose). Its public API is kept on par with [Tehreer-Cocoa](https://github.com/Tehreer/Tehreer-Cocoa).

The native code comes in two ways:

- Core is the git submodule `tehreer-core/`, compiled as a unity build (`Source/Tehreer.c`, with `TR_CONFIG_UNITY`).
- `sheenbidi/`, `harfbuzz/`, `freetype/` and `unibreak/` are copies in this repo, not submodules. Each must be the version that `tehreer-core/CMakeLists.txt` pins. SheenBidi is compiled with `SB_CONFIG_EXPERIMENTAL_TEXT_API`.

## Guides and skills

Read the guide of an area before working in it.

| Area | Guide |
|------|-------|
| Kotlin classes and JNI files over Core objects: handles, lifetimes, threads, conversions, callbacks | [bridging.md](docs/bridging.md) |
| `Typesetter`, spans and attributes, `TypefaceManager`, `FrameResolver`, glyph buffers, `Renderer`, drawing | [text-layout.md](docs/text-layout.md) |
| `TLabel`, `TTextView`, `StyledText`, `ScrollableText`, `ViewAttachment`, the demo app | [views-demo.md](docs/views-demo.md) |

Two skills are in `.claude/skills/`:

- `android-core-sync`: follow a change of the Core API.
- `android-cocoa-parity`: compare the public API with Tehreer-Cocoa.

The guides are written for developers. A rule for working in this repo goes here or in a skill, not in a guide.

## Principles

1. **Core owns the logic.** Layout, shaping, drawing math, run backgrounds, decorations, cluster and caret math, the typeface registry and CSS style matching live in Core. Neither Kotlin nor JNI implements them again. A rule that Core lacks is added to Core, with tests there, and then bridged.
2. **The bridge is thin.** A native function converts its arguments, calls one `TR*` function and converts the result. It has no algorithms, and the wrapper keeps no state except what Core cannot give back ("What the wrapper remembers" in `bridging.md`).
3. **Core is asked when Kotlin is asked.** A property reads from Core each time. Glyph data stays in the memory of Core and is read through lists, and what is costly to convert is made on first use ("Nothing is converted until it is asked for" in `bridging.md`).
4. **The API speaks Android.** It uses `Spanned`, `Canvas`, `Path`, `RectF`, `@ColorInt Int` and `startIndex`/`endIndex`. No native handle appears in a public signature: it is `private` or `internal`.
5. **Names follow Core where they say more**, as in `DrawStyle`, `strokeRadius`, `computeInkBox`, `isScalable` and `bitmapStrikes`, but not where they are only C idiom (`TRRange`, `TRUInteger`, "code unit"). Default values are those of Core, so that nothing has to be scaled.
6. **Android-only concerns stay in Kotlin**: the conversion between `Spanned` and attributes, `Canvas` and `Paint`, shadows, the painting of `LineBackgroundSpan` and `LeadingMarginSpan`, the drawing of `ReplacementSpan` and `TextReplacement`, the widgets and Compose.
7. **API compatibility is not sacred.** Break the Kotlin API when it lets the wrapper follow Core more directly, and say so in the summary.
8. **No new warnings.** A deprecated call is replaced, not silenced. The Kotlin build still has some older warnings, and Gradle shows only those of the files that it compiles again: add `--rerun` after a compile task to see all.

## Layout

```
tehreer-android/src/
  main/java/com/mta/tehreer/
    graphics/      typefaces, the typeface manager, the renderer, glyph images and their cache
    font/          font files, and what a font declares: axes, named styles, palettes
    layout/        the typesetter, attributes, frames, lines, glyph runs, replacements
    layout/style/  the spans of the library
    sfnt/          the shaping engine and its result, tags, font features
    unicode/       wrappers of SheenBidi: bidi, scripts, character properties
    widget/        views
    compose/ui/    Compose functions and their states
    collections/   lists of numbers, also over native memory
  main/jni/        the native side, with its CMakeLists.txt
  test/            JVM unit tests, of logic that is only Kotlin
  androidTest/     instrumented tests, with the fixture fonts in assets/
  sharedTest/      suites and helpers that both kinds of tests use
demo/              the demo app
```

- Each Kotlin class with `external` functions has its own `Name.h` and `Name.cpp` in `jni/`, which register only that class ("Adding a native file" in `bridging.md`).
- The library is written in Kotlin only. Java is left for the `package-info.java` files, and for a test that uses the API from Java.

## Code style

- **Copyright header.** A new file says `Copyright (C) <current year> Muhammad Tayyab Akram`. When an older file is touched, its header becomes the range from its first year to the current one, `<first year>-<current year>`.
- **Public documentation** describes what a caller can observe. It does not mention Core, storage, sharing, caching, laziness or temporary buffers, which belong in the guides and in the comments of internal code. Some older comments do not follow this yet: fix the ones that you touch.
- Kotlin is indented by 4 spaces, and its lines have at most 120 columns.

## Build, test and commit

The build needs JDK 21, the Android SDK (with its path as `sdk.dir` in `local.properties`), and the NDK and CMake versions that `tehreer-android/build.gradle` names. `local.properties` can also hold credentials for signing and publishing: never commit or print it.

Get the submodule after cloning:

```bash
git submodule update --init
```

Build the library, its instrumented tests and the demo:

```bash
./gradlew :tehreer-android:assembleDebug :tehreer-android:assembleAndroidTest :demo:assembleDebug
```

Compile only the native code, which is the quickest check of a JNI change:

```bash
./gradlew :tehreer-android:buildCMakeDebug
```

Run the JVM unit tests:

```bash
./gradlew :tehreer-android:testDebugUnitTest
```

Run the instrumented tests, which need a device or an emulator:

```bash
./gradlew :tehreer-android:connectedDebugAndroidTest
```

Run the instrumented tests of one class, or of one package with `package=` in place of `class=`:

```bash
./gradlew :tehreer-android:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.mta.tehreer.layout.DrawTest
```

Install the demo:

```bash
./gradlew :demo:installDebug
```

- Add `--offline` when the dependencies are already cached.
- CI (`.github/workflows/ci.yml`) runs for pull requests and for pushes to `main` and `develop`, unless only Markdown files at the root changed. It runs `bundle exec fastlane android ci` with an x86_64 emulator of API 29: the build above, the JVM unit tests, then all instrumented tests.

### Writing tests

Every bridged capability has a test, next to the neighbouring one. The tests use JUnit 4 and are written in Kotlin.

- **Name.** A function is named after the behaviour (`setStringRemovesTheAttributes`), and never starts with `test`.
- **Structure.** `// Given`, `// When` and `// Then`, each above its part and in this order. Leave out a part that the test does not have.
- **Drawing** is tested by painting onto the canvas of a `Bitmap` and reading its pixels, as `DrawTest` does.
- **Shared state.** `TypefaceManager` is global to the process: a test unregisters what it registers.
- **Fixtures** come from `FontFileStore` and `TypefaceStore`, which have the fonts Sudo, RocherColor and NafeesWeb.

### Commits

- Commit only when asked, and stage explicit files.
- Prefix the subject with a scope only when every file of the commit is in it. Any other commit has no prefix, such as a fix with its test, an update of Core or of a vendored library, or a change of the docs.

| Prefix | Scope |
|--------|-------|
| `[lib]` | `tehreer-android/src/main/java/` |
| `[jni]` | `tehreer-android/src/main/jni/` |
| `[test]` | `test/`, `androidTest/` and `sharedTest/` of `tehreer-android/src/` |
| `[demo]` | `demo/` |
| `[ci]` | `.github/` and `fastlane/` |
