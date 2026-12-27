# Tehreer-Android

The Android repo is [Tehreer-Android](https://github.com/Tehreer/Tehreer-Android): the library module `tehreer-android` (Kotlin + JNI, package `com.mta.tehreer`, `minSdk` 23) and the `demo` app (Jetpack Compose). The sibling wrapper is [Tehreer-Cocoa](https://github.com/Tehreer/Tehreer-Cocoa); the two public APIs are kept on par.

The native code is split in two ways:

- `tehreer-core/` is a git submodule of [Tehreer-Core](https://github.com/Tehreer/Tehreer-Core), compiled as a unity build (`Source/Tehreer.c`, `TR_CONFIG_UNITY`).
- `sheenbidi/`, `harfbuzz/`, `freetype/` and `unibreak/` are copies kept in this repo, not submodules. Each must be the version that `tehreer-core/CMakeLists.txt` pins, and SheenBidi is compiled with `SB_CONFIG_EXPERIMENTAL_TEXT_API`.

## Docs and skills

Read the doc before working in its area; each is loaded only when needed.

- Adding or changing a Kotlin class or a JNI file over a Core object (handles, lifetimes, mapping rules, callbacks): [docs/bridging.md](docs/bridging.md).
- `Typesetter`, spans and attributes, `TypefaceManager`, `FrameResolver`, glyph buffers, `Renderer`, drawing: [docs/text-layout.md](docs/text-layout.md).
- The widgets (`TLabel`, `TTextView`), the Compose functions (`StyledText`, `ScrollableText`) and the demo app: [docs/views-demo.md](docs/views-demo.md).
- Skills (`.claude/skills/`): `android-core-sync` when the Core API changed and the wrapper has to follow; `android-cocoa-parity` to compare the public API with Tehreer-Cocoa.

## Principles

1. **Core owns the logic.** Layout, shaping, matching, drawing math, run backgrounds and decorations, cluster/caret math, typeface registry and CSS style matching live in Core. Neither Kotlin nor JNI re-implements them. If Android needs a rule Core lacks, add it to Core (with tests there), then bridge it.
2. **The bridge is thin.** A native function converts arguments, calls one `TR*` function and converts the result. No algorithms, no mirrored state, except what Core cannot give (`docs/bridging.md`, "State the wrapper may keep").
3. **Kotlin keeps Android terminology, not Core's.** `Spanned` spans, `Canvas`, `Path`, `RectF`, `@ColorInt Int`, `startIndex`/`endIndex`, `drawStyle`, `strokeRadius`. Core words are mirrored when they say something new (`computeInkBox`, `isScalable`, `bitmapStrikes`), not when they are only C idiom (`TRRange`, `TRUInteger`, "code unit").
4. **API compatibility is not sacred.** Break the Kotlin API when it lets the wrapper follow Core more directly; say so in the summary.
5. **Ask Core when asked.** A property reads from Core when it is read. Glyph data is read where Core keeps it, through lists over native memory, and what is costly to convert is made on first use (`by lazy`).
6. **Android-only concerns stay in Kotlin:** `Spanned` ↔ attributes, `Canvas`/`Paint` and shadows, painting of `LineBackgroundSpan` and `LeadingMarginSpan`, drawing of `ReplacementSpan`/`TextReplacement`, widgets and Compose.
7. **Names and defaults follow Core where Core says it better.** `DrawStyle`, `strokeRadius`, ink box. `Renderer` passes values to Core as they are, with no scaling code.
8. **No new warnings.** A deprecated call is replaced, not silenced. The Kotlin build still has some older warnings, and Gradle shows them only for what it compiles again, so add `--rerun` after a compile task to see them.

## Code style of the wrapper

- **Copyright header.** A newly introduced file says `Copyright (C) 2026 Muhammad Tayyab Akram`. A file that already existed and is touched gets a range from its first year to 2026 (`2019-2026`; a single old year becomes `2019-2026`; a file first written in 2026 stays `2026`). Check with `git status`: new/untracked files have one year, modified files end with `-2026`.
- **Public documentation.** The doc comment of a public declaration describes what a caller can
  observe. It does not mention Core, storage, sharing, caching, laziness or temporary buffers; those
  belong in the guides of `docs/` and in the comments of internal code. Part of the older comments
  does not follow this yet; fix the ones that you touch.
- **Language.** Kotlin only. Java is left for the `package-info.java` files and `androidTest/.../JavaViewAttachment.java`, which checks the API from Java.
- **One class, one native file.** Each Kotlin class with `external` functions has its own `Name.h` + `Name.cpp` in `jni/` (`docs/bridging.md`).
- Kotlin lines are at most 120 columns, indented by 4 spaces.

## Layout

```
tehreer-android/src/main/
  java/com/mta/tehreer/
    graphics/      Typeface, TypefaceManager, TypeFamily, Renderer, GlyphImage, GlyphCache, BitmapStrike, enums
    font/          FontFile, VariationAxis, NamedStyle, ColorPalette
    layout/        Typesetter, MutableTypesetter, Attribute, TextReplacement, ViewAttachment, FrameResolver,
                   ComposedFrame/Line, GlyphRun, LineLocator (internal)
    layout/style/  TypefaceSpan, TypeSizeSpan, DecorationColorSpan, FontFeaturesSpan
    sfnt/          ShapingEngine, ShapingResult, SfntTag, FontFeature, tables/
    unicode/       SheenBidi wrappers (Bidi*, Script, CodePoint, BidiClass, GeneralCategory)
    widget/        TLabel, TTextView
    compose/ui/    StyledText, ScrollableText and their states
    collections/   IntList, FloatList, PointList, ByteList; Raw and the lists over native memory (internal)
    JniBridge.kt   loads the native library (internal)
  jni/             the natives, CMakeLists.txt, Tehreer.cpp (JNI_OnLoad)
tehreer-android/src/test/          JVM unit tests (pure Kotlin logic)
tehreer-android/src/androidTest/   instrumented tests, fixture fonts in assets/
demo/                              the demo app
```

Native handles never appear in a public signature; keep them `private` or `internal`.

## Build, test and commit

Clone with the submodule (`git submodule update --init`). The build needs JDK 21, the Android SDK (`compileSdk` 37.1), the NDK and CMake versions set in `tehreer-android/build.gradle`, and `sdk.dir` in `local.properties`. Run Gradle from the repo root:

```bash
./gradlew :tehreer-android:assembleDebug :tehreer-android:assembleAndroidTest :demo:assembleDebug
```

```bash
./gradlew :tehreer-android:testDebugUnitTest
```

The instrumented tests need a device or an emulator:

```bash
./gradlew :tehreer-android:connectedDebugAndroidTest
```

```bash
./gradlew :tehreer-android:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.mta.tehreer.layout.DrawTest
```

```bash
./gradlew :tehreer-android:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=com.mta.tehreer.unicode
```

```bash
./gradlew :demo:installDebug
```

- `:tehreer-android:buildCMakeDebug` compiles only the native code, the quickest check of a JNI change.
- Add `--offline` when the dependencies are already cached.
- CI (`.github/workflows/ci.yml`: pushes to `main` and `develop`, and pull requests, unless only Markdown files changed) runs `bundle exec fastlane android ci` with an API 29 x86_64 emulator: the first Gradle command above, then all instrumented tests. It does not run the JVM unit tests, so run them yourself.
- Tests are JUnit 4, written in Kotlin. Add a test for every bridged capability, next to the neighbouring one.
  - Never start the name of a test function with `test`: name it after the behaviour (`setStringRemovesTheAttributes`).
  - Write a test as "Given, When, Then" where possible, with a `// Given`, `// When` and `// Then` comment above each part. Leave out a part that a test does not have.
  - Drawing is tested by painting onto a `Bitmap` canvas and reading its pixels (`layout/DrawTest.kt`).
  - `TypefaceManager` is process-global: a test unregisters what it registers.
  - Fixtures come from `util/FontFileStore` and `util/TypefaceStore` (Sudo, RocherColor, NafeesWeb).
  - `androidTest/jni` (`libtestjni`) is not built into the test APK, so the tests that need it are `@Ignore`d.
- `local.properties` holds the SDK path and, for publishing, the signing and repository credentials: never commit or print it.
- Commit only when asked; stage explicit files (never `tehreer-android/.cxx/`, which git does not ignore).
- Prefix the subject of a commit with its scope only when all of its files are in that scope. A commit that touches more than one scope, such as a fix in Kotlin with its test, has no prefix.
  - `[lib]`: the Kotlin and Java sources of the library (`tehreer-android/src/main/java/`).
  - `[jni]`: the natives (`tehreer-android/src/main/jni/`).
  - `[test]`: the tests (`tehreer-android/src/test/`, `tehreer-android/src/androidTest/`).
  - `[demo]`: the demo app (`demo/`).
  - `[ci]`: the workflows and fastlane (`.github/`, `fastlane/`).
  - Anything else, such as an update of Core or of the vendored libraries, or a change of the docs, has no prefix.
