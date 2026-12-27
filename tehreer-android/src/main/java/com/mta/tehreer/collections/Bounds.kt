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

/** Checks that an index is that of an element, in a list of the given size. */
internal fun checkElementIndex(index: Int, size: Int) {
    if (index !in 0 until size) {
        throw IndexOutOfBoundsException("Index: $index, Size: $size")
    }
}

/** Checks that a range, whose end is exclusive, lies within a list of the given size. */
internal fun checkRangeIndexes(fromIndex: Int, toIndex: Int, size: Int) {
    if (fromIndex < 0 || toIndex > size || fromIndex > toIndex) {
        throw IndexOutOfBoundsException("From Index: $fromIndex, To Index: $toIndex, Size: $size")
    }
}

/** Checks that an array has room for a number of elements, starting at an index. */
internal fun checkArrayBounds(arraySize: Int, atIndex: Int, count: Int) {
    if (atIndex < 0 || arraySize - atIndex < count) {
        throw ArrayIndexOutOfBoundsException("At Index: $atIndex, Count: $count, Array Size: $arraySize")
    }
}
