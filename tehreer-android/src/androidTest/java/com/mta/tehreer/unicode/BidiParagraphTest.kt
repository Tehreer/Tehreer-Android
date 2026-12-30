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

package com.mta.tehreer.unicode

import com.mta.tehreer.util.Assert.assertThrows
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue

import com.mta.tehreer.SubjectTestSuite
import com.mta.tehreer.collections.ByteList
import com.mta.tehreer.collections.Int8BufferByteList
import com.mta.tehreer.subject.SubjectBuilder
import com.mta.tehreer.util.DescriptionBuilder

import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class BidiParagraphTest : SubjectTestSuite<BidiParagraph>(BidiParagraphBuilder()) {
    private companion object {
        private val DEFAULT_TEXT: String = "abcdابجد"
        private val DEFAULT_LEVELS: ByteArray = byteArrayOf(0, 0, 0, 0, 1, 1, 1, 1)
    }

    class BidiParagraphBuilder : SubjectBuilder<BidiParagraph> {
        var text: String = DEFAULT_TEXT
        var startIndex: Int = 0
        var endIndex: Int = text.length
        var baseLevel: Byte = 0

        override fun buildSubject(): BidiParagraph {
            val bidiAlgorithm = BidiAlgorithm(text)
            return bidiAlgorithm.createParagraph(startIndex, endIndex, baseLevel)
        }
    }

    val text = DEFAULT_TEXT
    var startIndex = 0
    var endIndex = text.length
    var baseLevel: Byte = 0

    init {
        onPreBuildSubject = { builder ->
            val subjectBuilder = builder as BidiParagraphBuilder
            subjectBuilder.text = text
            subjectBuilder.startIndex = startIndex
            subjectBuilder.endIndex = endIndex
            subjectBuilder.baseLevel = baseLevel
        }
    }

    @Test
    fun creatorForLeftToRightHalf() {
        // Given
        startIndex = 0
        endIndex = 4
        baseLevel = 0

        // When
        buildSubject({ subject ->
            // Then
            assertEquals(subject.startIndex, startIndex)
            assertEquals(subject.endIndex, endIndex)
            assertEquals(subject.baseLevel, baseLevel)
        })
    }

    @Test
    fun creatorForRightToLeftHalf() {
        // Given
        startIndex = 4
        endIndex = 8
        baseLevel = 1

        // When
        buildSubject({ subject ->
            // Then
            assertEquals(subject.startIndex, startIndex)
            assertEquals(subject.endIndex, endIndex)
            assertEquals(subject.baseLevel, baseLevel)
        })
    }

    @Test
    fun creatorForMixedDirectionHalf() {
        // Given
        startIndex = 2
        endIndex = 6
        baseLevel = 0

        // When
        buildSubject({ subject ->
            // Then
            assertEquals(subject.startIndex, startIndex)
            assertEquals(subject.endIndex, endIndex)
            assertEquals(subject.baseLevel, baseLevel)
        })
    }

    @Test
    fun nativePointers() {
        buildSubject({ subject ->
            // Then
            assertNotEquals(subject.nativeBuffer, 0)
            assertNotEquals(subject.nativeParagraph, 0)
        })
    }

    @Test
    fun getEmbeddingLevels() {
        buildSubject({ subject ->
            // When
            val embeddingLevels = subject.embeddingLevels

            // Then
            assertTrue(embeddingLevels is Int8BufferByteList)
            assertEquals(embeddingLevels.size(), text.length)
            assertArrayEquals(embeddingLevels.toArray(), DEFAULT_LEVELS)
        })
    }

    @Test
    fun getOnwardRunForLeftToRightRun() {
        buildSubject({ subject ->
            // When
            val run = subject.getOnwardRun(0)

            // Then
            assertNotNull(run)
            assertEquals(run!!.startIndex, 0)
            assertEquals(run!!.endIndex, 4)
            assertEquals(run!!.embeddingLevel, 0.toByte())
        })
    }

    @Test
    fun getOnwardRunForRightToLeftRun() {
        buildSubject({ subject ->
            // When
            val run = subject.getOnwardRun(5)

            // Then
            assertNotNull(run)
            assertEquals(run!!.startIndex, 5)
            assertEquals(run!!.endIndex, 8)
            assertEquals(run!!.embeddingLevel, 1.toByte())
        })
    }

    @Test
    fun getOnwardRunFromEndIndex() {
        buildSubject({ subject ->
            // When
            val run = subject.getOnwardRun(8)

            // Then
            assertNull(run)
        })
    }

    @Test
    fun getLogicalRuns() {
        buildSubject({ subject ->
            // When
            val iterator: Iterator<BidiRun> = subject.logicalRuns

            // Then
            assertTrue(iterator is BidiParagraph.RunIterator)
            assertSame((iterator as BidiParagraph.RunIterator).owner, subject)
        })
    }

    @Test
    fun createLineForInvalidRange() {
        buildSubject({ subject ->
            // Then
            // Invalid Start
            assertThrows(IllegalArgumentException::class.java,
                         "From Index: -1, Paragraph Range: [0, 8)",
                         { subject.createLine(-1, 8) })

            // Invalid End
            assertThrows(IllegalArgumentException::class.java,
                         "To Index: 9, Paragraph Range: [0, 8)",
                         { subject.createLine(0, 9) })

            // Empty Range
            assertThrows(IllegalArgumentException::class.java, "Bad Range: [0, 0)",
                         { subject.createLine(0, 0) })
        })
    }

    @Test
    fun createLineForFullRange() {
        buildSubject({ subject ->
            // When
            val line = subject.createLine(startIndex, endIndex)

            // Then
            assertNotNull(line)
        })
    }

    @Test
    fun describesItself() {
        buildSubject({ subject ->
            // Given
            val description = DescriptionBuilder
                    .of(BidiParagraph::class.java)
                    .put("startIndex", startIndex)
                    .put("endIndex", endIndex)
                    .put("baseLevel", baseLevel)
                    .put("embeddingLevels", DEFAULT_LEVELS)
                    .put("logicalRuns", subject.logicalRuns)
                    .build()

            // When
            val string = subject.toString()

            // Then
            assertEquals(string, description)
        })
    }
}

