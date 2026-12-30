# Text layout and drawing

This guide follows a piece of text from a string to pixels on the screen. It introduces the types you meet on the way, and explains how they work inside.

All the hard parts, such as shaping, line breaking and alignment, happen in Tehreer Core. How Kotlin talks to it is described in [Bridging Tehreer Core](bridging.md).

## The journey of a text

```
String + attributes ──▶ Typesetter ──▶ FrameResolver ──▶ ComposedFrame ──▶ Renderer ──▶ Canvas
                                                              │
                                                         ComposedLine
                                                              │
                                                           GlyphRun
```

In code, the whole trip takes a few lines:

```kotlin
val typesetter = Typesetter(
    "اردو زبان",
    listOf(Attribute.Typeface(typeface), Attribute.TypeSize(48.0f))
)

val resolver = FrameResolver()
resolver.typesetter = typesetter
resolver.frameWidth = 640.0f
resolver.fitsVertically = true

val frame = resolver.createFrame(0, typesetter.length)
frame.draw(Renderer(), canvas, 0.0f, 0.0f)
```

1. The **`Typesetter`** holds the text and shapes it. Shaping picks the glyphs, which for Urdu or Arabic depend on the neighbours of each letter.
2. The **`FrameResolver`** breaks the text into lines that fit a width, and places them.
3. The result is a **`ComposedFrame`** with its **`ComposedLine`**s. Each line consists of **`GlyphRun`**s, which are stretches of glyphs with the same look and direction.
4. The **`Renderer`** draws them onto a `Canvas`.

You can leave the path at any point. A typesetter also makes single lines, for when you want to place them yourself: `createSimpleLine`, `createTruncatedLine` and `createJustifiedLine`. If all you want is glyphs, `ShapingEngine` works without any layout.

All lengths are in pixels.

## Attributes

The look of a text is described by `Attribute`, a sealed class with one case for each thing you can set:

```kotlin
typesetter.setAttribute(Attribute.ForegroundColor(Color.RED), 0, 4)
typesetter.setAttributes(listOf(Attribute.Underline(true), Attribute.DecorationColor(Color.BLUE)), 5, 9)
typesetter.removeAttribute(Attribute.Name.FOREGROUND_COLOR, 0, 2)
```

`Attribute.Name` is the same list without the values, for reading or removing an attribute. `getAttributes` tells what is set at an index and over how many chars it stays the same, and `getAttribute` looks for a single one.

**Default attributes** are given when a typesetter is created, and fill in whatever the text does not set. Any attribute can be a default except a replacement. When you ask a text for its attributes, you get only those that were set on it. The defaults stay in `defaultAttributes`.

This explains the difference between `Underline(false)` and no underline attribute at all. The first is a value, so it turns off a default underline. Removing the attribute lets the default show through again.

Some attributes, such as the text alignment and the indents, describe **whole paragraphs**. Removing one from a part of a paragraph does nothing: the range shrinks to the paragraphs that it covers completely.

A **link** splits the glyph runs where it begins and ends, so every run can tell its `link`.

## Spans

Android describes styled text with a `Spanned`, so a typesetter can be made from one, and `toSpanned()` gives one back. These are conversions for convenience. The text itself is always stored as attributes, and there is no editing by spans.

`SpannedConverter` understands these spans and ignores all others:

| Span | Becomes |
|------|---------|
| `TypefaceSpan` and `TypeSizeSpan` of this library, `AbsoluteSizeSpan` | Typeface, type size |
| `StyleSpan`, `TypefaceSpan` of Android, `TextAppearanceSpan`, `RelativeSizeSpan` | The typeface and the size that they lead to. Families and styles are looked up in `TypefaceManager` |
| `ScaleXSpan` | Horizontal scale |
| `SuperscriptSpan`, `SubscriptSpan` | Baseline offset |
| `ForegroundColorSpan`, `BackgroundColorSpan` | Foreground and background color |
| `UnderlineSpan`, `StrikethroughSpan` | Underline, strikethrough |
| `DecorationColorSpan` | Decoration color |
| `LocaleSpan` | Language |
| `FontFeaturesSpan` | Font features. From Android 10, the settings of a `TextAppearanceSpan` too, unless a `FontFeaturesSpan` overrides them |
| `ReplacementSpan`, or a `TextReplacement` such as `ViewAttachment` | Replacement |
| `AlignmentSpan` | Text alignment: leading, center or trailing |
| `LeadingMarginSpan`, `LeadingMarginSpan2` | The indents, the number of lines that the first one is for, and the leading margin, which a frame paints |
| `URLSpan`, but not a subclass of it | Link |
| Any other `ClickableSpan` | Clickable |
| `LineBackgroundSpan` | Line background |

Some of these spans depend on what is around them: a `RelativeSizeSpan` needs a size to be relative to. They are resolved when the typesetter is made, against the default attributes, and come back from `toSpanned()` as what they led to. Attributes that have no span, and the default attributes, do not come back at all.

