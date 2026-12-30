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

package com.mta.tehreer.sfnt

import com.mta.tehreer.util.Assert.assertThrows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

import com.mta.tehreer.SubjectTestSuite
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.subject.SubjectBuilder
import com.mta.tehreer.util.DescriptionBuilder
import com.mta.tehreer.util.FontFileStore
import com.mta.tehreer.util.TypefaceStore

import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.junit.MockitoJUnitRunner

import java.util.Collections
import java.util.LinkedHashSet

@RunWith(MockitoJUnitRunner::class)
class ShapingEngineTest : SubjectTestSuite<ShapingEngine>(ShapingEngineBuilder()) {
    private companion object {
        private val DEFAULT_TEXT: String = "abcd"
    }

    class ShapingEngineBuilder : SubjectBuilder<ShapingEngine> {
        var typeface: Typeface? = null

        override fun buildSubject(): ShapingEngine {
            val shapingEngine = ShapingEngine()
            if (typeface != null) {
                shapingEngine.typeface = typeface
            }

            return shapingEngine
        }
    }

    var text = DEFAULT_TEXT
    var typeface: Typeface? = null

    init {
        onPreBuildSubject = { builder ->
            val subjectBuilder = builder as ShapingEngineBuilder
            subjectBuilder.typeface = typeface
        }
    }

    @Test
    fun nativePointers() {
        buildSubject({ subject ->
            // Then
            assertNotEquals(subject.nativeEngine, 0)
        })
    }

    @Test
    fun initialPropertyValues() {
        buildSubject({ subject ->
            // Then
            assertNull(subject.typeface)
            assertEquals(subject.typeSize, 16.0f, 0.0f)
            assertEquals(subject.scriptTag, SfntTag.make("DFLT"))
            assertEquals(subject.languageTag, SfntTag.make("dflt"))
            assertTrue(subject.fontFeatures.isEmpty())
            assertEquals(subject.writingDirection, WritingDirection.LEFT_TO_RIGHT)
            assertEquals(subject.shapingOrder, ShapingOrder.FORWARD)
        })
    }

    @Test
    fun typeSizePropertyForNegativeValue() {
        buildSubject({ subject ->
            // Then
            assertThrows(IllegalArgumentException::class.java,
                         { subject.typeSize = -1.0f })
        })
    }

    @Test
    fun typeSizePropertyForPositiveValue() {
        buildSubject({ subject ->
            // Given
            val typeSize: Float = 64.0f

            // When
            subject.typeSize = typeSize

            // Then
            assertEquals(subject.typeSize, typeSize, 0.0f)
        })
    }

    @Test
    fun typeSizePropertyForFractionalValue() {
        buildSubject({ subject ->
            // Given
            val typeSize: Float = 100.0f / 3.0f

            // When
            subject.typeSize = typeSize

            // Then
            assertEquals(subject.typeSize, typeSize, 0.0f)
        })
    }

    @Test
    fun scriptTagProperty() {
        buildSubject({ subject ->
            // Given
            val scriptTag = SfntTag.make("arab")

            // When
            subject.scriptTag = scriptTag

            // Then
            assertEquals(subject.scriptTag, scriptTag)
        })
    }

    @Test
    fun languageTagProperty() {
        buildSubject({ subject ->
            // Given
            val languageTag = SfntTag.make("URD ")

            // When
            subject.languageTag = languageTag

            // Then
            assertEquals(subject.languageTag, languageTag)
        })
    }

    @Test
    fun fontFeaturesPropertyForEmptySet() {
        buildSubject({ subject ->
            // Given
            val features: Set<FontFeature> = Collections.emptySet()

            // When
            subject.fontFeatures = features

            // Then
            assertTrue(subject.fontFeatures.isEmpty())
        })
    }

    @Test
    fun fontFeaturesPropertyForCustomValues() {
        buildSubject({ subject ->
            // Given
            val features = LinkedHashSet<FontFeature>()
            features.add(FontFeature(SfntTag.make("aalt"), 3))
            features.add(FontFeature(SfntTag.make("liga"), 0))
            features.add(FontFeature(SfntTag.make("cswh"), 1))

            // When
            subject.fontFeatures = features

            // Then
            assertEquals(subject.fontFeatures, features)
        })
    }

