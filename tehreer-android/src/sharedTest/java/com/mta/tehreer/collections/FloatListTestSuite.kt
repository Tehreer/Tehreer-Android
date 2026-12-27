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

package com.mta.tehreer.collections

import com.mta.tehreer.util.Assert.assertThrows
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals

import com.mta.tehreer.test.HashableTestSuite

import org.junit.Test

import java.util.Arrays

abstract class FloatListTestSuite<T : FloatList>(clazz: Class<T>) : HashableTestSuite<T>(clazz) {
    protected lateinit var values: FloatArray

    private class SubListTestSuite(subList: FloatList, values: FloatArray) : FloatListTestSuite<FloatList>(FloatList::class.java) {
        init {
            this.values = values
            this.subject = subList
        }

        protected override fun buildIdentical(obj: FloatList): FloatList {
            return FloatList.of(*obj.toArray())
        }
    }

    @Test
    fun size() {
        // When
        var size: Int = subject.size()

        // Then
        assertEquals(size, values.size)
    }

    @Test
    fun getForNegativeIndex() {
        // Given
        var index: Int = -1

        // Then
        assertThrows(IndexOutOfBoundsException::class.java,
                     { subject.get(index) })
    }

    @Test()
    fun getForLimitIndex() {
        // Given
        var index: Int = values.size

        // Then
        assertThrows(IndexOutOfBoundsException::class.java,
                     { subject.get(index) })
    }

    @Test
    fun getForAllIndexes() {
        // Given
        var length: Int = values.size

        // Then
        for (i in 0 until length) {
            assertEquals(subject.get(i), values[i], 0.0f)
        }
    }

    @Test
    fun copyToForInvalidIndexes() {
        // Given
        var array: FloatArray = FloatArray(values.size)

        // Then
        // Invalid Start
        assertThrows(ArrayIndexOutOfBoundsException::class.java,
                     { subject.copyTo(array, -1) })

        // Exceeding Length
        assertThrows(ArrayIndexOutOfBoundsException::class.java,
                     { subject.copyTo(array, 1) })
    }

    @Test
    fun copyToOnSmallArray() {
        // Given
        if (values.size == 0) {
            return
        }

        var halfArray: FloatArray = FloatArray(values.size / 2)
        var shortArray: FloatArray = FloatArray(values.size - 1)

        // Then
        // Half Length
        assertThrows(ArrayIndexOutOfBoundsException::class.java,
                     { subject.copyTo(halfArray, 0) })

        // One Element Short
        assertThrows(ArrayIndexOutOfBoundsException::class.java,
                     { subject.copyTo(shortArray, 0) })
    }

    @Test
    fun copyToOnMatchingArray() {
        // Given
        var array: FloatArray = FloatArray(values.size)

        // When
        subject.copyTo(array, 0)

        // Then
        assertArrayEquals(array, values, 0.0f)
    }

    @Test
    fun copyToOnLargeArrayAtStart() {
        // Given
        var actualLength: Int = values.size
        var extraLength: Int = actualLength / 2
        var finalLength: Int = actualLength + extraLength

        var array: FloatArray = FloatArray(finalLength)
        Arrays.fill(array, -1.0f)

        var extraChunk: FloatArray = Arrays.copyOfRange(array, actualLength, finalLength)

        // When
        subject.copyTo(array, 0)

        var copiedChunk: FloatArray = Arrays.copyOfRange(array, 0, actualLength)
        var remainingChunk: FloatArray = Arrays.copyOfRange(array, actualLength, finalLength)

        // Then
        assertArrayEquals(copiedChunk, values, 0.0f)
        assertArrayEquals(remainingChunk, extraChunk, 0.0f)
    }

    @Test
    fun copyToOnLargeArrayAtEnd() {
        // Given
        var actualLength: Int = values.size
        var extraLength: Int = actualLength / 2
        var finalLength: Int = actualLength + extraLength

        var array: FloatArray = FloatArray(finalLength)
        Arrays.fill(array, -1.0f)

        var extraChunk: FloatArray = Arrays.copyOfRange(array, actualLength, finalLength)

        // When
        subject.copyTo(array, extraLength)

        var firstChunk: FloatArray = Arrays.copyOfRange(array, 0, extraLength)
        var copiedChunk: FloatArray = Arrays.copyOfRange(array, extraLength, finalLength)

        // Then
        assertArrayEquals(firstChunk, extraChunk, 0.0f)
        assertArrayEquals(copiedChunk, values, 0.0f)
    }

    private fun checkSubList(subList: FloatList, values: FloatArray) {
        var suite: SubListTestSuite = SubListTestSuite(subList, values)

        // equals()
        suite.equalsWithSelf()
        suite.equalsWithNull()
        suite.equalsWithIdenticalObject()

        // hashCode()
        suite.hashCodeByMatchingWithIdenticalObject()
        suite.hashCodeByGeneratingItFiveTimes()

        // size()
        suite.size()

        // get()
        suite.getForNegativeIndex()
        suite.getForLimitIndex()
        suite.getForAllIndexes()

        // copyTo()
        suite.copyToForInvalidIndexes()
        suite.copyToOnSmallArray()
        suite.copyToOnMatchingArray()
        suite.copyToOnLargeArrayAtStart()
        suite.copyToOnLargeArrayAtEnd()

        // toArray()
        suite.toArray()
    }

    @Test
    fun subListForInvalidRanges() {
        // Then
        // Invalid Start
        assertThrows(IndexOutOfBoundsException::class.java,
                     { subject.subList(-1, values.size) })

        // Invalid End
        assertThrows(IndexOutOfBoundsException::class.java,
                     { subject.subList(0, values.size + 1) })

        // Bad Range
        assertThrows(IndexOutOfBoundsException::class.java,
                     { subject.subList(values.size, -1) })

        // Reversed Range
        assertThrows(IndexOutOfBoundsException::class.java,
                     { subject.subList(2, 1) })
    }

    @Test
    fun subListForEmptyRanges() {
        // Given
        var fullLength: Int = values.size
        var halfLength: Int = fullLength / 2

        // Then
        checkSubList(subject.subList(0, 0), FloatArray(0))
        checkSubList(subject.subList(halfLength, halfLength), FloatArray(0))
        checkSubList(subject.subList(fullLength, fullLength), FloatArray(0))
    }

    @Test
    fun subListForFirstHalf() {
        // Given
        var startIndex: Int = 0
        var endIndex: Int = values.size / 2
        var firstHalf: FloatArray = Arrays.copyOfRange(values, startIndex, endIndex)

        // When
        var subList: FloatList = subject.subList(startIndex, endIndex)

        // Then
        checkSubList(subList, firstHalf)
    }

    @Test
    fun subListForSecondHalf() {
        // Given
        var startIndex: Int = values.size / 2
        var endIndex: Int = values.size
        var secondHalf: FloatArray = Arrays.copyOfRange(values, startIndex, endIndex)

        // When
        var subList: FloatList = subject.subList(startIndex, endIndex)

        // Then
        checkSubList(subList, secondHalf)
    }

    @Test
    fun subListForMidHalf() {
        // Given
        var halfLength: Int = values.size / 2
        var startIndex: Int = halfLength / 2
        var endIndex: Int = startIndex + halfLength
        var midHalf: FloatArray = Arrays.copyOfRange(values, startIndex, endIndex)

        // When
        var subList: FloatList = subject.subList(startIndex, endIndex)

        // Then
        checkSubList(subList, midHalf)
    }

    @Test
    fun toArray() {
        // When
        var array: FloatArray = subject.toArray()

        // Then
        assertArrayEquals(array, values, 0.0f)
    }
}

