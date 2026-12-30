/*
 * Copyright (C) 2026 Muhammad Tayyab Akram
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.mta.tehreer.compose.ui

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.Spanned
import android.text.SpannedString
import android.text.style.ClickableSpan
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.mta.tehreer.graphics.DrawStyle
import com.mta.tehreer.graphics.Renderer
import com.mta.tehreer.graphics.StrokeCap
import com.mta.tehreer.graphics.StrokeJoin
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.layout.ComposedFrame
import com.mta.tehreer.layout.FrameResolver
import com.mta.tehreer.layout.LineLocator
import com.mta.tehreer.layout.TextAlignment
import com.mta.tehreer.layout.Typesetter
import com.mta.tehreer.layout.style.TypeSizeSpan
import com.mta.tehreer.layout.style.TypefaceSpan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.floor

/** The color of a highlight that has none, a translucent blue. */
private const val DEFAULT_HIGHLIGHT_COLOR = 0x6633B5E5

/**
 * Displays a long text that scrolls vertically, in a scroll view of its own. The text is laid out
 * once for the width that it has, and only the lines that are on the screen are drawn, so even a
 * text of thousands of lines scrolls without laying anything out again. The layout runs off the
 * main thread, and the previous layout stays on the screen until the new one is ready.
 *
 * Give it the size of the scroll view with `modifier`; it fills the space that it is given. The
 * [state] scrolls it and answers the questions about the text.
 *
 * It is the counterpart of `ScrollableText` of Tehreer-Cocoa, and of `TTextView` of
 * Tehreer-ReactNative for what that adds to it: [highlights], links, [contentPadding] and the
 * taps. The shadow of a renderer is not supported, as it cannot be drawn on a hardware canvas.
 *
 * @param modifier The modifier to apply to the scroll view.
 * @param text The text to display.
 * @param state The state of the scroll.
 * @param typeface The typeface of the text. Nothing is displayed without it.
 * @param textSize The size of the text.
 * @param textAlignment The alignment of each line.
 * @param textColor The default color of the text.
 * @param extraLineSpacing The extra space that is added after each line, in pixels. It is
 *     resolved before [lineHeightMultiplier].
 * @param lineHeightMultiplier The multiplier that is applied on the height of each line. It is
 *     resolved after [extraLineSpacing]; the text stays in the middle of the line.
 * @param isJustificationEnabled Whether to justify the lines.
 * @param justificationLevel How much of the extra space of a line is spread, from `0` to `1`.
 * @param separatorColor The color of a line that is drawn below each line of text, or `null` for
 *     none.
 * @param drawStyle How the glyphs are drawn.
 * @param strokeColor The color of the outline, if the draw style strokes.
 * @param strokeRadius Half of the width of the stroke, in pixels.
 * @param strokeCap The shape at the end of an open outline.
 * @param strokeJoin The shape at the corners of an outline.
 * @param strokeMiter The limit at which a miter is cut off.
 * @param contentPadding The space between the edges of the view and the text. The text is laid
 *     out for the width that is left, and the padding scrolls with it.
 * @param highlights The ranges to cover with a color, behind the text.
 * @param highlightColor The color of the highlights that have none of their own.
 * @param isLinkInteractionEnabled Whether the [ClickableSpan]s of the text respond to a tap.
 * @param onLinkClick Called when a link is tapped, with the span and its range. It defaults to
 *     calling `onClick` of the span.
 * @param onTap Called when the text is tapped, with the index of the char under the finger, or
 *     `null` if there is no char there.
 */
