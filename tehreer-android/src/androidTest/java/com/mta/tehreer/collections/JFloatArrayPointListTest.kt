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

internal class JFloatArrayPointListTest : PointListTestSuite<JFloatArrayPointList>(JFloatArrayPointList::class.java) {
    private fun buildList(values: FloatArray): JFloatArrayPointList {
        return JFloatArrayPointList(values, 0, values.size / 2)
    }

    override fun buildIdentical(obj: JFloatArrayPointList): JFloatArrayPointList {
        return buildList(obj.toArray())
    }

    @Before
    fun setUp() {
        values = floatArrayOf(0.0f, 1.5f, -2.5f, 3.25f, 4.0f, -5.5f, 6.75f, 7.0f, -8.125f, 9.0f)
        subject = buildList(values)
    }
}
