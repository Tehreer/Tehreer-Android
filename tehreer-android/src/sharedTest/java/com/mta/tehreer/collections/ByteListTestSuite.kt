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

abstract class ByteListTestSuite<T : ByteList>(clazz: Class<T>) : HashableTestSuite<T>(clazz) {
    protected lateinit var values: ByteArray

    private class SubListTestSuite(
        subList: ByteList,
        values: ByteArray
    ) : ByteListTestSuite<ByteList>(ByteList::class.java) {
        init {
            this.values = values
            this.subject = subList
        }

        protected override fun buildIdentical(obj: ByteList): ByteList {
            return ByteList.of(*obj.toArray())
        }
    }

    @Test
    fun size() {
        // When
        val size: Int = subject.size()

        // Then
        assertEquals(size, values.size)
    }

    @Test
    fun getForNegativeIndex() {
        // Given
        val index: Int = -1

        // Then
        assertThrows(IndexOutOfBoundsException::class.java,
                     { subject.get(index) })
    }

    @Test()
    fun getForLimitIndex() {
        // Given
        val index: Int = values.size

        // Then
        assertThrows(IndexOutOfBoundsException::class.java,
                     { subject.get(index) })
    }

    @Test
    fun getForAllIndexes() {
        // Given
        val length: Int = values.size

        // Then
        for (i in 0 until length) {
            assertEquals(subject.get(i), values[i])
        }
    }

    @Test
    fun copyToForInvalidIndexes() {
        // Given
        val array: ByteArray = ByteArray(values.size)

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

        val halfArray: ByteArray = ByteArray(values.size / 2)
        val shortArray: ByteArray = ByteArray(values.size - 1)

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
        val array: ByteArray = ByteArray(values.size)

        // When
        subject.copyTo(array, 0)

        // Then
        assertArrayEquals(array, values)
    }

    @Test
    fun copyToOnLargeArrayAtStart() {
        // Given
        val actualLength: Int = values.size
        val extraLength: Int = actualLength / 2
        val finalLength: Int = actualLength + extraLength

        val array: ByteArray = ByteArray(finalLength)
        Arrays.fill(array, (-1).toByte())

        val extraChunk: ByteArray = Arrays.copyOfRange(array, actualLength, finalLength)

        // When
        subject.copyTo(array, 0)

        val copiedChunk: ByteArray = Arrays.copyOfRange(array, 0, actualLength)
        val remainingChunk: ByteArray = Arrays.copyOfRange(array, actualLength, finalLength)

        // Then
        assertArrayEquals(copiedChunk, values)
        assertArrayEquals(remainingChunk, extraChunk)
    }

    @Test
    fun copyToOnLargeArrayAtEnd() {
        // Given
        val actualLength: Int = values.size
        val extraLength: Int = actualLength / 2
        val finalLength: Int = actualLength + extraLength

        val array: ByteArray = ByteArray(finalLength)
        Arrays.fill(array, (-1).toByte())

        val extraChunk: ByteArray = Arrays.copyOfRange(array, actualLength, finalLength)

        // When
        subject.copyTo(array, extraLength)

        val firstChunk: ByteArray = Arrays.copyOfRange(array, 0, extraLength)
        val copiedChunk: ByteArray = Arrays.copyOfRange(array, extraLength, finalLength)

        // Then
        assertArrayEquals(firstChunk, extraChunk)
        assertArrayEquals(copiedChunk, values)
    }

    private fun checkSubList(subList: ByteList, values: ByteArray) {
        val suite: SubListTestSuite = SubListTestSuite(subList, values)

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
        val fullLength: Int = values.size
        val halfLength: Int = fullLength / 2

        // Then
        checkSubList(subject.subList(0, 0), ByteArray(0))
        checkSubList(subject.subList(halfLength, halfLength), ByteArray(0))
        checkSubList(subject.subList(fullLength, fullLength), ByteArray(0))
    }

    @Test
    fun subListForFirstHalf() {
        // Given
        val startIndex: Int = 0
        val endIndex: Int = values.size / 2
        val firstHalf: ByteArray = Arrays.copyOfRange(values, startIndex, endIndex)

        // When
        val subList: ByteList = subject.subList(startIndex, endIndex)

        // Then
        checkSubList(subList, firstHalf)
    }

    @Test
    fun subListForSecondHalf() {
        // Given
        val startIndex: Int = values.size / 2
        val endIndex: Int = values.size
        val secondHalf: ByteArray = Arrays.copyOfRange(values, startIndex, endIndex)

        // When
        val subList: ByteList = subject.subList(startIndex, endIndex)

        // Then
        checkSubList(subList, secondHalf)
    }

    @Test
    fun subListForMidHalf() {
        // Given
        val halfLength: Int = values.size / 2
        val startIndex: Int = halfLength / 2
        val endIndex: Int = startIndex + halfLength
        val midHalf: ByteArray = Arrays.copyOfRange(values, startIndex, endIndex)

        // When
        val subList: ByteList = subject.subList(startIndex, endIndex)

        // Then
        checkSubList(subList, midHalf)
    }

    @Test
    fun toArray() {
        // When
        val array: ByteArray = subject.toArray()

        // Then
        assertArrayEquals(array, values)
    }
}
