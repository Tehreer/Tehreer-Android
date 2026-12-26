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

import com.mta.tehreer.sfnt.FontFeature
import com.mta.tehreer.sfnt.SfntTag
import org.junit.Assert.assertEquals
import org.junit.Test

class FontFeatureSettingsTest {
    private fun features(vararg features: Pair<String, Int>) =
        features.map { FontFeature.of(SfntTag.make(it.first), it.second) }.toSet()

    @Test
    fun cssSettings() {
        // When
        val settings = parseFontFeatureSettings("'smcp', \"liga\" off, 'kern' on, 'aalt' 2")

        // Then
        assertEquals(features("smcp" to 1, "liga" to 0, "kern" to 1, "aalt" to 2), settings)
    }

    @Test
    fun shorterSettings() {
        // When
        val settings = parseFontFeatureSettings("tnum,-liga, +kern ,aalt=3")

        // Then
        assertEquals(features("tnum" to 1, "liga" to 0, "kern" to 1, "aalt" to 3), settings)
    }

    @Test
    fun theLastSettingOfAFeatureWins() {
        // When
        val settings = parseFontFeatureSettings("'liga' 0, 'liga'")

        // Then
        assertEquals(features("liga" to 1), settings)
    }

    @Test
    fun settingsThatAreNotUnderstoodAreSkipped() {
        // When
        val settings = parseFontFeatureSettings("ab, 'liga\", kern yes, ss012, smcp,, aalt 99999999999")

        // Then
        assertEquals(features("smcp" to 1), settings)
        assertEquals(features(), parseFontFeatureSettings(""))
    }
}
