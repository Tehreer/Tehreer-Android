# Bridging Tehreer Core

Tehreer-Android is a Kotlin library with a C engine inside. The engine, [Tehreer Core](https://github.com/Tehreer/Tehreer-Core), reads fonts, shapes text, breaks lines and works out where every glyph goes. The Kotlin code gives all of that an API that feels at home on Android.

This guide is about the border between the two: how a call crosses it, who owns what, and why the Kotlin classes are built the way they are. What the library does with text is the subject of [Text layout and drawing](text-layout.md), and the views have [a guide of their own](views-demo.md).

## Three layers

```
Your app
   │
   ▼
com.mta.tehreer   Kotlin: Typesetter, Typeface, Renderer, TLabel, StyledText …
   │
   ▼
jni/              C++: one file for each Kotlin class that has native functions
   │
   ▼
Tehreer Core      C: TRTypesetter, TRTypeface, TRRenderer …
   │
   ▼
FreeType, HarfBuzz, SheenBidi, libunibreak
```

The same Core also sits under Tehreer-Cocoa. That is why the logic lives there: a bug in line breaking is fixed once, and a paragraph is laid out the same way on both platforms. The wrapper keeps only what belongs to Android, such as `Spanned`, `Canvas`, `Path` and the views.

As a result, most members are short on both sides. This is all there is to a typical one:

```kotlin
val typeSize: Float
    get() = nGetTypeSize(nativeRun)

private external fun nGetTypeSize(nativeRun: Long): Float
```

```cpp
static jfloat getTypeSize(JNIEnv *env, jobject obj, jlong handle)
{
    return TRGlyphRunGetTypeSize(toRun(handle));
}
```

The native function converts the arguments, calls one C function and converts the result. If a member needs more than that, the missing piece usually belongs in Core.

The C++ layer has no classes that mirror the Kotlin ones. Kotlin holds the address of the Core object as a `Long`, called its *handle*, and passes it to each native function. A `toRun` or a similar helper turns it into the C type again. Two of the handles point to a small C++ object instead: the one of `ShapingResult`, which also has to remember the range that was shaped, and the one of `BidiBuffer`, which holds the text of the bidirectional and script classes. No handle is part of the public API, so someone who uses the library never needs to know that Core is there.

The bidirectional and script classes in the `unicode` package work the same way over [SheenBidi](https://github.com/Tehreer/SheenBidi).

## Who owns a Core object

Core objects are reference counted, but the garbage collector knows nothing about them. The names of the C functions tell who is responsible for a reference:

- **`Create` and `Copy`** hand you a reference that you have to release.
- **`Get`** only lends you the object. To keep it, you have to retain it.

In Kotlin, a class takes over that duty with a small private object, its `Finalizer`:

```kotlin
private class Finalizer(private val nativeFrame: Long) {
    @Suppress("unused")
    protected fun finalize() {
        nDispose(nativeFrame)
    }
}

private val finalizer = Finalizer(nativeFrame)
```

When the class is collected, so is its `Finalizer`, which releases the Core object. Because `finalize` is in a private class, it is not a part of the API, and a subclass cannot call or override it.

Some memory has no reference count of its own. The glyph IDs of a run, for example, are an array inside the run. Whatever points into such memory also refers to the Kotlin object that owns it, so the memory cannot disappear while it is being read. A `GlyphRun` keeps its `ComposedLine` in the same way.

Values that are passed the other way are easier. When a typeface, a set of font features or a replacement is set on a text, Core retains it by itself. A native function that made such a value only for the call releases its own reference afterwards.

### References from Core to Java

It gets harder when a Core object has to refer to a Java object, as a replacement refers to the code that measures it. A strong JNI global reference would keep the Java object alive for as long as Core has it. If that object also leads back to the wrapper, neither can ever be collected, because the garbage collector does not see a cycle that goes through Core. A span often leads to an activity, so such a leak would be a big one.

The native side therefore holds these objects with **weak** global references, and something on the Kotlin side keeps them alive:

- A replacement of Core refers weakly to its `ReplacementHolder`. The holder owns the replacement, and the typesetters, lines and frames that show it keep the holder.
- A clickable span, a leading margin or a line background is stored in the text of Core by weak references. The typesetter keeps the spans.

The bitmap of a glyph image is the exception. It refers to nothing else, so Core holds it with a strong reference, and lets go of it together with the image.

## Threads

Most Core objects never change once they are made, so they can be read from any thread, and so can the Kotlin objects over them:

| Can be used from any thread | Only by one thread at a time | Only on the main thread |
|---|---|---|
| `Typeface`, `FontFile`, `Typesetter`, `ComposedFrame`, `ComposedLine`, `GlyphRun`, `ShapingResult` | `MutableTypesetter`, `FrameResolver`, `Renderer`, `ShapingEngine` | The widgets and the states of Compose |

`TypefaceManager` and `GlyphCache` do change, but they do their own locking.

A promise like this is easy to break inside a class. Two rules keep it:

- What an immutable class makes on first use is a `by lazy` in its default mode, which locks. Values that belong together are made as one object, so that no thread sees half of them.
- An immutable class has no scratch object, such as a `Paint` or a `RectF`, in a field, as two threads would share it. The call that needs one makes it.

## Nothing is converted until it is asked for

Turning all the data of Core into Kotlin objects up front would waste time and memory, and most of it is never looked at. There are four cases:

- **Single values**, such as `ascent` or `typeSize`, are read from Core each time. That is only a native call.
- **Lines and runs** are made together with their frame, but they are little more than a handle.
- **What is costly to convert**, such as the variation axes of a typeface, is made the first time it is asked for and then kept.
- **Long lists of numbers**, such as glyph IDs and advances, are not copied at all. `IntList`, `FloatList`, `PointList` and `ByteList` are abstract classes, and the ones that come from Core (`UInt16BufferIntList`, `FloatBufferList` and others) look straight into its memory and convert an element when you read it.

These lists are not a `java.util.List`, which would box every number. If you need an array, call `toArray()`. To make a list of your own, for `Renderer` for example, use `IntList.of(…)` and its siblings.

### What belongs to the font

`VariationAxis`, `NamedStyle`, `ColorPalette` and `BitmapStrike` are the opposite: plain classes that copy what they need and do not depend on the typeface. There are only a few of each in a font, and an app often wants to keep them around.

A typeface shares its axes, named styles and palettes with every variation and color instance that is derived from it, because they describe the font and not the instance. They are read only once. `variationCoordinates` and `associatedColors` do differ between instances. An instance gives back the coordinates that it was created with, even those outside the range of their axis, which Core limits before it uses them. A typeface of a font file reads its own from Core.

When a font lacks one of the optional features, the answer is `null` and not an empty list. A font that is not variable has no list of axes at all.

## Positions in a text

Every position in the library is an `Int` that counts the chars of a `String`, which are UTF-16 code units. Core counts the same way. Kotlin describes a range by its start and its end, where Core has a start and a length, and `toIndex` and `toLength` in `LayoutHandles.h` convert between the two.

A range can cut an emoji in half, since many emoji take two chars. The library keeps such a range exactly as it is. The methods that answer for a *cluster* or a *grapheme*, such as `getClusterStartAtDistance` and `getBoundaryRange`, never do that.

## Calling back into Kotlin

Core sometimes has to call the wrapper: to draw a glyph, or to ask how much room an image needs. A C function pointer cannot capture anything, so it receives its context through a raw pointer, and the C++ code finds the Java method to call from there.

**The thread may be unknown to Java.** Core asks for the room of a replacement on whichever thread lays out the text. The callback gets its environment from `ScopedEnv`, which attaches the thread if that is needed. An exception must not cross Core either: it is cleared, and the replacement gets no room.

**Calls into Java dominate the cost of drawing.** A callback that runs for every glyph makes only the calls that it needs. The color of the paint is set when it changes, the canvas is saved only for a clip, nothing is allocated for a glyph, and the IDs of the Java methods are looked up once. Local references that are made in a loop are deleted in the loop.

**A minifier cannot see calls from C++.** A Kotlin method that native code looks up by its name, such as `ReplacementHolder.computeRoom`, is marked `@Keep`, or R8 would remove it from an app that is minified. The method is marked and not the class, which is then kept as well, while R8 can still work on the rest of it. Classes with `external` functions need no annotation, because the library ships with `consumer-rules.pro`, which keeps them. The default rules of Android would keep only the names, and R8 would remove the native methods that an app never calls. The library registers all of them when it loads, so it would then fail to load.

## What the wrapper remembers

The wrapper asks Core instead of keeping copies, because two copies of the same fact can disagree. It remembers only what Core has no way to give back:

- **The Kotlin object behind a Core pointer.** Core knows a `TRTypeface`, not your `Typeface`. Each typesetter keeps small tables of the typefaces, the replacements and the spans that it was given, by their handles, and hands on to its lines and frames what they need. `TypefaceManager` has a similar table of the registered typefaces.
- **The default attributes of a typesetter**, as they were given. Core applies them, but does not report them.
- **The spans of a text.** The result of `toSpanned()` is kept until the text is edited, and a frame keeps the one whose margins and backgrounds it paints.
- **The coordinates of a variation instance**, as they were given. Core has them limited to the range of their axis.
- **Objects that were assigned to a property**, such as the typesetter of a `FrameResolver`, or the typeface and the glyph cache of a `Renderer`.
- **The `Paint`** of a renderer.

## Attributes that Core does not know

Core has no notion of a web link, but it lets a wrapper register attributes of its own. It then stores their values, moves them along as the text is edited and compares them, without knowing what they mean. Four are made this way, in `CustomAttributes.cpp`: the link, clickable spans, leading margins and line backgrounds.

Core retains, releases and compares these values on any thread, so each is a small native object with a reference count. The value of a link is its text, and two links are equal if their texts are. The value of the other three is a list of spans, which are compared by identity.

Core accepts the registration once in the life of the process, and only before the first typesetter exists. It is done in `JNI_OnLoad`, and its order decides the numbers of the types. [Text layout and drawing](text-layout.md#spans) tells what the attributes are for.

## Adding a native file

Each Kotlin class with `external` functions has its own `Name.h` and `Name.cpp` in `tehreer-android/src/main/jni/`, which register only that class. The natives of `ComposedFrame`, for example, are not in `FrameResolver.cpp`.

- **The header** has the license, the guard `_TEHREER__<NAME>_H`, the declaration of `register_com_mta_tehreer_<package>_<Class>`, and only what other files need of it.
- **The source** has the functions, a `JNINativeMethod` table, and the `register_…` function, which passes the table to `JavaBridge::registerClass`.

A new pair is added in three places: the source list of `CMakeLists.txt`, the includes of `Tehreer.h`, and the chain of `register_…` calls in `JNI_OnLoad` of `Tehreer.cpp`.

What several files share has a place too:

| File | What it has |
|------|-------------|
| `LayoutHandles.h` | From handles to Core types (`toTypesetter`, `toFrame`, `toLine`, `toRun`, `toRenderer`), and `toIndex` and `toLength` for ranges |
| `JavaBridge` | Calls into Java: creating a `RectF` or a `Bitmap`, drawing on a `Canvas` |
| `PathBuilder.h`, `FloatCollector.h` | A `TRPath` into an `android.graphics.Path`, and a list of floats out of a callback |
| `Renderer.h` | `Drawing`, which connects the draw callbacks of Core to a canvas |
| `ScopedEnv` | The JNI environment for a callback, on any thread |

### Declaring the functions

A native function of an object is named `n` and then the action (`nGetWidth`), and takes the handle first, named after the object (`nativeRun`, `nativeLine`). `Raw`, `Unicode` and `BidiBuffer` have no object behind them and leave the prefix out.

The functions are matched by name and signature while the library loads. When you rename or retype one, change the Kotlin declaration, the C++ function **and** the entry of the table. A mismatch does not show up at the call: the whole library fails to load.

An `external` function cannot be `internal`, as Kotlin changes the name of an internal member and the registration would not find it. Make it `private`, or put it into a private companion object. A function that is `@JvmStatic` in the companion receives a `jclass` in C++, and any other a `jobject`.

### Loading the library

`JniBridge.loadLibrary()` loads the library once. A class calls it from the `init` of its companion if it can be the first one to need the library.

A class that `JNI_OnLoad` itself initializes must not do that. One thread could be loading the library and waiting for the class, while another initializes the class and waits for the library, and both would wait forever. `GetMethodID`, `GetStaticMethodID` and their siblings for fields initialize the class that they are given, while `FindClass` and `RegisterNatives` do not. This is why `ReplacementHolder` does not load the library. A typesetter has always loaded it before.

## From C to Kotlin

If you know the C API, this is what its patterns turn into:

| In Core | In Kotlin |
|---------|-----------|
| An index and a length | `startIndex` and `endIndex`, or `fromIndex` and `toIndex` for some parameters |
| `TRInvalidIndex` or `NULL` for "nothing found" | `null`, or `-1` where the documentation says so |
| An index that is out of range | An `IllegalArgumentException`, thrown by a `require` before the call |
| `TRBoolean` along with an output parameter | The value itself. Kotlin has already checked the range, so the flag is not needed |
| An array behind a `…Ptr()` function, with a count | An `IntList`, `FloatList`, `PointList` or `ByteList` over the same memory |
| A callback with `TRBoolean *stop` | A list or a path of all the items |
| A string | A `String`, which goes to Core as UTF-16 |
| `TRColor` | An `@ColorInt Int`, which has the same layout |
| `TRRect`, with an origin and a size | `RectF`, with its four edges |
| `TRPath` | `android.graphics.Path` |
| `TRTypefaceRef` | The same `Typeface` object that you gave to Core |
| `SetTruncationPlace` and `SetTruncationEnabled` | `truncationPlace` and `isTruncationEnabled`, also two separate settings |

An enum of Core becomes a Kotlin enum. Where the order is the same, its `ordinal` or a `value` with the constant of Core goes across, and where it differs there is an explicit mapping, as for `TextAlignment`. The compiler cannot see when such a number no longer matches, so they have to be checked whenever Core changes.

Default values are the ones of Core. The stroke radius, for instance, is 0.5 on both sides.

## Details that may surprise you

- **Typefaces come from font files.** `Typeface` has no public constructor. Create a `FontFile` and pick from its `typefaces`. A variable font with named styles gives one typeface for each style.
- **Font features are sorted on the way to Core.** Core compares them in their order, while equal Kotlin sets can have different ones. If a set has many values for the same feature, the greatest one is used, and a negative value counts as zero.
- **Reading past the end of a font table is not an error.** `getTableData(tag, offset, length)` returns fewer bytes near the end of a table and `null` after it.
- **Obliqueness is a ratio, not an angle.** It tells how far a point moves to the right for each unit above the baseline.
- **`GlyphImage.bitmap` must not be modified.** It is the bitmap that the glyph is drawn with, everywhere.
- **An unusual weight is rounded.** A font may declare any number as its weight, such as 350 or 950, while `Typeface.weight` knows only the hundreds from 100 to 900 and gives the closest one. Matching is not affected, because Core compares the numbers themselves.
