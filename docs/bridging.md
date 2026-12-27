# Bridging Core objects into Kotlin

Read this before adding or changing a Kotlin class or a JNI file over `TR*` functions. Repo rules are in `AGENTS.md`; text, layout and drawing wrappers are in [text-layout.md](text-layout.md).

## One Kotlin class, one native file

Each Kotlin class with `external` functions has **its own** `Name.h` + `Name.cpp` in `tehreer-android/src/main/jni/`, which registers only that class. The natives of two classes are never in one file (`ComposedFrame` is not in `FrameResolver.cpp`, `MutableTypesetter` is not in `Typesetter.cpp`).

- The header has the license, the guard `_TEHREER__<NAME>_H`, `jint register_com_mta_tehreer_<package>_<Class>(JNIEnv *env);` and only what other files need of it (a `toXxx` handle helper or a shared type).
- The source has the static JNI functions, one `JNINativeMethod` table and the `register_…` function, which calls `JavaBridge::registerClass`.
- A new file is added in **three places**: `jni/CMakeLists.txt` (source list), `jni/Tehreer.h` (include) and `jni/Tehreer.cpp` (the `register_…(env) == JNI_OK` chain of `JNI_OnLoad`).
- What several files share is not a Kotlin class and may have its own header: `LayoutHandles.h` (`toTypesetter`, `toFrame`, `toLine`, `toRun`, `toIndex`, `toLength`), `FloatCollector.h`, `PathBuilder.h`, `JavaBridge` (calls into Java). `Drawing` (the canvas bridge of the draw callbacks) is in `Renderer.h/.cpp`; `getGlyphImageBitmap` is in `GlyphImage.h/.cpp`.

## Declaring natives

- Native functions of a wrapper are named `n` + PascalCase, and their first parameter is the handle, named after the object (`nativeRun`, `nativeLine`). The stateless helpers (`Raw`, `Unicode`, `BidiBuffer`) do not use the prefix.
- A function is matched by its name and JNI signature when the library loads. A mismatch with the table fails the load, not the call: after renaming or retyping a native, change the Kotlin declaration, the C++ function **and** the table entry.
- An `external` function must not be `internal`, as Kotlin mangles the name of an internal member and the registration cannot find it. Keep it `private`, or put it in a `private companion object`.
- Static natives (`@JvmStatic` in the companion) receive a `jclass`, instance natives a `jobject`.
- The companion calls `JniBridge.loadLibrary()` in its `init` when the class can be the first one to need the library.
- A class that `JNI_OnLoad` initializes must **not** load the library from its own initializer: a thread that loads the library and one that first uses the class would wait for each other. `GetMethodID`, `GetStaticMethodID` and the field variants initialize the class that they are given; `FindClass` and `RegisterNatives` do not. This is why `ReplacementHolder` does not call `loadLibrary()`.
- What native code finds by name, such as a method that is called from C++ (`ReplacementHolder.computeRoom`, `FloatCollector.add`), is marked `@Keep`, or a minified app loses it. Mark the method or the constructor, not the class: that keeps its class as well, and leaves the rest of it to R8.
- A class with `external` functions needs no `@Keep`: `tehreer-android/consumer-rules.pro`, which ships with the library, keeps all native methods and their classes. The default rule of Android only keeps their names, so R8 would remove those that an app never calls, and `JNI_OnLoad` would fail.

## Handles and lifetimes

- A native handle is a `Long`. For most classes it is the Core (or SheenBidi) object itself, cast to `jlong`, with a `toXxx` helper and no wrapper struct. A C++ struct is used only where the wrapper has state of its own next to the object, as `ShapingResult` has the shaped range.
- A class releases its handle in a private nested `Finalizer` object, which it holds in a field:

```kotlin
private class Finalizer(private val nativeFoo: Long) {
    @Suppress("unused")
    protected fun finalize() {
        nDispose(nativeFoo)
    }
}

private val finalizer = Finalizer(nativeFoo)
```

- **Follow Core's ownership rule.** `Create`/`Copy` returns an owned reference, which `nDispose` releases. `Get` is not retained: retain it in JNI before Kotlin keeps it (a line of a frame, a typeface of a font file), or keep the **owner** referenced from Kotlin so that it outlives the child (a `GlyphRun` has its `ComposedLine`; a list over native memory has its `owner`).
- When Core takes an attribute value, it retains it: release your own reference after setting it (replacement, font features).

## Thread safety