A typesetter that is made from a `Spanned` needs a typeface on every character, either from its spans or from the default attributes. An empty text needs none, and gives an empty typesetter. There is nothing to lay out in it, so `createFrame` does not accept it, and the views show nothing.

### Attributes that hold spans

The clickable, leading margin and line background attributes hold the spans themselves. Layout does not use them. They exist so that `toSpanned()` can give the same objects back, and so that frames can paint them.

- **Spans can be nested.** A character has one value of each attribute, so where two colors overlap, the later one wins. The value of these three attributes is a list of all the spans that cover the character, so nothing is lost.
- **Margins add up.** Where several margin spans overlap, their indents are added. If a text has indents that its margin spans do not explain, `toSpanned()` puts a `LeadingMarginSpan.Standard` with the rest before them.
- **Margins apply to whole paragraphs**, an empty one too.
- **A span object can be in a `Spanned` only once.** One that was set on separate ranges is on the last of them.
- **The order is kept.** `toSpanned()` sets the spans in the order in which they start, and frames paint them in that order.

## Replacements

A replacement puts something else in the place of a character: an icon, a formula, or even a live view. Implement `TextReplacement`, tell how much room you need, and draw on the canvas you are given:

```kotlin
class Badge(private val size: Float, private val paint: Paint) : TextReplacement {
    override val ascent = size
    override val descent = 0.0f
    override val width = size

    override fun draw(canvas: Canvas) {
        canvas.drawCircle(size / 2, -size / 2, size / 2, paint)
    }
}
```

The origin of the canvas is at the left of the room, on the baseline.

Set it on a single character, ideally the object replacement character `U+FFFC`. A line can break inside a longer range, and a space or a newline still acts as one, even when something else is drawn in its place.

Layout often runs in the background, and that is when a replacement is asked for its size. It has to be safe to use from any thread, which is easy if its properties do not change.

