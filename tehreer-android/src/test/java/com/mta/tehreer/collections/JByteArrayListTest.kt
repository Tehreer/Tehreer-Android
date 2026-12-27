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

import org.junit.Before

internal class JByteArrayListTest : ByteListTestSuite<JByteArrayList>(JByteArrayList::class.java) {
    private fun buildList(values: ByteArray): JByteArrayList {
        return JByteArrayList(values, 0, values.size)
    }

    override fun buildIdentical(obj: JByteArrayList): JByteArrayList {
        return buildList(obj.toArray())
    }

    @Before
    fun setUp() {
        values = byteArrayOf(0, 1, 28, 56, 84, 127, -128, -84, -28, -1)
        subject = buildList(values)
    }
}
