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

import android.graphics.Point
import android.text.Spanned
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.sp
import com.mta.tehreer.graphics.DrawStyle
import com.mta.tehreer.graphics.StrokeCap
import com.mta.tehreer.graphics.StrokeJoin
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.layout.BreakMode
import com.mta.tehreer.layout.TextAlignment
import com.mta.tehreer.layout.TruncationPlace
import com.mta.tehreer.layout.Typesetter

/**
 * Displays a text that is as big as it needs to be, up to the space that it is given. It is the
 * counterpart of `StyledText` of Tehreer-Cocoa and of `TLabel` of Tehreer-ReactNative; use
 * [ScrollableText] for a long text that scrolls. The shadow of a renderer is not supported, as it
 * cannot be drawn on a hardware canvas.
 *
 * @param modifier The modifier to apply to the text.
 * @param text The text to display.
 * @param typeface The typeface of the text. Nothing is displayed without it.
 * @param textSize The size of the text.
 * @param textAlignment The alignment of each line.
 * @param textColor The default color of the text.
 * @param truncationMode How the last line is truncated in case of overflow.
 * @param truncationPlace Where the last line is truncated.
 * @param isTruncationEnabled Whether to truncate the last line in case of overflow.
 * @param maxLines The most lines to show, or `null` for no limit.
 * @param extraLineSpacing The extra space that is added after each line, in pixels. It is
 *     resolved before [lineHeightMultiplier].
 * @param lineHeightMultiplier The multiplier that is applied on the height of each line; the text
 *     stays in the middle of the line.
 * @param drawStyle How the glyphs are drawn.
 * @param strokeColor The color of the outline, if the draw style strokes.
 * @param strokeRadius Half of the width of the stroke, in pixels.
 * @param strokeCap The shape at the end of an open outline.
 * @param strokeJoin The shape at the corners of an outline.
 * @param strokeMiter The limit at which a miter is cut off.
 * @param state The state that answers the questions about the text.
 * @param onTap Called when the text is tapped, with the index of the char under the finger, or
 *     `null` if there is no char there. Without it, a tap goes to what is around the text.
 * @param onFrameReady Called each time the text has been laid out for its size, with the number of
 *     its lines and the size of its frame in pixels.
 */
@Composable
fun StyledText(
    modifier: Modifier = Modifier,
    text: String,
    typeface: Typeface? = null,
    textSize: TextUnit = 16.sp,
    textAlignment: TextAlignment = TextAlignment.LEADING,
    textColor: Color = Color.Black,
    truncationMode: BreakMode = BreakMode.LINE,
    truncationPlace: TruncationPlace = TruncationPlace.END,
    isTruncationEnabled: Boolean = false,
    maxLines: Int? = null,
    extraLineSpacing: Float = 0.0f,
    lineHeightMultiplier: Float = 1.0f,
    drawStyle: DrawStyle = DrawStyle.FILL,
    strokeColor: Color = Color.Black,
    strokeRadius: Float = 0.5f,
    strokeCap: StrokeCap = StrokeCap.BUTT,
    strokeJoin: StrokeJoin = StrokeJoin.ROUND,
    strokeMiter: Float = 1.0f,
    state: StyledTextState = rememberStyledTextState(),
    onTap: ((charIndex: Int?) -> Unit)? = null,
    onFrameReady: ((lineCount: Int, width: Float, height: Float) -> Unit)? = null
) {
    val textSizePx = with(LocalDensity.current) { textSize.toPx() }

    StyledText(
        modifier = modifier,
        source = TextSource.of(text, null, null, typeface, textSizePx),
        textAlignment = textAlignment,
        textColor = textColor,
        truncationMode = truncationMode,
        truncationPlace = truncationPlace,
        isTruncationEnabled = isTruncationEnabled,
        maxLines = maxLines,
        extraLineSpacing = extraLineSpacing,
        lineHeightMultiplier = lineHeightMultiplier,
        drawStyle = drawStyle,
        strokeColor = strokeColor,
        strokeRadius = strokeRadius,
        strokeCap = strokeCap,
        strokeJoin = strokeJoin,
        strokeMiter = strokeMiter,
        state = state,
        onTap = onTap,
        onFrameReady = onFrameReady
    )
}

/**
 * Displays a spanned text, see the overload of a plain text. The spans that Tehreer understands
 * set the attributes of their ranges, see `Typesetter`.
 *
 * @param spanned The spanned text to display.
 */
