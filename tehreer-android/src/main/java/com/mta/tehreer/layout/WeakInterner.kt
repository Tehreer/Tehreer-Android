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

package com.mta.tehreer.layout

import java.lang.ref.ReferenceQueue
import java.lang.ref.WeakReference

/**
 * Finds the value that was made of a source before, for as long as something else holds it. The
 * sources are told apart by identity, and neither they nor the values are kept alive.
 */
internal class WeakInterner<T : Any> {
    private class Entry<T>(value: T, val hash: Int, queue: ReferenceQueue<T>) : WeakReference<T>(value, queue)

    private val queue = ReferenceQueue<T>()
    private val buckets = HashMap<Int, MutableList<Entry<T>>>()

    /**
     * Returns a value of the source that matches, or makes one.
     *
     * @param source What the value is made of. A value that matches has to hold it.
     * @param matches Whether a value of a source with the same identity hash is the wanted one.
     * @param make Makes the value.
     */
    @Synchronized
    fun intern(source: Any, matches: (T) -> Boolean, make: () -> T): T {
        removeCollected()

        val hash = System.identityHashCode(source)
        val bucket = buckets.getOrPut(hash) { ArrayList(1) }

        for (entry in bucket) {
            val value = entry.get()
            if (value != null && matches(value)) {
                return value
            }
        }

        return make().also { bucket.add(Entry(it, hash, queue)) }
    }

    private fun removeCollected() {
        while (true) {
            val entry = queue.poll() as Entry<*>? ?: return
            val bucket = buckets[entry.hash] ?: continue

            bucket.remove(entry)
            if (bucket.isEmpty()) {
                buckets.remove(entry.hash)
            }
        }
    }
}
