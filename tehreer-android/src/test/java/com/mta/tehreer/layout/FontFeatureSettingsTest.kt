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

import com.mta.tehreer.sfnt.OpenTypeFeature
import com.mta.tehreer.sfnt.SfntTag
import org.junit.Assert.assertEquals
import org.junit.Test

class FontFeatureSettingsTest {
    private fun features(vararg features: Pair<String, Int>) =
        features.map { OpenTypeFeature.of(SfntTag.make(it.first), it.second) }.toSet()

    @Test
    fun testCssSettings() {
        assertEquals(
            features("smcp" to 1, "liga" to 0, "kern" to 1, "aalt" to 2),
            parseFontFeatureSettings("'smcp', \"liga\" off, 'kern' on, 'aalt' 2")
        )
    }

    @Test
    fun testShorterSettings() {
        assertEquals(
            features("tnum" to 1, "liga" to 0, "kern" to 1, "aalt" to 3),
            parseFontFeatureSettings("tnum,-liga, +kern ,aalt=3")
        )
    }

    @Test
    fun testTheLastSettingOfAFeatureWins() {
        assertEquals(features("liga" to 1), parseFontFeatureSettings("'liga' 0, 'liga'"))
    }

    @Test
    fun testSettingsThatAreNotUnderstoodAreSkipped() {
        assertEquals(
            features("smcp" to 1),
            parseFontFeatureSettings("ab, 'liga\", kern yes, ss012, smcp,, aalt 99999999999")
        )
        assertEquals(features(), parseFontFeatureSettings(""))
    }
}