@Composable
fun StyledText(
    modifier: Modifier = Modifier,
    spanned: Spanned,
    typeface: Typeface? = null,
    textSize: TextUnit = 16.sp,
    textAlignment: TextAlignment = TextAlignment.LEADING,
    textColor: Color = Color.Black,
    truncationMode: BreakMode = BreakMode.LINE,
    truncationPlace: TruncationPlace = TruncationPlace.END,
    isTruncationEnabled: Boolean = false,
    maxLines: Int? = null,
    extraLineSpacing: Float = 0.0f,
    lineHeightMultiplier: Float = 1.0f,
    drawStyle: DrawStyle = DrawStyle.FILL,
    strokeColor: Color = Color.Black,
    strokeRadius: Float = 0.5f,
    strokeCap: StrokeCap = StrokeCap.BUTT,
    strokeJoin: StrokeJoin = StrokeJoin.ROUND,
    strokeMiter: Float = 1.0f,
    state: StyledTextState = rememberStyledTextState(),
    onTap: ((charIndex: Int?) -> Unit)? = null,
    onFrameReady: ((lineCount: Int, width: Float, height: Float) -> Unit)? = null
) {
    val textSizePx = with(LocalDensity.current) { textSize.toPx() }

    StyledText(
        modifier = modifier,
        source = TextSource.of(null, spanned, null, typeface, textSizePx),
        textAlignment = textAlignment,
        textColor = textColor,
        truncationMode = truncationMode,
        truncationPlace = truncationPlace,
        isTruncationEnabled = isTruncationEnabled,
        maxLines = maxLines,
        extraLineSpacing = extraLineSpacing,
        lineHeightMultiplier = lineHeightMultiplier,
        drawStyle = drawStyle,
        strokeColor = strokeColor,
        strokeRadius = strokeRadius,
        strokeCap = strokeCap,
        strokeJoin = strokeJoin,
        strokeMiter = strokeMiter,
        state = state,
        onTap = onTap,
        onFrameReady = onFrameReady
    )
}

/**
 * Displays the text of a typesetter, see the overload of a plain text. The typesetter has its own
 * default attributes, so there is no typeface or text size. It is only read, it stays owned by the
 * caller.
 *
 * @param typesetter The typesetter that holds the text.
 */
@Composable
fun StyledText(
    modifier: Modifier = Modifier,
    typesetter: Typesetter,
    textAlignment: TextAlignment = TextAlignment.LEADING,
    textColor: Color = Color.Black,
    truncationMode: BreakMode = BreakMode.LINE,
    truncationPlace: TruncationPlace = TruncationPlace.END,
    isTruncationEnabled: Boolean = false,
    maxLines: Int? = null,
    extraLineSpacing: Float = 0.0f,
    lineHeightMultiplier: Float = 1.0f,
    drawStyle: DrawStyle = DrawStyle.FILL,
    strokeColor: Color = Color.Black,
    strokeRadius: Float = 0.5f,
    strokeCap: StrokeCap = StrokeCap.BUTT,
    strokeJoin: StrokeJoin = StrokeJoin.ROUND,
    strokeMiter: Float = 1.0f,
    state: StyledTextState = rememberStyledTextState(),
    onTap: ((charIndex: Int?) -> Unit)? = null,
    onFrameReady: ((lineCount: Int, width: Float, height: Float) -> Unit)? = null
) {
    StyledText(
        modifier = modifier,
        source = TextSource.TypesetterSource(typesetter),
        textAlignment = textAlignment,
        textColor = textColor,
        truncationMode = truncationMode,
        truncationPlace = truncationPlace,
        isTruncationEnabled = isTruncationEnabled,
        maxLines = maxLines,
        extraLineSpacing = extraLineSpacing,
        lineHeightMultiplier = lineHeightMultiplier,
        drawStyle = drawStyle,
        strokeColor = strokeColor,
        strokeRadius = strokeRadius,
        strokeCap = strokeCap,
        strokeJoin = strokeJoin,
        strokeMiter = strokeMiter,
        state = state,
        onTap = onTap,
        onFrameReady = onFrameReady
    )
}