- Core objects are immutable and thread safe once made, and so are the Kotlin classes over them. `Renderer`, `ShapingEngine`, `FrameResolver` and `MutableTypesetter` are mutable and are not thread safe; the widgets and the Compose states belong to the main thread. `TypefaceManager` and `GlyphCache` change, but can be used from any thread.
- What an immutable class makes on first use is a `by lazy` of the default mode, which is synchronized, and its value does not change afterwards. Values that belong together are made as one object, not as several fields. `LazyThreadSafetyMode.NONE` and a nullable `var` as a cache are only for the classes that are not thread safe.
- An immutable class does not keep a scratch object, such as a `Paint` or a `RectF`, in a field: two threads would share it. It is made in the call that needs it.

## Mapping rules (Core → Kotlin)

| Core | Wrapper |
|------|---------|
| `index` + `length` | `startIndex`/`endIndex` (`fromIndex`/`toIndex` for some range parameters); JNI converts with `toIndex`, `toLength` |
| `TRBoolean` out-flag (`…Distance(…, &distance)`) | JNI initialises the out value and ignores the flag when Kotlin already checked the range |
| `TRInvalidIndex` / `NULL` for invalid | Kotlin checks with `require`/`checkNotNull` before the call, or returns `null` or `-1` (documented) |
| data behind a `…Ptr()` with a count | an internal list of `collections/` (`FloatBufferList`, `UInt16BufferIntList`, …) over the pointer and its owner, read through `Raw`; no copy |
| callbacks with `TRBoolean *stop` | the callback accepts `stop` and ignores it unless it can end early |
| strings | `jstring`; text goes to Core as `TRStringEncodingUTF16` |
| `TRColor` | `@ColorInt Int`, the same ARGB layout |
| enums | a Kotlin enum with a `value` that is the Core constant, or an explicit mapping where the order differs; `ordinal` only when it matches |
| `TRRect` (origin and size) | `RectF(left, top, right, bottom)`, through `JavaBridge::RectF_construct` |
| `TRPath` | `android.graphics.Path`, through `PathBuilder` |

## Callbacks from Core into Java

- Draw callbacks exist only while a draw call runs (see `docs/text-layout.md`, "Drawing").
- The values of the registered attributes are reference counted native boxes (`CustomAttributes.cpp`) of the text of a link, or of JNI **weak global references** to spans, which the typesetter of Kotlin keeps. Core retains, releases and compares them on any thread: links are compared by their text without Java, spans by identity.
- Never hold an object of the caller with a strong global reference in what a wrapper object owns: if the object refers back to the wrapper, neither is ever collected.
- A `TRReplacement` keeps a JNI **weak global reference** to its `ReplacementHolder`, deleted by the finalize callback of the replacement. The holder owns the replacement and releases it when it is collected, so whatever keeps a replacement in use also keeps its holder. Core asks for the room of a replacement on whichever thread lays the text out, so the callbacks get their environment from `ScopedEnv` (`ScopedEnv.cpp`), which attaches the thread if needed. A pending Java exception is cleared and the replacement gets no room.
- A bitmap made for a glyph image is stored on the image (`TRGlyphImageSetNativeData`) as a global reference.

## Performance of the bridge

Calls from C++ into Java dominate the cost of drawing. In callbacks that run per glyph:

- make only the calls that are needed: `save`/`restore` only for a clip, the paint colour only when it changes (`Drawing::setColor`), a scaled draw only for a scaled bitmap;
- do not allocate (`NewObject`, `NewString`, arrays) per glyph; `jmethodID`s are looked up once (`JavaBridge::load`, the `Drawing` constructor);
- delete the local references that are made in a loop.

## State the wrapper may keep

Only what Core cannot give back: the Kotlin object of a Core pointer (`Typeface`s in `TypefaceManager` and in a typesetter, `ReplacementHolder`s by the handle of their replacement, spans by the handle of their value), the default attributes of a typesetter, its `toSpanned()` until an edit, the `Spanned` that a frame paints from, the `GlyphCache` object of a renderer, and the `Paint`. Everything else is asked from Core each time.

## Gotchas

- `Typeface` has no public constructor: typefaces come from `FontFile(…).typefaces`. A face with named styles already has one typeface per style; do not expand them in Kotlin.
- Do not copy bulk arrays (glyph IDs, offsets, advances, cluster maps) into Java arrays when they are only read; expose the pointer and the count. `Renderer` takes `IntList`, `PointList` and `FloatList` and does copy them, as they need not be native.