    @Test
    fun fontFeaturesPropertyForNegativeValue() {
        buildSubject({ subject ->
            // Given
            val tag = SfntTag.make("liga")

            // When
            subject.fontFeatures = setOf(FontFeature(tag, -1))

            // Then
            assertEquals(setOf(FontFeature(tag, 0)), subject.fontFeatures)
        })
    }

    @Test
    fun greatestValueOfAFontFeatureIsUsed() {
        // Given
        typeface = FontFileStore.sudo.typefaces[0]

        buildSubject({ subject ->
            val off = FontFeature(SfntTag.make("zero"), 0)
            val on = FontFeature(SfntTag.make("zero"), 1)

            fun shapeZero(vararg features: FontFeature): Int {
                subject.fontFeatures = linkedSetOf(*features)
                return subject.shapeText("0", 0, 1).glyphIds[0]
            }

            // When
            val plain = shapeZero(off)
            val slashed = shapeZero(on)
            val lastIsOn = shapeZero(off, on)
            val lastIsOff = shapeZero(on, off)

            // Then
            assertNotEquals(plain, slashed)
            assertEquals(slashed, lastIsOn)
            assertEquals(slashed, lastIsOff)
        })
    }

    @Test
    fun writingDirectionPropertyForValidValue() {
        buildSubject({ subject ->
            // Given
            val writingDirection = WritingDirection.RIGHT_TO_LEFT

            // When
            subject.writingDirection = writingDirection

            // Then
            assertEquals(subject.writingDirection, writingDirection)
        })
    }

    @Test
    fun shapingOrderPropertyForValidValue() {
        buildSubject({ subject ->
            // Given
            val shapingOrder = ShapingOrder.BACKWARD

            // When
            subject.shapingOrder = shapingOrder

            // Then
            assertEquals(subject.shapingOrder, shapingOrder)
        })
    }

    @Test(expected = IllegalStateException::class)
    fun shapeTextWithoutSpecifyingTypeface() {
        buildSubject({ subject ->
            // When
            subject.shapeText(text, 0, text.length)
        })
    }

    @Test
    fun shapeTextForInvalidRanges() {
        // Given
        typeface = TypefaceStore.nafeesWeb

        buildSubject({ subject ->
            val length = text.length

            // Then
            // Invalid Start
            assertThrows(IllegalArgumentException::class.java, "From Index: -1",
                         { subject.shapeText(text, -1, length) })

            // Invalid End
            assertThrows(IllegalArgumentException::class.java,
                         String.format("To Index: %d, Text Length: %d", length + 1, length),
                         { subject.shapeText(text, 0, length + 1) })

            // Empty Range
            assertThrows(IllegalArgumentException::class.java, "Bad Range: [1, 0)",
                         { subject.shapeText(text, 1, 0) })
        })
    }

    @Test
    fun shapeTextForFullRange() {
        // Given
        typeface = TypefaceStore.nafeesWeb

        buildSubject({ subject ->
            // When
            val result = subject.shapeText(text, 0, text.length)

            // Then
            assertNotNull(result)
        })
    }

    @Test
    fun describesItself() {
        buildSubject({ subject ->
            // Given
            val description = DescriptionBuilder
                    .of(ShapingEngine::class.java)
                    .put("typeface", subject.typeface)
                    .put("typeSize", subject.typeSize)
                    .put("scriptTag", SfntTag.toString(subject.scriptTag))
                    .put("languageTag", SfntTag.toString(subject.languageTag))
                    .put("fontFeatures", subject.fontFeatures)
                    .put("writingDirection", subject.writingDirection)
                    .put("shapingOrder", subject.shapingOrder)
                    .build()

            // When
            val string = subject.toString()

            // Then
            assertEquals(string, description)
        })
    }

    @Test
    fun getScriptDirectionForArabic() {
        // Given
        val scriptTag = SfntTag.make("arab")

        // When
        val writingDirection = ShapingEngine.getScriptDirection(scriptTag)

        // Then
        assertEquals(writingDirection, WritingDirection.RIGHT_TO_LEFT)
    }

    @Test
    fun getScriptDirectionForLatin() {
        // Given
        val scriptTag = SfntTag.make("latn")

        // When
        val writingDirection = ShapingEngine.getScriptDirection(scriptTag)

        // Then
        assertEquals(writingDirection, WritingDirection.LEFT_TO_RIGHT)
    }
}