@Composable
private fun StyledText(
    modifier: Modifier,
    source: TextSource,
    textAlignment: TextAlignment,
    textColor: Color,
    truncationMode: BreakMode,
    truncationPlace: TruncationPlace,
    isTruncationEnabled: Boolean,
    maxLines: Int?,
    extraLineSpacing: Float,
    lineHeightMultiplier: Float,
    drawStyle: DrawStyle,
    strokeColor: Color,
    strokeRadius: Float,
    strokeCap: StrokeCap,
    strokeJoin: StrokeJoin,
    strokeMiter: Float,
    state: StyledTextState,
    onTap: ((Int?) -> Unit)?,
    onFrameReady: ((Int, Float, Float) -> Unit)?
) {
    val properties = TextProperties(
        source = source,
        frame = FrameSettings(
            textAlignment = textAlignment,
            truncationMode = truncationMode,
            truncationPlace = truncationPlace,
            isTruncationEnabled = isTruncationEnabled,
            maxLines = maxLines,
            extraLineSpacing = extraLineSpacing,
            lineHeightMultiplier = lineHeightMultiplier
        ),
        renderer = RendererSettings(
            textColor = textColor.toArgb(),
            drawStyle = drawStyle,
            strokeColor = strokeColor.toArgb(),
            strokeRadius = strokeRadius,
            strokeCap = strokeCap,
            strokeJoin = strokeJoin,
            strokeMiter = strokeMiter
        )
    )

    StyledText(
        modifier = modifier,
        properties = properties,
        state = state,
        onTap = rememberUpdatedState(onTap),
        onFrameReady = rememberUpdatedState(onFrameReady)
    )
}

@Composable
private fun StyledText(
    modifier: Modifier,
    properties: TextProperties,
    state: StyledTextState,
    onTap: State<((Int?) -> Unit)?>,
    onFrameReady: State<((Int, Float, Float) -> Unit)?>
) {
    val manager = remember { StyledTextManager() }

    // Setup on first compose
    LaunchedEffect(Unit) {
        manager.setupProperties(properties)
    }
    // React to properties change
    LaunchedEffect(properties) {
        manager.updateProperties(properties)
    }

    val frame = manager.textFrame
    LaunchedEffect(frame) {
        state.update(frame)
        if (frame != null) {
            onFrameReady.value?.invoke(frame.lines.size, frame.width, frame.height)
        }
    }

    key(manager.refreshKey) {
        StyledTextLayout(
            modifier = modifier,
            manager = manager,
            state = state,
            onTap = onTap,
            content = {
                StyledTextCanvas(manager = manager)
            }
        )
    }
}

@Composable
private fun StyledTextLayout(
    modifier: Modifier,
    manager: StyledTextManager,
    state: StyledTextState,
    onTap: State<((Int?) -> Unit)?>,
    content: @Composable () -> Unit
) {
    // Detecting taps consumes them, so without a listener they are left to what is around the text,
    // such as a clickable row.
    val tapModifier = if (onTap.value != null) {
        Modifier.pointerInput(Unit) {
            detectTapGestures { position ->
                onTap.value?.invoke(state.getCharIndexAtPosition(position.x, position.y))
            }
        }
    } else {
        Modifier
    }

    Layout(
        content = content,
        modifier = modifier
            .onSizeChanged { newSize ->
                manager.refreshLayout(Point(newSize.width, newSize.height))
            }
            .then(tapModifier),
        measurePolicy = { measurables, constraints ->
            // Determine the container size to request from manager (in pixels).
            val containerWidth = if (constraints.hasBoundedWidth) {
                constraints.maxWidth
            } else {
                Int.MAX_VALUE
            }
            val containerHeight = if (constraints.hasBoundedHeight) {
                constraints.maxHeight
            } else {
                Int.MAX_VALUE
            }

            val frameSize = manager.determineFrameSize(containerWidth, containerHeight)

            // A layout that is smaller than its constraints is centered in them, and the text would
            // not be at the position that the state answers for.
            val widthPx = constraints.constrainWidth(
                frameSize?.x ?: (if (constraints.hasBoundedWidth) constraints.maxWidth else 0)
            )
            val heightPx = constraints.constrainHeight(
                frameSize?.y ?: (if (constraints.hasBoundedHeight) constraints.maxHeight else 0)
            )

            val placeable = measurables.firstOrNull()?.measure(
                Constraints.fixed(widthPx, heightPx)
            )
            layout(widthPx, heightPx) {
                placeable?.place(0, 0)
            }
        }
    )
}

@Composable
private fun StyledTextCanvas(
    manager: StyledTextManager
) {
    Canvas(modifier = Modifier) {
        val frame = manager.textFrame
        if (frame != null) {
            val nativeCanvas = drawContext.canvas.nativeCanvas
            frame.draw(manager.renderer, nativeCanvas, 0f, 0f)
        }
    }
}
