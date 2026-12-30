---
name: android-cocoa-parity
description: Keep the public API of Tehreer-Android on par with Tehreer-Cocoa. Use when verifying the Kotlin API against the Swift one after a change, porting a change from Cocoa, adding a public type or member, or deciding whether a difference from Cocoa is deliberate. Needs a checkout of the Tehreer-Cocoa repository.
---

# Parity with Cocoa

Public API stays on par with [`Tehreer-Cocoa`](https://github.com/Tehreer/Tehreer-Cocoa) (`Source/`, branch `main`), in Android terms: Typeface (+table data, bitmap strikes, glyph names, variants), FontFile, TypefaceManager/TypeFamily, Renderer, GlyphCache/GlyphImage, ShapingEngine/Result, Typesetter, FrameResolver, ComposedFrame/Line, GlyphRun, BidiAlgorithm/Paragraph/Line/Run/Pair, ScriptClassifier/Run, CodePoint/BidiClass/GeneralCategory/Script, widgets and Compose functions (UIKit and SwiftUI views there).

To check after a change:

1. Put both wrappers on the same Core (`android-core-sync`), or the difference may be Core's. Compare `git rev-parse HEAD:tehreer-core` here with `git rev-parse HEAD:Libraries/TehreerCore` there.
2. Go through the commits of Cocoa since the last pass, and decide for each whether the same defect or gap is here, by reading or testing the Kotlin code. Commits about Swift, SwiftPM or Xcode have nothing to port.
3. List the public members of the Kotlin class and compare them with the Swift ones, then compare behaviour: defaults, what is thrown, what counts as equal.
4. The Cocoa side has the same list in `.claude/skills/cocoa-android-parity/SKILL.md`. Either list can be out of date, so check the code before relying on an entry.

## Differences that are deliberate

- A typesetter is a class that does not change (`Typesetter`) and a subclass that can be edited (`MutableTypesetter`); Cocoa has one copy-on-write struct.
- `Spanned` stands where Cocoa has `NSAttributedString`: a typesetter is made from one and gives one back with `toSpanned()`. Android also has attributes of its own for the spans that Core does not know (clickable spans, leading margins, line backgrounds).
- What Swift does with value types (immutable structs) and `Sendable` is not ported. `substring` and `Range(codeUnitsOf:in:)` exist only in Cocoa, for `String.Index`; here the caller cuts the string by `startIndex` and `endIndex`.
- Names follow the platform: `startIndex`/`endIndex` and "char" where Cocoa has `codeUnitRange` and "code unit", `create…` where it has `make…`, `BidiAlgorithm.text` and `charBidiClasses` where it has `string` and `bidiClasses`. All of them count UTF-16 code units.
- A query that finds no char gives `-1` here in the widgets, where Cocoa gives `nil`. The states of Compose give `null`.
- `Typeface.getVariationInstance` and `getColorInstance` throw for a typeface without axes or palettes (`IllegalStateException`) and for a wrong count (`IllegalArgumentException`); Cocoa returns `nil` and fails a precondition.
- `TypefaceManager.getTypefaceTag`, `getTypefaceFamilyId` and `unregisterTypeface` throw for a typeface that is not registered; Cocoa returns `0` and does nothing.
- A weight that is between the named ones reads as the closest `TypeWeight`; Cocoa reads it as `.regular`.
- A font is read from an `InputStream`, a `File` or an asset. Cocoa also takes `Data`, for which a `ByteArrayInputStream` serves here.
- A link is a `String`, where Cocoa has a `URL`.
- There are no classes for the SFNT tables (Head, Hhea, Maxp, OS/2, Post, Name): `Typeface.getTableData` gives the bytes of a table.
- Coordinates and colors are `FloatArray` and `IntArray`.
- Font features are a `Set<FontFeature>` on both. Of many values for the same feature the greatest one is used on both. Both sort the features by tag and value on the way to Core, which compares them in their order, so that equal sets make equal attributes.
- A `ReplacementSpan` is given only the characters that it replaces, so that typesetters with the same span can be equal.
- The Compose functions use state objects that the caller holds; the SwiftUI views use modifiers, callbacks and a reader proxy. Compose `StyledText` has no highlights and no touch callback besides `onTap`: the caller draws from the rects of its state, and adds a `pointerInput` of its own.

## Differences that are not decided

These were found and left as they are. Ask before changing one side.

- An empty `Spanned` throws when a `Typesetter` is made from it (`typesetterOfEmptySpannedFails`), where Cocoa accepts an empty attributed string. An empty plain string is accepted on both, and so is an empty `Spanned` by `MutableTypesetter`.
- `Typeface.variationCoordinates` gives the coordinates that Core uses, limited to the range of their axis; Cocoa gives the ones that the instance was made with.
- A highlight of `ScrollableText` covers the whole width between its first and its last line (`generateSelectionPath`), as a selection of Android does; Cocoa covers only the text of each line.

## Decisions that hold in both wrappers

Check the code before relying on one of these.

- Core owns the logic; a wrapper does not work around Core.
- A text is read and edited through `Attribute`, one case per Core attribute (a sealed class here, an enum in Cocoa), and default attributes are a list of them. The styled string of the platform only makes a typesetter or comes out of one; there is no editing by spans.
- The slant is `obliqueness`, positive leans right, on the renderer and the glyph run. No skew property is kept beside it.
- Client-defined custom attributes are not supported. A wrapper registers its link, so that glyph runs split at link boundaries and report it, and on Android also the spans above. No new link API on the text views.
- `LineLocator` is internal.
- Content that takes the place of text is a `TextReplacement`; the one that shows a view is a `ViewAttachment`.
- Every default attribute that is given to a typesetter reaches Core, and a `false` underline or strikethrough switches off a default one.
- Composed frames, lines, glyph runs, shaping results, bidi paragraphs and bidi lines are equal by content only in Cocoa, where they are structs. On Android they are compared by identity; do not add `equals` to them. Typesetters are compared by Core on both (`TRTypesetterIsEqual`), so one replacement object is one Core replacement, and the `hashCode` of Android agrees with `equals`.
- A text replacement is for a single character, and has no leading, as the room that Core takes has none.
- The rects that `TTextView` gives for a range go on to the edge of the text where the range continues on another line. Those of the Compose states and the SwiftUI views cover only the text: one for each line, one more for each separate piece where the direction changes, and without the whitespace that hangs at the end of a line.
- Removing a paragraph attribute from a part of a paragraph does nothing.
- Public doc comments say what a caller can observe.
