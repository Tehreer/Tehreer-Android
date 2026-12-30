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

package com.mta.tehreer.widget

import android.content.Context
import android.text.SpannedString
import android.util.AttributeSet
import android.util.Xml
import android.view.View
import androidx.test.platform.app.InstrumentationRegistry
import com.mta.tehreer.graphics.DrawStyle
import com.mta.tehreer.graphics.StrokeJoin
import com.mta.tehreer.layout.Typesetter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.xmlpull.v1.XmlPullParser

class TLabelTest {
    private class CountingLabel(context: Context) : TLabel(context) {
        var invalidateCount = 0
            private set

        override fun invalidate() {
            super.invalidate()
            invalidateCount += 1
        }
    }

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** The attributes of a layout that has none of this library. */
    private fun <T> withForeignAttributes(block: (AttributeSet) -> T): T {
        return context.resources.getLayout(android.R.layout.simple_list_item_1).use { parser ->
            while (parser.next() != XmlPullParser.START_TAG) { }

            block(Xml.asAttributeSet(parser))
        }
    }

    @Test
    fun hitTestWithoutText() {
        // Given
        val label = onMain { TLabel(context) }

        // When
        val index = onMain { label.hitTestPosition(10.0f, 10.0f) }

        // Then
        assertEquals(-1, index)
    }

    @Test
    fun typesetterOfAnEmptyTextShowsNothing() {
        // Given
        val label = onMain { TLabel(context) }
        val unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)

        // When
        onMain {
            label.typesetter = Typesetter(SpannedString(""))
            label.measure(unspecified, unspecified)
        }

        // Then
        assertNull(label.composedFrame)
        assertEquals(0, label.measuredWidth)
        assertEquals(0, label.measuredHeight)
    }

    @Test
    fun drawStyleRedrawsTheLabel() {
        // Given
        val label = onMain { CountingLabel(context) }
        val before = label.invalidateCount

        // When
        onMain { label.drawStyle = DrawStyle.STROKE }

        // Then
        assertTrue(label.invalidateCount > before)
    }

    @Test
    fun defaultsAreTheSameInLayoutsAndInCode() {
        // Given
        val created = onMain { TLabel(context) }

        // When
        val inflated = onMain { withForeignAttributes { TLabel(context, it) } }

        // Then
        assertEquals(1.0f, inflated.lineHeightMultiplier, 0.0f)
        assertEquals(StrokeJoin.ROUND, inflated.strokeJoin)
        assertEquals(created.lineHeightMultiplier, inflated.lineHeightMultiplier, 0.0f)
        assertEquals(created.extraLineSpacing, inflated.extraLineSpacing, 0.0f)
        assertEquals(created.strokeJoin, inflated.strokeJoin)
        assertEquals(created.strokeCap, inflated.strokeCap)
        assertEquals(created.strokeRadius, inflated.strokeRadius, 0.0f)
        assertEquals(created.strokeMiter, inflated.strokeMiter, 0.0f)
        assertEquals(created.drawStyle, inflated.drawStyle)
        assertEquals(created.textSize, inflated.textSize, 0.0f)
        assertEquals(created.textColor, inflated.textColor)
        assertEquals(created.truncationPlace, inflated.truncationPlace)
        assertEquals(created.maxLines, inflated.maxLines)
        assertEquals(created.gravity, inflated.gravity)
    }

    @Test
    fun defaultsOfATextViewAreTheSameInLayoutsAndInCode() {
        // Given
        val created = onMain { TTextView(context) }

        // When
        val inflated = onMain { withForeignAttributes { TTextView(context, it) } }

        // Then
        assertEquals(1.0f, created.lineHeightMultiplier, 0.0f)
        assertEquals(StrokeJoin.ROUND, created.strokeJoin)
        assertEquals(created.lineHeightMultiplier, inflated.lineHeightMultiplier, 0.0f)
        assertEquals(created.strokeJoin, inflated.strokeJoin)
    }
}
