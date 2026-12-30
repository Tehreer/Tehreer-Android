# Widgets, Compose and demo

Most apps never touch a typesetter. They use one of the four views, which put the pieces of [Text layout and drawing](text-layout.md) together:

| | Short text | Long text that scrolls |
|---|---|---|
| **Android views** (`widget`) | `TLabel` | `TTextView` |
| **Jetpack Compose** (`compose.ui`) | `StyledText` | `ScrollableText` |

Each of them takes a plain string, a `Spanned` or a `Typesetter` that you prepared yourself. A string or a `Spanned` also needs a typeface, as nothing is displayed without one. The typeface and the size of the view are only defaults, so the spans of the text override them.

This guide explains how the views work inside, and then takes a look at the demo app. Core knows nothing about views, so everything here is Kotlin on top of the public API and the internal `LineLocator`.

## Short text

`TLabel` and `StyledText` lay out the whole text at once, on the main thread. That is fine for a few paragraphs.

`StyledText` lays out its text twice. The first pass answers the question of Compose about how large the text wants to be, so it wraps the frame tightly around the lines. The second pass uses the size that the text really got, which can be larger. Without it, centered text would be centered in the tight frame and not in the view. This is why the width that `onFrameReady` reports is the one of the view.

## Long text

An article can have thousands of lines, so `TTextView` and `ScrollableText` share two ideas.

**The work is done in the background:** typeset the text, break it into lines, and measure the area that each line covers. If a property changes in the meantime, the work is cancelled and started again. Typesetting is a separate step, so a change of the width does not typeset the text again. The previous layout stays on the screen until the new one is ready.

**Only the lines near the screen are drawn.** `LineLocator` finds the lines that are visible in a rectangle. It uses the *ink box* of each line, the area that its glyphs really cover. In a script like Nastaliq, letters often reach far above and below their line, and would be cut off otherwise.

The two views differ in how they do it:

- `TTextView` is a `ScrollView` around an internal `TextContainer`, which has a small `LineView` for each line near the screen and reuses these views while you scroll. The steps of the background work are the tasks in `TextLayoutTasks.kt`.
- `ScrollableText` has no children. It draws the visible lines onto its own canvas, and its layout runs in coroutines on `Dispatchers.Default`.

When the layout of a `TTextView` changes, for example after a rotation, the view remembers the first visible character and scrolls back to it. The reader does not lose their place.

### Scrolling and asking in Compose

What you command and what you ask goes through a state object that you hold: a `StyledTextState` or a `ScrollableTextState`. It works like the `LazyListState` of Compose:

```kotlin
val state = rememberScrollableTextState()
val scope = rememberCoroutineScope()

ScrollableText(
    spanned = article,
    state = state,
    typeface = typeface,
    textSize = 20.sp
)

Button(onClick = { scope.launch { state.scrollToOffset(0.0f, animate = true) } }) {
    Text("Back to top")
}
```

`scrollToCharIndex` scrolls to a position in the text. You can call it right away: if the text is not laid out yet, the call waits until it is.

Both states answer the same questions about the text: which character is at a point, which rectangles a range covers, and where the caret of a position is. They share the code for it, in `ComposedFrameQueries.kt`. The rectangles cover the text itself, so the spaces that hang at the end of a line are not in them. Until there is a layout, the answer is `null` or an empty list.

In `TTextView`, similar questions are methods of the view, such as `getCharIndexForPosition` and `getSelectionRects`. Its rectangles follow the convention of a text selection instead: when a range continues on the next line, they go on to the edge of the text.

## Highlights, taps and links

`ScrollableText` can color ranges of the text, such as search results:

```kotlin
ScrollableText(
    text = "Find the word here",
    typeface = typeface,
    highlights = listOf(TextHighlight(9, 13, 0x66FFEB3B)),
    onTap = { charIndex ->
        // The position of the character that was tapped, or null outside the text.
    }
)
```

