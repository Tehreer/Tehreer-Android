# Text, layout and drawing

Read this before working on `Typesetter`, spans and attributes, `TypefaceManager`, `FrameResolver`, glyph buffers, `Renderer` or drawing. Repo rules are in `AGENTS.md`; handles, lifetimes and mapping rules are in [bridging.md](bridging.md).

## Typesetter and MutableTypesetter

Core merged the text into the typesetter, so there is no separate text class. The two classes follow `TRTypesetterRef` and `TRMutableTypesetterRef`:

- `Typesetter` does not change once made, so it can be shared between threads. It exposes the text (`string`, `spanned`, `getAttributes`, `getAttribute`, `toSpanned`), boundaries and lines.
- `MutableTypesetter : Typesetter` can be edited (`append`, `insert`, `delete`, `replace`, `setString`, `setAttribute`, `setAttributes`, `removeAttribute`, `beginEditing`/`endEditing`). It is not thread safe.
- `copy()` gives an immutable typesetter and `mutableCopy()` a mutable one. Both are Core copies, and the immutable one shares the shaping of the paragraphs.

Core shapes each paragraph when it is made or changed, and an editing batch defers that to `endEditing()`: build a text with many attributes in one batch. No line, break, boundary or copy is available inside a batch. Core cannot say whether a batch is open and does not allow batches to nest, so Kotlin keeps a flag and throws.

A typesetter that is made from a `Spanned` edits a temporary `MutableTypesetter` and keeps a copy of it. What the wrapper keeps next to the Core object:

- `typefaces`: the `Typeface` of each handle that was set;
- `holders`: the `ReplacementHolder` of each Core replacement, by its handle;
- `defaultAttributes`, as they were given (Core has them too, but does not report them);
- the source `Spanned`, with the spans that Core does not know (`ClickableSpan`, `LineBackgroundSpan`, …).

Lines and frames do not depend on edits made after them: Core gives them their own data, and a mutable typesetter gives them a snapshot of the two maps (`lineTypefaces`, `lineHolders`). A mutable typesetter has no source text: its `spanned` is made from the attributes each time it is asked for, including by `createFrame`, so spans that Core does not know are not in its frames.

## Spans and attributes

A typesetter is read and edited through `Attribute`, a sealed class with a case for each Core attribute. A `Spanned` only makes a typesetter (`SpannedConverter`) or comes out of one (`toSpanned`); there is no editing by spans.

| Span | Attribute |
|------|-----------|
| `TypefaceSpan` (of this library), `TypeSizeSpan`, `AbsoluteSizeSpan` | typeface, type size |
| `StyleSpan`, `android.text.style.TypefaceSpan`, `TextAppearanceSpan`, `RelativeSizeSpan` | resolved by `RunStyle` into typeface and size (families and styles come from `TypefaceManager`) |
| `ScaleXSpan` | horizontal scale |
| `SuperscriptSpan`, `SubscriptSpan` | baseline offset |
| `ReplacementSpan` (wrapped in a `SpanReplacement`), a `TextReplacement` such as `ViewAttachment` | replacement |
| `ForegroundColorSpan`, `BackgroundColorSpan` | foreground and background color |
| `UnderlineSpan`, `StrikethroughSpan` | underline, strikethrough |
| `DecorationColorSpan` | decoration color |
| `LocaleSpan` | language (`ShapingEngine.getLanguageTag`) |
| `OpenTypeFeaturesSpan` | font features |
| `AlignmentSpan` (normal, center, opposite) | text alignment (leading, center, trailing) |
| `LeadingMarginSpan`, `LeadingMarginSpan2` | first line head indent, head indent, first indent line count |

- **Default attributes** go to Core as they are, all but replacements, and Core applies them where the text sets nothing. The converter only sets what a span changes, resolving a contextual span against the default typeface, size and horizontal scale.
- A typesetter made from a `Spanned` needs a typeface on every character, from its spans or from the default attributes.
- `toSpanned()` makes spans from attributes again. Attributes without a span, and the default attributes, are not in it; a resolved span comes back as what it resolved into.
- Removing a paragraph attribute from a part of a paragraph does nothing: the range is shrunk to the paragraphs that it covers whole.
- A replacement is meant for a single character, ideally the object replacement character `U+FFFC`. The converter makes one Core replacement for a `ReplacementSpan`, `setAttribute` one for each call. A `SpanReplacement` keeps the text, the range and the typeface metrics from when it was made. Core asks for the room each time it lays the text out: a `ViewAttachment` answers for the width of the frame, a `ReplacementSpan` through `getSize`.

Kotlin hands an attribute to the natives as its type and 64 bits of value (`NativeAttributes.kt`, `makeAttribute` in `Typesetter.cpp`), and reads it back the same way (`toBits`, `Typesetter.makeAttribute`). The types are mirrored by number in `AttributeType`. **Check them against `TRAttribute.h` whenever Core moves**: a renumbered type compiles and fails silently.

To support a new Core attribute: the case and the name in `Attribute`, its bits in `withNativeAttributes`, both natives in `Typesetter.cpp`, `Typesetter.makeAttribute`, and, if Android has a span for it, `SpannedConverter`, `makeSpans` and the table in the KDoc of `Typesetter`. Test it in `MutableTypesetterTest`.

## Typeface registry, frame resolver, glyph buffers

- `TypefaceManager` bridges `TRTypefaceManager`: tags and family IDs are positive `Int`s (0 is none), and matching, grouping and ordering are Core's. Kotlin only maps a Core handle back to the registered `Typeface`. The registry is process-global.
- `FrameResolver` owns a `TRFrameResolverRef`; each property reads from and writes to Core. `truncationPlace` and `isTruncationEnabled` are separate, as in Core. It is a mutable configuration object.
- `GlyphRun` and `ShapingResult` expose glyph IDs, offsets, advances and cluster maps as `IntList`, `PointList` and `FloatList` over the memory of Core. `Renderer` takes those list types and copies them into arrays for the call.
- `LineLocator(frame, renderer)` finds the lines of a frame that a rectangle touches; `TTextView` uses it to cull lines.

## Drawing

Core draws; the wrapper supplies primitives.

- `GlyphRun.draw`, `ComposedLine.draw` and `ComposedFrame.draw` call `TRGlyphRunDraw`, `TRComposedLineDraw` and `TRComposedFrameDraw`. The origin is that of the run on its baseline, of the container of the line (Core adds the line origin) and of the frame.
- For the length of a draw call, a `Drawing` on the stack installs `TRDrawCallbacks` on the renderer (`drawGlyphImage`, `fillRect`, `drawReplacement`, `beginShadow`, `endShadow`) and removes them at the end. Glyphs are drawn as bitmaps; there is no glyph path callback.
- Core only positions a replacement. `ReplacementDrawer` finds the holder by the replacement handle of the run, so edits that move the text do not matter, and draws it.
- `ComposedFrame.draw` first paints the `LineBackgroundSpan`s and `LeadingMarginSpan`s of its source text in Kotlin, then draws the frame.
- `Renderer` writes each setting to Core when it is set, and Core restores the renderer after drawing. `Renderer.drawGlyphs` draws glyphs that are not in a run through `TRRendererEnumerateGlyphPlacements`, and applies the shadow itself. A shadow is not rendered on a hardware accelerated canvas.
- A glyph bitmap is created once per glyph image and cached on it; `GlyphImage.bitmap` returns that same bitmap, so it must never be modified.
