---
name: android-cocoa-parity
description: Keep the public API of Tehreer-Android on par with Tehreer-Cocoa. Use when verifying the Kotlin API against the Swift one after a change, porting a change from Cocoa, adding a public type or member, or deciding whether a difference from Cocoa is deliberate. Needs a checkout of the Tehreer-Cocoa repository.
---

# Parity with Cocoa

Public API stays on par with [`Tehreer-Cocoa`](https://github.com/Tehreer/Tehreer-Cocoa) (`Source/`, branch `main`), in Android terms: Typeface (+table data, bitmap strikes, glyph names, variants), FontFile, TypefaceManager/TypeFamily, Renderer, GlyphCache/GlyphImage, ShapingEngine/Result, Typesetter, FrameResolver, ComposedFrame/Line, GlyphRun, BidiAlgorithm/Paragraph/Line/Run/Pair, ScriptClassifier/Run, CodePoint/BidiClass/GeneralCategory/Script, widgets and Compose functions (UIKit and SwiftUI views there). To check after a change, list the public members of the Kotlin class and compare them with the Swift ones, then compare behaviour: defaults, what is thrown, what counts as equal. Both wrappers must be on the same Core, or the difference may be Core's.

## Differences that are deliberate

- A typesetter is a class that does not change (`Typesetter`) and a subclass that can be edited (`MutableTypesetter`); Cocoa has one copy-on-write struct.
- `Spanned` stands where Cocoa has `NSAttributedString`: a typesetter is made from one and gives one back with `toSpanned()`. Android also has attributes of its own for the spans that Core does not know (clickable spans, leading margins, line backgrounds).
- What Swift does with value types (immutable structs) and `Sendable` is not ported.
- `Typeface.getVariationInstance` and `getColorInstance` throw for a typeface without axes or palettes (`IllegalStateException`) and for a wrong count (`IllegalArgumentException`); Cocoa returns `nil` and fails a precondition.
- There are no classes for the SFNT tables (Head, Hhea, Maxp, OS/2, Post, Name): `Typeface.getTableData` gives the bytes of a table.
- Coordinates and colors are `FloatArray` and `IntArray`.
- A font feature is the `FontFeature` type and `ShapingEngine` has `fontFeatures`; Cocoa has dictionaries of tags, and its shaping engine has `openTypeFeatures`.
- `TextReplacement` has no `leading`, as the room that Core takes has none. Cocoa's protocol still declares one, which nothing reads.
- A `ReplacementSpan` is given only the characters that it replaces, so that typesetters with the same span can be equal.
- The Compose functions use state objects that the caller holds; the SwiftUI views use modifiers, callbacks and a reader proxy. Compose `StyledText` has no highlights: the caller draws them from the rects of its state.

## Decisions that hold in both wrappers

Check the code before relying on one of these.

- Core owns the logic; a wrapper does not work around Core.
- A text is read and edited through `Attribute`, one case per Core attribute (a sealed class here, an enum in Cocoa), and default attributes are a list of them. The styled string of the platform only makes a typesetter or comes out of one; there is no editing by spans.
- The slant is `obliqueness`, positive leans right, on the renderer and the glyph run. No skew property is kept beside it.
- Client-defined custom attributes are not supported. A wrapper registers its link, so that glyph runs split at link boundaries and report it, and on Android also the spans above. No new link API on the text views.
- `LineLocator` is internal.
- Content that takes the place of text is a `TextReplacement`; the one that shows a view is a `ViewAttachment`.
- Every default attribute that is given to a typesetter reaches Core, and a `false` underline or strikethrough switches off a default one.
- Composed frames, lines, glyph runs and shaping results are equal by content only in Cocoa, where they are structs. On Android they are compared by identity; do not add `equals` to them. Typesetters are compared by Core on both (`TRTypesetterIsEqual`), so one replacement object is one Core replacement, and the `hashCode` of Android agrees with `equals`.
- A text replacement is for a single character.
- Removing a paragraph attribute from a part of a paragraph does nothing.
- Public doc comments say what a caller can observe.
