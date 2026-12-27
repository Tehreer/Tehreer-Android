# Text, layout and drawing

Read this before working on `Typesetter`, spans and attributes, `TypefaceManager`, `FrameResolver`, glyph buffers, `Renderer` or drawing. Repo rules are in `AGENTS.md`; handles, lifetimes and mapping rules are in [bridging.md](bridging.md).

## Typesetter and MutableTypesetter

Core merged the text into the typesetter, so there is no separate text class. The two classes follow `TRTypesetterRef` and `TRMutableTypesetterRef`:

- `Typesetter` does not change once made, so it can be shared between threads. It exposes the text (`string`, `getAttributes`, `getAttribute`, `toSpanned`, `equals`), boundaries and lines.
- `MutableTypesetter : Typesetter` can be edited (`append`, `insert`, `delete`, `replace`, `setString`, `setAttribute`, `setAttributes`, `removeAttribute`, `beginEditing`/`endEditing`). It is not thread safe.
- `copy()` gives an immutable typesetter and `mutableCopy()` a mutable one. Both are Core copies, and the immutable one shares the shaping of the paragraphs.

Core shapes each paragraph when it is made or changed, and an editing batch defers that to `endEditing()`: build a text with many attributes in one batch. No line, break, boundary or copy is available inside a batch. Core cannot say whether a batch is open and does not allow batches to nest, so Kotlin keeps a flag and throws.

A typesetter that is made from a `Spanned` edits a temporary `MutableTypesetter` and keeps a copy of it. What the wrapper keeps next to the Core object:

- `typefaces`: the `Typeface` of each handle that was set;
- `holders`: the `ReplacementHolder` of each Core replacement in the text, by its handle;
- `defaultAttributes`, as they were given (Core has them too, but does not report them);
- the result of `toSpanned()`, until an edit.

No typesetter keeps the `Spanned` that it was made from: what it knows of a text is in its attributes. Lines and frames do not depend on edits made after them: Core gives them their own data, a mutable typesetter gives them a snapshot of the two maps (`lineTypefaces`, `lineHolders`), and a frame keeps the `toSpanned()` of the time it was made, whose spans it paints.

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
| `FontFeaturesSpan`, and the font feature settings of a `TextAppearanceSpan` from Android 10 (`FontFeatureSettings.kt`), which the former overrides | font features |
| `AlignmentSpan` (normal, center, opposite) | text alignment (leading, center, trailing) |
| `LeadingMarginSpan`, `LeadingMarginSpan2` | first line head indent, head indent, first indent line count, and the leading margin unless it is a `LeadingMarginSpan.Standard` |
| `URLSpan` (not a subclass) | link |
| any other `ClickableSpan` | clickable |
| `LineBackgroundSpan` | line background |

The last four are **registered attributes** (`CustomAttributes.cpp`), which hold a string or a list of spans. They are registered in `JNI_OnLoad`, as Core takes them only before the first typesetter. Only the link is in the paint group, so that glyph runs split where it changes and `GlyphRun.link` can report it. The other three exist only here, so that `toSpanned()` gives the spans back and frames can paint them.

- A character has one value of an attribute, so where two links or two spans of a value (a color, say) overlap, the later one is kept. The value of the clickable, leading margin and line background attributes is the list of all the spans that cover the range, so nested ones are all kept and `toSpanned()` gives each back over its whole range.
- The indents of overlapping margins add up, and `toSpanned()` gives what the margin spans do not indent by as a `LeadingMarginSpan.Standard` before them. It sets the spans in the order in which they start, which is the order in which a frame paints them.
- A margin span applies to whole paragraphs, also when it is empty; `ParagraphInput` finds them.
- The native value refers to its spans weakly, and the typesetter keeps them (`Typesetter.spans`). A strong reference would leak: a span often refers to a screen that holds the typesetter, and the garbage collector does not see a cycle that goes through Core.
- A span object can be in a `Spanned` only once: one that was set on separate ranges is on the last of them.