@Composable
fun ScrollableText(
    modifier: Modifier = Modifier,
    text: String,
    state: ScrollableTextState = rememberScrollableTextState(),
    typeface: Typeface? = null,
    textSize: TextUnit = 16.sp,
    textAlignment: TextAlignment = TextAlignment.LEADING,
    textColor: Color = Color.Black,
    extraLineSpacing: Float = 0.0f,
    lineHeightMultiplier: Float = 1.0f,
    isJustificationEnabled: Boolean = false,
    justificationLevel: Float = 1.0f,
    separatorColor: Color? = null,
    drawStyle: DrawStyle = DrawStyle.FILL,
    strokeColor: Color = Color.Black,
    strokeRadius: Float = 0.5f,
    strokeCap: StrokeCap = StrokeCap.BUTT,
    strokeJoin: StrokeJoin = StrokeJoin.ROUND,
    strokeMiter: Float = 1.0f,
    contentPadding: PaddingValues = PaddingValues(),
    highlights: List<TextHighlight> = emptyList(),
    highlightColor: Color = Color(DEFAULT_HIGHLIGHT_COLOR),
    isLinkInteractionEnabled: Boolean = true,
    onLinkClick: ((span: ClickableSpan, fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onTap: ((charIndex: Int?) -> Unit)? = null
) {
    ScrollableText(
        modifier = modifier,
        input = ScrollableTextInput.Spans(SpannedString(text)),
        state = state,
        typeface = typeface,
        textSize = textSize,
        textAlignment = textAlignment,
        textColor = textColor,
        extraLineSpacing = extraLineSpacing,
        lineHeightMultiplier = lineHeightMultiplier,
        isJustificationEnabled = isJustificationEnabled,
        justificationLevel = justificationLevel,
        separatorColor = separatorColor,
        drawStyle = drawStyle,
        strokeColor = strokeColor,
        strokeRadius = strokeRadius,
        strokeCap = strokeCap,
        strokeJoin = strokeJoin,
        strokeMiter = strokeMiter,
        contentPadding = contentPadding,
        highlights = highlights,
        highlightColor = highlightColor,
        isLinkInteractionEnabled = isLinkInteractionEnabled,
        onLinkClick = onLinkClick,
        onTap = onTap
    )
}

/**
 * Displays a spanned text, see the overload of a plain text. The spans that Tehreer understands
 * set the attributes of their ranges, see `Typesetter`; the [ClickableSpan]s are the links.
 *
 * @param spanned The spanned text to display.
 */
@Composable
fun ScrollableText(
    modifier: Modifier = Modifier,
    spanned: Spanned,
    state: ScrollableTextState = rememberScrollableTextState(),
    typeface: Typeface? = null,
    textSize: TextUnit = 16.sp,
    textAlignment: TextAlignment = TextAlignment.LEADING,
    textColor: Color = Color.Black,
    extraLineSpacing: Float = 0.0f,
    lineHeightMultiplier: Float = 1.0f,
    isJustificationEnabled: Boolean = false,
    justificationLevel: Float = 1.0f,
    separatorColor: Color? = null,
    drawStyle: DrawStyle = DrawStyle.FILL,
    strokeColor: Color = Color.Black,
    strokeRadius: Float = 0.5f,
    strokeCap: StrokeCap = StrokeCap.BUTT,
    strokeJoin: StrokeJoin = StrokeJoin.ROUND,
    strokeMiter: Float = 1.0f,
    contentPadding: PaddingValues = PaddingValues(),
    highlights: List<TextHighlight> = emptyList(),
    highlightColor: Color = Color(DEFAULT_HIGHLIGHT_COLOR),
    isLinkInteractionEnabled: Boolean = true,
    onLinkClick: ((span: ClickableSpan, fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onTap: ((charIndex: Int?) -> Unit)? = null
) {
    ScrollableText(
        modifier = modifier,
        input = ScrollableTextInput.Spans(spanned),
        state = state,
        typeface = typeface,
        textSize = textSize,
        textAlignment = textAlignment,
        textColor = textColor,
        extraLineSpacing = extraLineSpacing,
        lineHeightMultiplier = lineHeightMultiplier,
        isJustificationEnabled = isJustificationEnabled,
        justificationLevel = justificationLevel,
        separatorColor = separatorColor,
        drawStyle = drawStyle,
        strokeColor = strokeColor,
        strokeRadius = strokeRadius,
        strokeCap = strokeCap,
        strokeJoin = strokeJoin,
        strokeMiter = strokeMiter,
        contentPadding = contentPadding,
        highlights = highlights,
        highlightColor = highlightColor,
        isLinkInteractionEnabled = isLinkInteractionEnabled,
        onLinkClick = onLinkClick,
        onTap = onTap
    )
}

/**
 * Displays the text of a typesetter, see the overload of a plain text. The typesetter has its own
 * default attributes, so there is no typeface or text size. The typesetter is only read, it stays
 * owned by the caller; pass a new object to show an edited mutable typesetter.
 *
 * @param typesetter The typesetter that holds the text.
 */
@Composable
fun ScrollableText(
    modifier: Modifier = Modifier,
    typesetter: Typesetter,
    state: ScrollableTextState = rememberScrollableTextState(),
    textAlignment: TextAlignment = TextAlignment.LEADING,
    textColor: Color = Color.Black,
    extraLineSpacing: Float = 0.0f,
    lineHeightMultiplier: Float = 1.0f,
    isJustificationEnabled: Boolean = false,
    justificationLevel: Float = 1.0f,
    separatorColor: Color? = null,
    drawStyle: DrawStyle = DrawStyle.FILL,
    strokeColor: Color = Color.Black,
    strokeRadius: Float = 0.5f,
    strokeCap: StrokeCap = StrokeCap.BUTT,
    strokeJoin: StrokeJoin = StrokeJoin.ROUND,
    strokeMiter: Float = 1.0f,
    contentPadding: PaddingValues = PaddingValues(),
    highlights: List<TextHighlight> = emptyList(),
    highlightColor: Color = Color(DEFAULT_HIGHLIGHT_COLOR),
    isLinkInteractionEnabled: Boolean = true,
    onLinkClick: ((span: ClickableSpan, fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onTap: ((charIndex: Int?) -> Unit)? = null
) {
    ScrollableText(
        modifier = modifier,
        input = ScrollableTextInput.Ready(typesetter),
        state = state,
        typeface = null,
        textSize = 16.sp,
        textAlignment = textAlignment,
        textColor = textColor,
        extraLineSpacing = extraLineSpacing,
        lineHeightMultiplier = lineHeightMultiplier,
        isJustificationEnabled = isJustificationEnabled,
        justificationLevel = justificationLevel,
        separatorColor = separatorColor,
        drawStyle = drawStyle,
        strokeColor = strokeColor,
        strokeRadius = strokeRadius,
        strokeCap = strokeCap,
        strokeJoin = strokeJoin,
        strokeMiter = strokeMiter,
        contentPadding = contentPadding,
        highlights = highlights,
        highlightColor = highlightColor,
        isLinkInteractionEnabled = isLinkInteractionEnabled,
        onLinkClick = onLinkClick,
        onTap = onTap
    )
}

private sealed class ScrollableTextInput {
    class Spans(val spanned: Spanned) : ScrollableTextInput()
    class Ready(val typesetter: Typesetter) : ScrollableTextInput()
}

@Composable
private fun ScrollableText(
    modifier: Modifier,
    input: ScrollableTextInput,
    state: ScrollableTextState,
    typeface: Typeface?,
    textSize: TextUnit,
    textAlignment: TextAlignment,
    textColor: Color,
    extraLineSpacing: Float,
    lineHeightMultiplier: Float,
    isJustificationEnabled: Boolean,
    justificationLevel: Float,
    separatorColor: Color?,
    drawStyle: DrawStyle,
    strokeColor: Color,
    strokeRadius: Float,
    strokeCap: StrokeCap,
    strokeJoin: StrokeJoin,
    strokeMiter: Float,
    contentPadding: PaddingValues,
    highlights: List<TextHighlight>,
    highlightColor: Color,
    isLinkInteractionEnabled: Boolean,
    onLinkClick: ((ClickableSpan, Int, Int) -> Unit)?,
    onTap: ((Int?) -> Unit)?
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val view = LocalView.current

    val textSizePx = with(density) { textSize.toPx() }
    val paddingLeft = with(density) { contentPadding.calculateLeftPadding(layoutDirection).toPx() }
    val paddingRight = with(density) { contentPadding.calculateRightPadding(layoutDirection).toPx() }
    val paddingTop = with(density) { contentPadding.calculateTopPadding().toPx() }
    val paddingBottom = with(density) { contentPadding.calculateBottomPadding().toPx() }

    var viewWidth by remember { mutableIntStateOf(0) }
    var viewHeight by remember { mutableIntStateOf(0) }

    val rendererSettings = RendererSettings(
        textColor = textColor.toArgb(),
        drawStyle = drawStyle,
        strokeColor = strokeColor.toArgb(),
        strokeRadius = strokeRadius,
        strokeCap = strokeCap,
        strokeJoin = strokeJoin,
        strokeMiter = strokeMiter
    )
    val currentRendererSettings by rememberUpdatedState(rendererSettings)

    // The typesetter is made once for a text, a typeface and a size.
    val source = remember(input, typeface, textSizePx) {
        when (input) {
            is ScrollableTextInput.Ready -> TextSource.TypesetterSource(input.typesetter)
            is ScrollableTextInput.Spans -> TextSource.of(null, input.spanned, null, typeface, textSizePx)
        }
    }
    // It is held as a source, which is compared by the identity of its typesetter.
    val resolvedSource by produceState<TextSource.TypesetterSource?>(null, source) {
        value = withContext(Dispatchers.Default) {
            source.createTypesetter()?.let { TextSource.TypesetterSource(it) }
        }
    }

    val frameSettings = FrameSettings(
        textAlignment = textAlignment,
        isJustificationEnabled = isJustificationEnabled,
        justificationLevel = justificationLevel,
        extraLineSpacing = extraLineSpacing,
        lineHeightMultiplier = lineHeightMultiplier
    )
    val frameWidth = (viewWidth - paddingLeft - paddingRight).coerceAtLeast(0.0f)

    // The frame resolves in the background, and the last layout stays until the next is ready.
    val layout by produceState<ScrollableTextLayout?>(null, resolvedSource, frameWidth, frameSettings) {
        val text = resolvedSource?.typesetter
        if (text == null || text.length == 0 || frameWidth <= 0.0f) {
            value = null
        } else {
            value = withContext(Dispatchers.Default) {
                val resolver = FrameResolver()
                frameSettings.apply(resolver)
                resolver.typesetter = text
                resolver.frameWidth = frameWidth
                resolver.frameHeight = Float.POSITIVE_INFINITY
                resolver.fitsHorizontally = false
                resolver.fitsVertically = true

                val frame = resolver.createFrame(0, text.length)
                val renderer = Renderer()
                currentRendererSettings.apply(renderer)

                ScrollableTextLayout(frame, LineLocator(frame, renderer))
            }
        }
    }

    val contentHeight = layout?.let { ceil(it.frame.height + paddingTop + paddingBottom).toInt() } ?: 0
    SideEffect {
        state.update(layout, viewHeight, contentHeight, paddingTop)
    }

    val renderer = remember { Renderer() }
    val highlightPaths = remember(layout, highlights) {
        layout?.let { current -> buildHighlightPaths(current.frame, highlights) } ?: emptyList()
    }

    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLinkClick by rememberUpdatedState(onLinkClick)
    val currentSource by rememberUpdatedState(resolvedSource)
    val currentInput by rememberUpdatedState(input)

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged {
                viewWidth = it.width
                viewHeight = it.height
            }
            .scrollable(
                state = state.scrollableState,
                orientation = Orientation.Vertical,
                reverseDirection = true
            )
            .pointerInput(isLinkInteractionEnabled) {
                detectTapGestures { position ->
                    val frame = state.composedFrame
                    val charIndex = frame?.let {
                        state.getCharIndexAtPosition(
                            position.x - paddingLeft,
                            position.y + state.scrollOffset - paddingTop
                        )
                    }

                    if (charIndex != null && isLinkInteractionEnabled) {
                        // The spans are those of the text that was given, else of the typesetter.
                        val spanned = (currentInput as? ScrollableTextInput.Spans)?.spanned
                            ?: currentSource?.typesetter?.toSpanned()
                        val span = spanned?.getSpans(charIndex, charIndex, ClickableSpan::class.java)
                            ?.firstOrNull()

                        if (span != null) {
                            val handler = currentOnLinkClick
                            if (handler != null) {
                                handler(span, spanned.getSpanStart(span), spanned.getSpanEnd(span))
                            } else {
                                span.onClick(view)
                            }
                        }
                    }

                    currentOnTap?.invoke(charIndex)
                }
            }
            .drawBehind {
                drawLines(
                    state = state,
                    layout = layout,
                    renderer = renderer,
                    rendererSettings = rendererSettings,
                    separatorColor = separatorColor,
                    highlightPaths = highlightPaths,
                    highlights = highlights,
                    highlightColor = highlightColor,
                    paddingLeft = paddingLeft,
                    paddingTop = paddingTop
                )
            }

    )
}

private fun buildHighlightPaths(frame: ComposedFrame, highlights: List<TextHighlight>): List<Path> {
    return highlights.map { highlight ->
        // A range that reaches past the text covers nothing, as the text may change in the same
        // composition.
        if (highlight.toIndex > frame.endIndex || highlight.fromIndex < frame.startIndex) {
            Path()
        } else {
            frame.generateSelectionPath(highlight.fromIndex, highlight.toIndex)
        }
    }
}

private fun DrawScope.drawLines(
    state: ScrollableTextState,
    layout: ScrollableTextLayout?,
    renderer: Renderer,
    rendererSettings: RendererSettings,
    separatorColor: Color?,
    highlightPaths: List<Path>,
    highlights: List<TextHighlight>,
    highlightColor: Color,
    paddingLeft: Float,
    paddingTop: Float
) {
    if (layout == null) {
        return
    }

    val scrollOffset = state.scrollOffset
    val frame = layout.frame
    val canvas = drawContext.canvas.nativeCanvas

    rendererSettings.apply(renderer)

    val visibleBounds = RectF(0.0f, scrollOffset - paddingTop, frame.width, scrollOffset - paddingTop + size.height)
    var indexes = IntArray(64)
    var count = layout.locator.findLines(visibleBounds, indexes)
    if (count > indexes.size) {
        indexes = IntArray(count)
        count = layout.locator.findLines(visibleBounds, indexes)
    }

    canvas.save()
    canvas.translate(paddingLeft, paddingTop - scrollOffset)

    if (highlightPaths.isNotEmpty()) {
        val paint = Paint()
        paint.style = Paint.Style.FILL
        for ((i, path) in highlightPaths.withIndex()) {
            paint.color = highlights[i].color ?: highlightColor.toArgb()
            canvas.drawPath(path, paint)
        }
    }

    val separatorPaint = separatorColor?.let {
        Paint().apply {
            color = it.toArgb()
            strokeWidth = 1.0f
            style = Paint.Style.STROKE
        }
    }

    for (position in 0 until count) {
        val line = frame.lines[indexes[position]]

        if (separatorPaint != null) {
            val lineBottom = line.originY - line.ascent + line.height
            val separatorY = floor(lineBottom - separatorPaint.strokeWidth / 2.0f)
            canvas.drawLine(0.0f, separatorY, ceil(frame.width), separatorY, separatorPaint)
        }

        line.draw(renderer, canvas, 0.0f, 0.0f)
    }

    canvas.restore()
}
