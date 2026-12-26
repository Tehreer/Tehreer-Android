# Widgets, Compose and demo

Read this before working on the widgets, the Compose functions or the demo app. Repo rules are in `AGENTS.md`; the text and layout APIs that they use are in [text-layout.md](text-layout.md).

Core has no view-level object, so all of these keep the platform logic themselves and use `Typesetter`, `FrameResolver`, `ComposedFrame` and `LineLocator`.

## Widgets (`widget/`)

- `TLabel` is a `View` that typesets and lays out on the main thread.
- `TTextView` is a `ScrollView` over an internal `TextContainer`. The container runs typesetting, frame resolution and the making of the line locator as cancellable tasks on a background executor (`TextLayoutTasks.kt`) and posts each result to the main thread. It keeps views only for the lines near the visible part and reuses them (`LineView`), places the views of `ViewAttachment`s, and holds the scroll position by a character while the text is laid out again. When it leaves its window it clears `ViewAttachment.view`, as a typesetter that outlives the activity would keep the view, and sets it again when it comes back.
- Both give their typeface and size as default attributes, so the spans of a `Spanned` text override them (see [text-layout.md](text-layout.md)).
- Links are `ClickableSpan`s (`SpanTouchHandler`), found in the `Spanned` that was given, or in `toSpanned()` of a typesetter that was given.

## Compose (`compose/ui/`)

- `StyledText` draws one frame at its own size; `ScrollableText` scrolls a long text, lays it out on `Dispatchers.Default` and draws only the lines that are on screen. Each takes a `String`, a `Spanned` or a `Typesetter`.
- What a caller reads or commands goes through a state object that it holds (`StyledTextState`, `ScrollableTextState`), not through the layout objects.
- `ScrollableText` has `highlights`, `highlightColor`, `contentPadding`, `onTap` and, for `ClickableSpan`s, `isLinkInteractionEnabled` and `onLinkClick`. `StyledText` has `onTap` and `onFrameReady`.
- The frame queries that both states use are in `ComposedFrameQueries.kt`.

## Defaults

`Renderer` and the Compose functions have Core's stroke radius, 0.5. `TLabel` and `TTextView` start at 0.

## Demo (`demo/`)

- A Compose app (`minSdk` 24) with Material 3 and Navigation 3. It has no XML layouts and does not use the widgets.
- `screens/` has one file per screen and `ui/` one file per reusable piece. Each of them, the theme aside, has a `@Preview`.
- Fonts and texts are in `demo/src/main/assets`.
- The theme takes the colors of the system where it has them and is white in light mode (`ui/DemoTheme.kt`).
- Run it with `./gradlew :demo:installDebug`.
