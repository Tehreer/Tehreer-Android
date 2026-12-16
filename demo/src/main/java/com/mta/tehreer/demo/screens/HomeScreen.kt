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

package com.mta.tehreer.demo.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mta.tehreer.compose.ui.StyledText
import com.mta.tehreer.demo.Destination
import com.mta.tehreer.demo.Fonts
import com.mta.tehreer.demo.rememberTypeface
import com.mta.tehreer.demo.ui.DemoScaffold
import com.mta.tehreer.demo.ui.DemoTheme
import com.mta.tehreer.demo.ui.Section
import com.mta.tehreer.demo.ui.Separated
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.layout.TextAlignment

private val DESTINATIONS = Destination.entries.filter { it != Destination.Home }

@Composable
fun HomeScreen(onOpen: (Destination) -> Unit) {
    val typeface by rememberTypeface(Fonts.defaultText)

    HomeContent(typeface = typeface, onOpen = onOpen)
}

@Composable
fun HomeContent(typeface: Typeface?, onOpen: (Destination) -> Unit) {
    DemoScaffold(title = "Tehreer Demo", onBack = null) {
        Row(
            modifier = Modifier
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Explore the Tehreer text engine: bidi, glyphs, shaping and variable fonts.",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (typeface != null) {
                StyledText(
                    modifier = Modifier.widthIn(max = 130.dp),
                    text = "تحریر",
                    typeface = typeface,
                    textSize = MaterialTheme.typography.headlineMedium.fontSize,
                    textColor = MaterialTheme.colorScheme.primary,
                    textAlignment = TextAlignment.RIGHT
                )
            }
        }
        Section {
            Separated(DESTINATIONS) { destination ->
                ListItem(
                    modifier = Modifier.clickable { onOpen(destination) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    supportingContent = { Text(destination.summary) },
                    content = { Text(destination.title) }
                )
            }
        }
    }
}

@Preview
@Composable
private fun HomePreview() {
    // A preview has no native library, so the Urdu word is left out.
    DemoTheme {
        HomeContent(typeface = null, onOpen = {})
    }
}