- **Default attributes** go to Core as they are, all but replacements, and Core applies them where the text sets nothing. The converter only sets what a span changes, resolving a contextual span against the default typeface, size and horizontal scale.
- A typesetter made from a `Spanned` needs a typeface on every character, from its spans or from the default attributes.
- `toSpanned()` makes spans from attributes again. Attributes without a span, and the default attributes, are not in it; a resolved span comes back as what it resolved into.
- Removing a paragraph attribute from a part of a paragraph does nothing: the range is shrunk to the paragraphs that it covers whole.
- A replacement is meant for a single character, ideally the object replacement character `U+FFFC`. There is one Core replacement for a `TextReplacement` object and a way of placing it (block or inline), found through `ReplacementHolder.of`, so that typesetters with the same replacement are equal. The table (`WeakInterner`) keeps neither the object nor the holder alive; the typesetters, lines and frames do. A `ReplacementSpan` becomes one `SpanReplacement` for the characters that it replaces and the typeface metrics where it starts, found the same way. The span is given only those characters, as nothing around them can be part of what two typesetters share. Core asks for the room each time it lays the text out: a `ViewAttachment` answers for the width of the frame, a `ReplacementSpan` through `getSize`.

Kotlin hands an attribute to the natives as its type and 64 bits of value (`NativeAttributes.kt`, `makeAttribute` in `Typesetter.cpp`), and reads it back the same way (`toBits`, `Typesetter.createAttribute`). The types are mirrored by number in `AttributeType`. **Check them against `TRAttribute.h` whenever Core moves**: a renumbered type compiles and fails silently.

To support a new Core attribute: the case and the name in `Attribute`, its bits in `withNativeAttributes`, both natives in `Typesetter.cpp`, `Typesetter.createAttribute`, and, if Android has a span for it, `SpannedConverter`, `createSpans` and the table in the KDoc of `Typesetter`. Test it in `MutableTypesetterTest`.

## Typeface registry, frame resolver, glyph buffers

- `TypefaceManager` bridges `TRTypefaceManager`: tags and family IDs are positive `Int`s (0 is none), and matching, grouping and ordering are Core's. Kotlin only maps a Core handle back to the registered `Typeface`. The registry is process-global.
- `FrameResolver` owns a `TRFrameResolverRef`; each property reads from and writes to Core. `truncationPlace` and `isTruncationEnabled` are separate, as in Core. It is a mutable configuration object.
- `GlyphRun` and `ShapingResult` expose glyph IDs, offsets, advances and cluster maps as `IntList`, `PointList` and `FloatList` over the memory of Core. `Renderer` takes those list types and copies them into arrays for the call.
- `LineLocator(frame, renderer)` finds the lines of a frame that a rectangle touches; `TTextView` uses it to cull lines. It is internal.

## Drawing

Core draws; the wrapper supplies primitives.

- `GlyphRun.draw`, `ComposedLine.draw` and `ComposedFrame.draw` call `TRGlyphRunDraw`, `TRComposedLineDraw` and `TRComposedFrameDraw`. The origin is that of the run on its baseline, of the container of the line (Core adds the line origin) and of the frame.
- For the length of a draw call, a `Drawing` on the stack installs `TRDrawCallbacks` on the renderer (`drawGlyphImage`, `fillRect`, `drawReplacement`, `beginShadow`, `endShadow`) and removes them at the end. Glyphs are drawn as bitmaps; there is no glyph path callback.
- Core only positions a replacement. `ReplacementDrawer` finds the holder by the replacement handle of the run, so edits that move the text do not matter, and draws it.
- `ComposedFrame.draw` first paints the `LineBackgroundSpan`s and `LeadingMarginSpan`s of its source text in Kotlin, then draws the frame. The source text is the `toSpanned()` of the typesetter, made on the first draw if the typesetter is immutable (`Typesetter.frameSource`), as the views that draw line by line do not need it. The spans get a `Paint` that is made for each draw, as they can change it while another thread draws the same frame.
- `Renderer` writes each setting to Core when it is set, and Core restores the renderer after drawing. `Renderer.drawGlyphs` draws glyphs that are not in a run through `TRRendererEnumerateGlyphPlacements`, and applies the shadow itself. A shadow is not rendered on a hardware accelerated canvas.
- A glyph bitmap is created once per glyph image and cached on it; `GlyphImage.bitmap` returns that same bitmap, so it must never be modified. Its size is told to Core with `TRGlyphImageSetNativeByteCount`, so the capacity of the `GlyphCache` covers it.