Core asks for the room each time it makes a line, and it tells the width of the frame. This is how a `ViewAttachment` can be as wide as the text without knowing the width in advance. [Widgets, Compose and demo](views-demo.md#views-inside-a-text) tells more about it.

A `ReplacementSpan` of Android works too, wrapped into a `SpanReplacement`. The span is given only the characters that it replaces, and not the text around them as in a `TextView`. Two typesetters with the same span share one replacement, and nothing around it may be a part of what they share.

This sharing is needed because Core compares replacements by their pointers. `ReplacementHolder.of` always finds the same holder for the same object, in a table that keeps neither of them alive. Without it, two typesetters with the same content would not be equal.

## The typesetter

There are two classes. A `Typesetter` never changes, so it can be shared between threads. A `MutableTypesetter` is a subclass that can be edited, but only by one thread at a time.

`copy()` makes an immutable copy of either one, and `mutableCopy()` one that can be edited. Copying is cheap, as an immutable copy shares the shaping of its paragraphs with the original.

Lines and frames do not depend on edits that are made after them. A mutable typesetter gives them their own copy of what they need, so you can keep drawing a frame while the text changes.

### Editing a text

Core shapes a paragraph again after each change to it. When you make many changes, group them into a batch, and each paragraph is shaped once at the end:

```kotlin
val typesetter = MutableTypesetter(listOf(Attribute.Typeface(typeface), Attribute.TypeSize(36.0f)))

typesetter.beginEditing()
typesetter.append("Hello world")
typesetter.setAttribute(Attribute.ForegroundColor(Color.GRAY), 0, 5)
typesetter.setAttribute(Attribute.Underline(true), 6, 11)
typesetter.endEditing()
```

Until the batch ends, the text is not shaped, so you cannot make lines, look for boundaries or copy it. Batches do not nest. `setAttributes` with several attributes makes a batch of its own, unless you have already started one.

### Equality

Two typesetters are equal if they have the same characters, the same attributes and the same defaults. Core compares them. A frame, a line, a run and a shaping result are different: each is equal only to itself.

## Choosing a typeface

You can hand a `Typeface` straight to a text, or register it with `TypefaceManager` and look it up later. A typeface can be registered with a **tag**, a number that identifies this one typeface, and with a **family ID**, which groups the typefaces that belong together. Zero stands for none. Without a family ID, typefaces are grouped by the family name in the font.

The manager finds the best match for a style by the rules of CSS Fonts Level 4, the same ones a browser follows:

```kotlin
val bold = TypefaceManager.getTypefaceByStyle(
    "Noto Nastaliq Urdu", TypeWidth.NORMAL, TypeWeight.BOLD, TypeSlope.PLAIN
)
```

`getTypefaceByFamilyId` does the same for a family ID.

There is one registry for the whole process. Matching, grouping and ordering are done by Core, and Kotlin only finds the `Typeface` object that belongs to the answer. Registering the same typeface twice, or using a tag that is taken, throws an `IllegalArgumentException`.

## Frames, lines and runs

A `FrameResolver` holds the settings of a layout: the size, the alignment, the spacing, the number of lines, truncation and justification. It is meant to be reused, but only by one thread at a time.

Truncation has two settings on purpose. `isTruncationEnabled` turns it on, and `truncationPlace` says where the "…" goes. This way, you can turn truncation off without forgetting the place.

The results never change once they are made:

- A **`ComposedFrame`** knows its size and its lines, and can tell which line is at a point or a position.
- A **`ComposedLine`** has an origin, an ascent and a descent. Its `runs` are in *visual* order, from left to right, which for bidirectional text is not the order of reading.
- A **`GlyphRun`** has the glyphs, their positions, and the look they share.

A run also has a *cluster map*, which connects characters to glyphs. The two rarely match one to one: a ligature is one glyph for several characters, and an accented letter can be several glyphs for one. Placing a caret and finding the character under a finger both rely on it.

The glyph IDs, offsets, advances and cluster maps are lists that look straight into the memory of Core, see [Bridging Tehreer Core](bridging.md#nothing-is-converted-until-it-is-asked-for).

An internal class, `LineLocator`, finds the lines of a frame that a rectangle touches. The scrolling views use it to draw only what is on the screen.

## Drawing

Core decides what is drawn where, and in which order: backgrounds, glyphs, underlines, shadows. It cannot draw on a `Canvas` though. So the wrapper gives it a handful of callbacks, and Core calls them with coordinates that are ready to use:

| Callback | What the wrapper does |
|----------|-----------------------|
| `drawGlyphImage` | Draws the bitmap of a glyph, clipped if it is a part of a ligature |
| `fillRect` | Fills a background, an underline or a strikethrough |
| `drawReplacement` | Lets a `TextReplacement` or a `ReplacementSpan` draw itself |
| `beginShadow`, `endShadow` | Puts the shadow on the paint, and takes it off again |

The callbacks are installed only while a draw call runs, by a `Drawing` object on the native stack. A replacement is found by the handle that its run has, so it does not matter whether the text was edited after the frame was made.

`GlyphRun.draw`, `ComposedLine.draw` and `ComposedFrame.draw` all take a renderer, a canvas and a point. For a frame, it is the top left corner. For a line, it is the corner of its frame too, and the origin of the line is added to it, so the lines of a frame can be drawn one by one at the same point. For a run, it is where the run starts on its baseline, and its own origin is not added.

`ComposedFrame.draw` has one more job. Before the text, it paints the `LineBackgroundSpan`s and the `LeadingMarginSpan`s, which Core knows nothing about. Lines that are drawn one by one do not have them, so the scrolling views do not show them.

**A shadow is not drawn on a hardware accelerated canvas.** `Canvas` has no support for it there.

### Glyph images

The bitmaps come from a `GlyphCache`, which keeps recently used glyphs up to a number of bytes. All renderers share `GlyphCache.default` unless you give them another.

Core makes the image of a glyph, and the wrapper makes a `Bitmap` of it when it is first drawn. The bitmap is attached to the image in Core, and its size is reported, so that the cache counts it against its capacity.

### Drawing glyphs yourself

`Renderer` can also work with bare glyphs. `drawGlyphs`, `computeInkBox` and `generatePath` accept any `IntList` of glyph IDs, `PointList` of offsets and `FloatList` of advances:

```kotlin
renderer.typeface = run.typeface
renderer.typeSize = run.typeSize
renderer.scaleX = run.scaleX
renderer.scaleY = run.scaleY
renderer.obliqueness = run.obliqueness
renderer.writingDirection = run.writingDirection
renderer.drawGlyphs(canvas, run.glyphIds, run.glyphOffsets, run.glyphAdvances)
```

The lists are copied into arrays for the call, as they do not have to come from Core.

A renderer keeps little in Kotlin: the typeface, the glyph cache and a `Paint`. Its other properties read and write the settings of Core directly.

## Adding a new attribute

Kotlin hands an attribute to C++ as the number of its type and 64 bits of value, and reads it back the same way. When Core learns a new attribute, these are the places that have to know about it:

1. `Attribute` gets a case, and `Attribute.Name` gets its name.
2. `AttributeType` in `NativeAttributes.kt` gets the number from `TRAttribute.h`, and `withNativeAttributes` there learns how to pack the value.
3. `makeAttribute` in `Typesetter.cpp` unpacks it, and `toBits` in the same file packs it again when it is read.
4. `Typesetter.createAttribute` makes the Kotlin object again.
5. If Android has a span for it, `SpannedConverter` and `Typesetter.createSpans` convert it, and the table in the KDoc of `Typesetter` lists it.
6. `GlyphRun` exposes it if it changes how a run looks.
7. `MutableTypesetterTest` gets a test for it.

The numbers of the types are the weak spot. If Core renumbers one, everything still compiles, and the wrong attribute is set.
