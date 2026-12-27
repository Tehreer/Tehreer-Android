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

import org.junit.Assert.assertThrows
import org.junit.Test

private const val SIZE = 3

/**
 * Checks that the lists refuse bad indexes. The lists over native memory have no memory here, as
 * they must refuse before reading it.
 */
class ListBoundsTest {
    private class Subject(
        val name: String,
        val arrayLength: Int,
        val get: (Int) -> Unit,
        val copyTo: (Int, Int) -> Unit,
        val subList: (Int, Int) -> Unit
    )

    private fun subjectOf(list: ByteList) = Subject(
        list.javaClass.simpleName, SIZE,
        { list[it] },
        { length, index -> list.copyTo(ByteArray(length), index) },
        { from, to -> list.subList(from, to) }
    )

    private fun subjectOf(list: IntList) = Subject(
        list.javaClass.simpleName, SIZE,
        { list[it] },
        { length, index -> list.copyTo(IntArray(length), index) },
        { from, to -> list.subList(from, to) }
    )

    private fun subjectOf(list: FloatList) = Subject(
        list.javaClass.simpleName, SIZE,
        { list[it] },
        { length, index -> list.copyTo(FloatArray(length), index) },
        { from, to -> list.subList(from, to) }
    )

    private fun subjectOf(list: PointList, get: (Int) -> Unit) = Subject(
        list.javaClass.simpleName, SIZE * 2,
        get,
        { length, index -> list.copyTo(FloatArray(length), index) },
        { from, to -> list.subList(from, to) }
    )

    private fun subjectsOf(list: PointList) = listOf(
        subjectOf(list) { list.getX(it) },
        subjectOf(list) { list.getY(it) }
    )

    private val subjects = listOf(
        subjectOf(JByteArrayList(ByteArray(SIZE), 0, SIZE)),
        subjectOf(JIntArrayList(IntArray(SIZE), 0, SIZE)),
        subjectOf(JFloatArrayList(FloatArray(SIZE), 0, SIZE)),
        subjectOf(Int8BufferByteList(null, 0, SIZE)),
        subjectOf(UInt8BufferIntList(null, 0, SIZE)),
        subjectOf(UInt16BufferIntList(null, 0, SIZE)),
        subjectOf(Int32BufferIntList(null, 0, SIZE)),
        subjectOf(UIntPtrBufferIntList(null, 0, SIZE)),
        subjectOf(FloatBufferList(null, 0, SIZE))
    ) + subjectsOf(JFloatArrayPointList(FloatArray(SIZE * 2), 0, SIZE)) +
        subjectsOf(FloatBufferPointList(null, 0, SIZE))

    private fun assertRefused(name: String, block: () -> Unit) {
        assertThrows(name, IndexOutOfBoundsException::class.java) { block() }
    }

    @Test
    fun getRefusesIndexOutsideTheList() {
        for (subject in subjects) {
            assertRefused(subject.name) { subject.get(-1) }
            assertRefused(subject.name) { subject.get(SIZE) }
        }
    }

    @Test
    fun copyToRefusesArrayWithoutRoom() {
        for (subject in subjects) {
            assertRefused(subject.name) { subject.copyTo(subject.arrayLength, -1) }
            assertRefused(subject.name) { subject.copyTo(subject.arrayLength, 1) }
            assertRefused(subject.name) { subject.copyTo(subject.arrayLength - 1, 0) }
        }
    }

    @Test
    fun subListRefusesRangeOutsideTheList() {
        for (subject in subjects) {
            assertRefused(subject.name) { subject.subList(-1, SIZE) }
            assertRefused(subject.name) { subject.subList(0, SIZE + 1) }
            assertRefused(subject.name) { subject.subList(2, 1) }
        }
    }
}