A highlight is painted behind the text and never causes a new layout. One that spans several lines covers the full width between its first and its last line, as a selection of Android does.

`StyledText` has no highlights. Draw them yourself, from the rectangles that its state gives you.

Links are the business of the views that scroll. They are the `ClickableSpan`s of the text, found in the `Spanned` that you gave, or in the `toSpanned()` of your typesetter. This includes a `URLSpan`.

- `ScrollableText` calls `onClick` of the span that is tapped, unless you handle it with `onLinkClick`. `isLinkInteractionEnabled` turns links off.
- `TTextView` asks its `onSpanClickListener` first, which also hears about taps on a replacement, such as an inline image. A link is highlighted while it is pressed, and `linksClickable` turns links off. A `SpanTouchHandler` only watches the touches, so a drag that starts on a link still scrolls.

## Views inside a text

A `ViewAttachment` reserves room in the text of a `TTextView` and fills it with a real `View`: a video, a map, a button, or a `ComposeView`. It either stands on a line of its own (`BLOCK`) or sits inside a line (`INLINE`).

```kotlin
class VideoAttachment : ViewAttachment() {
    override val height = 600

    override fun createView(context: Context): View = VideoView(context)
}
```

Set it on an object replacement character `U+FFFC`, with `Attribute.Replacement` or like a span.

**Its size.** With a `height` of `WRAP_CONTENT`, which is the default, the view is made and measured before the lines are, so the first layout is already right. A view that changes its size later calls `requestResize()` on its attachment, which lays out the lines again without typesetting the text.

**Its life.** The view is made when its line comes near the screen, and dropped when the line is far away again. `viewAttachmentPrefetchDistance` of the text view says how near. If the view should keep its state, return `true` from `retainWhenOffscreen`.

**Leaving the window.** When the text view leaves its window, it clears `ViewAttachment.view`, and sets it again when it comes back. A typesetter can outlive an activity, and would otherwise keep the view, and the activity with it, in memory.

An attachment is for one place in one text that is shown. It cannot be shared by two text views at the same time.

## Defaults

The views start with the same settings, whether they are made in code, in an XML layout or in Compose. They are the defaults of Core and of `Renderer`: a line height multiplier of 1, a stroke radius of 0.5 pixels, butt caps and round joins. The text is black, and is aligned to its leading edge.

The size of the text is 16, which is in pixels for the widgets and in `sp` for Compose.

A shadow can be set on a `TLabel` only. It is not drawn on a hardware accelerated canvas, so the label has to be on a software layer (`setLayerType(View.LAYER_TYPE_SOFTWARE, null)`) to show it.

## The demo app

The `demo` module is a Compose app for Android 7.0 (API 24) and later, with Material 3 and Navigation 3. It is a good place to see the API in use and to try out a change:

```bash
./gradlew :demo:installDebug
```

| Screen | What it shows |
|--------|---------------|
| `StyledTextScreen`, `ScrollableTextScreen` | The Compose functions |
| `VariableFontsScreen` | Variation axes, named styles and color palettes |
| `TypefaceInfoScreen`, `GlyphsScreen`, `GlyphInfoScreen` | What is inside a font |
| `ShapingScreen` | The glyphs that `ShapingEngine` picks for a text |
| `BidiScreen` | How the bidirectional algorithm divides a text into runs |
| `LicensesScreen` | The licenses of the libraries and fonts |

The code is divided into `screens`, with one file for each screen, and `ui`, with one for each reusable piece. The fonts and the texts are in `demo/src/main/assets`. Each screen and piece has a `@Preview`, so you can work on one without running the app. A preview has no native library though, so it cannot show text that Tehreer draws.

The colors come from the system where it offers them. In light mode the background is white (`ui/DemoTheme.kt`).

The demo has no XML layouts and does not use the widgets. `TLabel` and `TTextView` are covered by the instrumented tests in the `widget` package.
