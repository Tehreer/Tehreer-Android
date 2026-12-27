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

import com.mta.tehreer.collections.IntList

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

import org.junit.Before
import org.junit.Test

import java.util.NoSuchElementException

class ScriptClassifierRunIteratorTest {
    private lateinit var subject: ScriptClassifier.RunIterator

    private val scripts = IntList.of(Script.LATIN, Script.COMMON, Script.ARABIC)

    @Before
    fun setUp() {
        subject = ScriptClassifier.RunIterator(scripts, 0, scripts.size())
    }

    @Test
    fun hasNextForValidIndexes() {
        // When
        subject.index = 0

        // Then
        assertTrue(subject.hasNext())

        // When
        subject.index = 1

        // Then
        assertTrue(subject.hasNext())

        // When
        subject.index = 2

        // Then
        assertTrue(subject.hasNext())
    }

    @Test
    fun hasNextForEndingIndex() {
        // Given
        subject.index = scripts.size()

        // When
        val hasNext = subject.hasNext()

        // Then
        assertFalse(hasNext)
    }

    @Test
    fun nextForFirstRun() {
        // Given
        subject.index = 0

        // When
        val scriptRun = subject.next()

        // Then
        assertEquals(subject.index, 1)
        assertEquals(scriptRun.startIndex, 0)
        assertEquals(scriptRun.endIndex, 1)
        assertEquals(scriptRun.script, Script.LATIN)
    }

    @Test
    fun nextForMidRun() {
        // Given
        subject.index = 1

        // When
        val scriptRun = subject.next()

        // Then
        assertEquals(subject.index, 2)
        assertEquals(scriptRun.startIndex, 1)
        assertEquals(scriptRun.endIndex, 2)
        assertEquals(scriptRun.script, Script.COMMON)
    }

    @Test
    fun nextForLastRun() {
        // Given
        subject.index = 2

        // When
        val scriptRun = subject.next()

        // Then
        assertEquals(subject.index, 3)
        assertEquals(scriptRun.startIndex, 2)
        assertEquals(scriptRun.endIndex, 3)
        assertEquals(scriptRun.script, Script.ARABIC)
    }

    @Test(expected = NoSuchElementException::class)
    fun nextForNoAvailableRun() {
        // Given
        subject.index = 3

        // When
        subject.next()
    }

}


