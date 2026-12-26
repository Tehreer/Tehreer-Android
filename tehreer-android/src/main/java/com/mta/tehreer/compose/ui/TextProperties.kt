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

import android.text.Spanned
import android.text.SpannedString
import androidx.compose.ui.graphics.toArgb
import com.mta.tehreer.graphics.DrawStyle
import com.mta.tehreer.graphics.Renderer
import com.mta.tehreer.graphics.StrokeCap
import com.mta.tehreer.graphics.StrokeJoin
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.layout.Attribute
import com.mta.tehreer.layout.BreakMode
import com.mta.tehreer.layout.FrameResolver
import com.mta.tehreer.layout.TextAlignment
import com.mta.tehreer.layout.TruncationPlace
import com.mta.tehreer.layout.Typesetter

/*
 * What [StyledText] and [ScrollableText] have in common: where the text comes from, how its frame
 * is resolved and how it is drawn.
 */

/** Where the text of a text composable comes from. */
internal sealed class TextSource {
    /** There is nothing to show. */
    object None : TextSource()

    /** A spanned text with the attributes that apply where its spans give none. */
    data class SpannedSource(val spanned: Spanned, val defaultAttributes: List<Attribute>) : TextSource()

    /**
     * A typesetter that is made by the caller and stays owned by it. It is compared by identity: a
     * mutable typesetter can be edited after it is shown, and would then be equal to its new copy.
     */
    class TypesetterSource(val typesetter: Typesetter) : TextSource() {
        override fun equals(other: Any?) = other is TypesetterSource && typesetter === other.typesetter
        override fun hashCode() = System.identityHashCode(typesetter)
    }

    /** Makes the typesetter of the source, or `null` if there is nothing to show. */
    fun createTypesetter(): Typesetter? {
        return when (this) {
            is None -> null
            is TypesetterSource -> typesetter
            is SpannedSource -> Typesetter(spanned, defaultAttributes)
        }
    }

    companion object {
        /**
         * Picks the source from what a caller gave: a typesetter wins, else a spanned text or a
         * string with the typeface and the size as defaults. Without a typeface there is nothing
         * to show.
         */
        fun of(
            string: String?,
            spanned: Spanned?,
            typesetter: Typesetter?,
            typeface: Typeface?,
            textSizePx: Float
        ): TextSource {
            if (typesetter != null) {
                return TypesetterSource(typesetter)
            }

            val text = spanned ?: string?.let { SpannedString(it) }
            if (typeface == null || text.isNullOrEmpty()) {
                return None
            }

            return SpannedSource(
                text, listOf(Attribute.Typeface(typeface), Attribute.TypeSize(textSizePx))
            )
        }
    }
}

/** The settings that decide the lines of a frame, in the units that [FrameResolver] has. */
internal data class FrameSettings(
    val textAlignment: TextAlignment = TextAlignment.LEADING,
    val truncationMode: BreakMode = BreakMode.LINE,
    val truncationPlace: TruncationPlace = TruncationPlace.END,
    val isTruncationEnabled: Boolean = false,
    val isJustificationEnabled: Boolean = false,
    val justificationLevel: Float = 1.0f,
    val maxLines: Int? = null,
    val extraLineSpacing: Float = 0.0f,
    val lineHeightMultiplier: Float = 1.0f
) {
    fun apply(resolver: FrameResolver) {
        resolver.textAlignment = textAlignment
        resolver.truncationMode = truncationMode
        resolver.truncationPlace = truncationPlace
        resolver.isTruncationEnabled = isTruncationEnabled
        resolver.isJustificationEnabled = isJustificationEnabled
        resolver.justificationLevel = justificationLevel
        resolver.maxLines = maxLines
        resolver.extraLineSpacing = extraLineSpacing
        resolver.lineHeightMultiplier = lineHeightMultiplier
    }
}

/** The settings that decide how the glyphs are drawn. The colors are in ARGB. */
internal data class RendererSettings(
    val textColor: Int,
    val drawStyle: DrawStyle = DrawStyle.FILL,
    val strokeColor: Int = 0xFF000000.toInt(),
    val strokeRadius: Float = 0.5f,
    val strokeCap: StrokeCap = StrokeCap.BUTT,
    val strokeJoin: StrokeJoin = StrokeJoin.ROUND,
    val strokeMiter: Float = 1.0f
) {
    fun apply(renderer: Renderer) {
        renderer.foregroundColor = textColor
        renderer.drawStyle = drawStyle
        renderer.strokeColor = strokeColor
        renderer.strokeRadius = strokeRadius
        renderer.strokeCap = strokeCap
        renderer.strokeJoin = strokeJoin
        renderer.strokeMiter = strokeMiter
    }
}

/** Everything that a text composable shows and draws with. */
internal data class TextProperties(
    val source: TextSource,
    val frame: FrameSettings,
    val renderer: RendererSettings
)
