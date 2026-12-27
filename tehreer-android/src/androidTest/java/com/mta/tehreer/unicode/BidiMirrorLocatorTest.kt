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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull

import org.junit.Before
import org.junit.Test

class BidiMirrorLocatorTest {
    private val DEFAULT_TEXT: String = "یہ ایک (car) ہے۔"

    private lateinit var bidiLine: BidiLine
    private lateinit var subject: BidiMirrorLocator

    @Before
    fun setUp() {
        val text = DEFAULT_TEXT
        val bidiAlgorithm = BidiAlgorithm(text)
        val bidiParagraph = bidiAlgorithm.createParagraph(0, text.length, BaseDirection.DEFAULT_LEFT_TO_RIGHT)
        bidiLine = bidiParagraph.createLine(0, text.length)
        subject = BidiMirrorLocator()
    }

    @Test
    fun nativePointers() {
        // Then
        assertNotEquals(subject.nativeMirrorLocator, 0)
    }

    @Test
    fun finalizeWithoutLine() {
        // Given
        repeat(16) {
            BidiMirrorLocator()
        }

        // When
        repeat(4) {
            System.gc()
            System.runFinalization()
        }

        // Then
        // The process must survive the finalization of the locators that never loaded a line.
    }

    @Test
    fun nextPair() {
        // Given
        subject.loadLine(bidiLine)

        // For First Mirror
        run {
            // When
            val pair = subject.nextPair()

            // Then
            assertNotNull(pair)
            assertEquals(pair!!.charIndex, 11)
            assertEquals(pair!!.actualCodePoint, ')'.code)
            assertEquals(pair!!.pairingCodePoint, '('.code)
        }

        // For Last Mirror
        run {
            // When
            val pair = subject.nextPair()

            // Then
            assertNotNull(pair)
            assertEquals(pair!!.charIndex, 7)
            assertEquals(pair!!.actualCodePoint, '('.code)
            assertEquals(pair!!.pairingCodePoint, ')'.code)
        }

        // For No Available Mirror
        run {
            // When
            val pair = subject.nextPair()

            // Then
            assertNull(pair)
        }
    }
}


