# Tehreer-Android
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)
[![Build](https://github.com/Tehreer/Tehreer-Android/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Tehreer/Tehreer-Android/actions/workflows/ci.yml)

Tehreer-Android is a text engine for Android that gives you full control over text, from the font file to the glyphs on the screen, with components for Jetpack Compose.

* Font loading, with variable fonts, color palettes and bitmap strikes
* OpenType shaping and the Unicode Bidirectional Algorithm, so Arabic, Urdu Nastaliq and Latin can share a paragraph
* Typesetting of attributed text into lines and frames, with Unicode line breaking
* Text and glyph rendering through a shared glyph cache

It is built on [Tehreer Core](https://github.com/Tehreer/Tehreer-Core), a portable text engine written in plain C that runs the same way on every major operating system. The library reaches Core through JNI, which is where the work is done, and adds the Kotlin API and the Compose components. Core itself stands on [FreeType](https://www.freetype.org), [HarfBuzz](https://github.com/harfbuzz/harfbuzz), [SheenBidi](https://github.com/Tehreer/SheenBidi) and [libunibreak](https://github.com/adah1972/libunibreak).

## Screenshots
<img src="./screenshots/001.png" width="170"> <img src="./screenshots/002.png" width="170"> <img src="./screenshots/003.png" width="170"> <img src="./screenshots/004.png" width="170"> <img src="./screenshots/005.png" width="170"> <img src="./screenshots/006.png" width="170"> <img src="./screenshots/007.png" width="170"> <img src="./screenshots/008.png" width="170">

## Requirements
* Android 6.0 (API level 23) or higher
* Jetpack Compose 1.13 or higher, only if you use the Compose components

## Installation
This version has not been published yet, so the library has to be built from source. The repository uses a Git submodule for the core, so clone it recursively:

```
git clone --recursive https://github.com/Tehreer/Tehreer-Android.git
```

To build it you need JDK 21, the Android SDK, NDK `30.0.16248370` and CMake `3.31.5`. Open the project in Android Studio, or point Gradle at your SDK with the `ANDROID_HOME` environment variable (or a `sdk.dir` line in `local.properties`) and run:

```
./gradlew :tehreer-android:assembleRelease
```

Then add the `tehreer-android` module to your app, for example by including it in your `settings.gradle` and adding the following line to the `dependencies` section of your `build.gradle` file:

```groovy
implementation project(':tehreer-android')
```

## Usage
Load a font file, take its typeface and show text with the Compose components. They shape the text with OpenType and break it into lines with the Unicode algorithms, so complex scripts such as Arabic and Urdu just work.

```kotlin
val context = LocalContext.current
val typeface = remember { FontFile(context.assets, "fonts/MyFont.ttf").typefaces.first() }

// Text that is as large as its lines.
StyledText(
    text = "زبان کو مختلف علامتوں اور رموز کے ذریعے لکھنے کو تحریر کہتے ہیں۔",
    typeface = typeface,
    textSize = 24.sp
)

// Long text that scrolls and lays out only the lines that are on the screen.
ScrollableText(
    modifier = Modifier.fillMaxSize(),
    text = longText,
    typeface = typeface,
    textSize = 24.sp
)
```

`StyledText` and `ScrollableText` also take a `Spanned` or a `Typesetter`, so you can use the colors, links and sizes of your own spans, or lay out the text yourself with `Typesetter` and `ComposedFrame`.

## Demo
The `demo` module is a Compose app with Material 3 that shows the bidirectional algorithm, typeface information and glyphs, OpenType shaping, styled and scrollable text, and variable fonts with their color palettes. Run it with:

```
./gradlew :demo:installDebug
```

## License
```
Copyright (C) 2016-2026 Muhammad Tayyab Akram

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

  http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
