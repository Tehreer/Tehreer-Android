/*
 * Copyright (C) 2023-2026 Muhammad Tayyab Akram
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

import androidx.annotation.VisibleForTesting
import com.mta.tehreer.JniBridge.loadLibrary
import java.nio.ByteBuffer

/**
 * Reads the memory that native code owns. The pointers must stay valid while they are read, which
 * is the job of the object that owns the memory.
 */
internal object Raw {
    init {
        loadLibrary()
    }

    const val INT8_SIZE = 1
    const val INT16_SIZE = 2
    const val INT32_SIZE = 4
    const val FLOAT_SIZE = 4
    val POINTER_SIZE = sizeOfIntPtr()

    @JvmStatic private external fun sizeOfIntPtr(): Int

    // The memory of `allocateMemory` stays valid until `freeMemory`, and so does a buffer over it.
    @VisibleForTesting
    @JvmStatic external fun allocateMemory(size: Long): Long
    @VisibleForTesting
    @JvmStatic external fun freeMemory(pointer: Long)
    @VisibleForTesting
    @JvmStatic external fun createByteBuffer(pointer: Long, size: Long): ByteBuffer

    @JvmStatic external fun getInt8Value(owner: Any?, pointer: Long): Byte
    @JvmStatic external fun getInt16Value(owner: Any?, pointer: Long): Short
    @JvmStatic external fun getInt32Value(owner: Any?, pointer: Long): Int
    @JvmStatic external fun getIntPtrValue(owner: Any?, pointer: Long): Long
    @JvmStatic external fun getFloatValue(owner: Any?, pointer: Long): Float

    @JvmStatic external fun copyInt8Buffer(
        owner: Any?, pointer: Long,
        destination: ByteArray, start: Int, length: Int
    )
    @JvmStatic external fun copyUInt8Buffer(
        owner: Any?, pointer: Long,
        destination: IntArray, start: Int, length: Int
    )
    @JvmStatic external fun copyUInt16Buffer(
        owner: Any?, pointer: Long,
        destination: IntArray, start: Int, length: Int
    )
    @JvmStatic external fun copyInt32Buffer(
        owner: Any?, pointer: Long,
        destination: IntArray, start: Int, length: Int
    )
    @JvmStatic external fun copyUIntPtrBuffer(
        owner: Any?, pointer: Long,
        destination: IntArray, start: Int, length: Int
    )
    @JvmStatic external fun copyFloatBuffer(
        owner: Any?, pointer: Long,
        destination: FloatArray, start: Int, length: Int
    )
}
