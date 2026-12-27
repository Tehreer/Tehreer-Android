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

package com.mta.tehreer.layout

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.LeadingMarginSpan
import android.text.style.LineBackgroundSpan
import androidx.test.platform.app.InstrumentationRegistry
import com.mta.tehreer.font.FontFile
import com.mta.tehreer.graphics.GlyphCache
import com.mta.tehreer.graphics.Renderer
import com.mta.tehreer.layout.style.TypeSizeSpan
import com.mta.tehreer.layout.style.TypefaceSpan
import com.mta.tehreer.util.FontFileStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Uses the same immutable object on many threads at once, from its very first use. */
class ThreadSafetyTest {
    private companion object {
        const val THREAD_COUNT = 8
        const val ROUND_COUNT = 50
        const val TEXT = "The quick brown fox jumps over the lazy dog.\nThe second paragraph is short.\nThird."
    }

    /** Paints the lines in the color of the thread, after all of the threads have set theirs. */
    private class ThreadColorSpan(private val barrier: CyclicBarrier) : LineBackgroundSpan {
        val color = ThreadLocal<Int>()

        override fun drawBackground(
            canvas: Canvas, paint: Paint, left: Int, right: Int, top: Int, baseline: Int, bottom: Int,
            text: CharSequence, start: Int, end: Int, lineNumber: Int
        ) {
            paint.color = color.get()!!
            barrier.await(10, TimeUnit.SECONDS)
            canvas.drawRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), paint)
        }
    }

    /** Runs the action on all of the threads at the same time, and returns what each of them got. */
    private fun <T> onThreads(action: (Int) -> T): List<T> {
        val executor = Executors.newFixedThreadPool(THREAD_COUNT)
        val start = CyclicBarrier(THREAD_COUNT)

        try {
            return List(THREAD_COUNT) { index ->
                executor.submit(Callable {
                    start.await(10, TimeUnit.SECONDS)
                    action(index)
                })
            }.map { it.get(60, TimeUnit.SECONDS) }
        } finally {
            executor.shutdownNow()
        }
    }

    private fun styled(text: String): SpannableStringBuilder {
        val spanned = SpannableStringBuilder(text)
        val typeface = FontFileStore.sudo.typefaces[0]
        spanned.setSpan(TypefaceSpan(typeface), 0, text.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        spanned.setSpan(TypeSizeSpan(18.0f), 0, text.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)

        return spanned
    }

    private fun frameOf(typesetter: Typesetter): ComposedFrame {
        val resolver = FrameResolver()
        resolver.typesetter = typesetter
        resolver.frameWidth = 200.0f
        resolver.frameHeight = 400.0f

        return resolver.createFrame(0, typesetter.length)
    }

    private fun draw(frame: ComposedFrame): Bitmap {
        val bitmap = Bitmap.createBitmap(200, 400, Bitmap.Config.ARGB_8888)
        frame.draw(Renderer(), Canvas(bitmap), 0.0f, 0.0f)

        return bitmap
    }

    @Test
    fun spansOfAFrameDoNotShareThePaintBetweenThreads() {
        // Given
        val span = ThreadColorSpan(CyclicBarrier(THREAD_COUNT))
        val spanned = styled("Hello")
        spanned.setSpan(span, 0, spanned.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        val frame = frameOf(Typesetter(spanned))
        val colors = List(THREAD_COUNT) { Color.rgb(10 + it * 20, 0, 0) }

        // When
        val drawn = onThreads { index ->
            span.color.set(colors[index])
            draw(frame).getPixel(199, 2)
        }

        // Then
        assertEquals(colors, drawn)
    }

    @Test
    fun frameIsFirstDrawnByManyThreadsAtOnce() {
        // Given
        val spanned = styled(TEXT)
        spanned.setSpan(
            LeadingMarginSpan.Standard(20, 5), 0, spanned.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE
        )
        val expected = draw(frameOf(Typesetter(spanned)))

        repeat(ROUND_COUNT) {
            val frame = frameOf(Typesetter(spanned))

            // When
            val bitmaps = onThreads { draw(frame) }

            // Then
            assertTrue(bitmaps.all { it.sameAs(expected) })
        }
    }

    @Test
    fun typesetterIsReadByManyThreadsAtOnce() {
        // Given
        val spanned = styled(TEXT)
        val expected = frameOf(Typesetter(spanned)).toString()

        repeat(ROUND_COUNT) {
            val typesetter = Typesetter(spanned)

            // When
            val results = onThreads {
                Triple(typesetter.toSpanned(), frameOf(typesetter).toString(), typesetter.copy() == typesetter)
            }

            // Then
            results.forEach { (text, description, isCopyEqual) ->
                assertSame(results[0].first, text)
                assertEquals(expected, description)
                assertTrue(isCopyEqual)
            }
        }
    }

    @Test
    fun lazyPropertiesAreMadeOnceForAllThreads() {
        repeat(ROUND_COUNT / 5) {
            // Given
            val context = InstrumentationRegistry.getInstrumentation().context
            val fontFile = context.assets.open("RocherColor.ttf").use { FontFile(it) }

            // When
            val typefaces = onThreads { fontFile.typefaces }
            val typeface = typefaces[0][0]
            val palettes = onThreads { typeface.predefinedPalettes }
            val names = onThreads { typeface.paletteEntryNames }
            val strikes = onThreads { typeface.bitmapStrikes }

            // Then
            assertTrue(typefaces.all { it === typefaces[0] })
            assertTrue(palettes[0] != null && palettes.all { it === palettes[0] })
            assertTrue(names[0] != null && names.all { it === names[0] })
            assertTrue(strikes.all { it === strikes[0] })
        }
    }

    @Test
    fun bitmapOfAGlyphImageIsMadeOnceForAllThreads() {
        // Given
        val renderer = Renderer()
        renderer.glyphCache = GlyphCache(1L shl 20)
        renderer.typeface = FontFileStore.sudo.typefaces[0]

        repeat(ROUND_COUNT) { round ->
            renderer.typeSize = 20.0f + round
            val image = renderer.getGlyphImage(renderer.typeface!!.getGlyphId('A'.code))!!

            // When
            val bitmaps = onThreads { image.bitmap }

            // Then
            assertTrue(bitmaps.all { it === bitmaps[0] })
        }
    }
}
