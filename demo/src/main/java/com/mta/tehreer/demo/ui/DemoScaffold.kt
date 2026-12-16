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

package com.mta.tehreer.demo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * A page of the demo, laid out as the Settings app lays out its pages: a small title bar above
 * rounded cards that sit on a tinted background. The cards are [Section]s. A page that has a
 * list or a text view of its own is not scrolled as a whole.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoScaffold(
    title: String,
    onBack: (() -> Unit)?,
    isScrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val background = MaterialTheme.colorScheme.surfaceContainer
    val barColors = TopAppBarDefaults.topAppBarColors(
        containerColor = background,
        scrolledContainerColor = background
    )
    val back: @Composable () -> Unit = {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        }
    }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = back,
                colors = barColors,
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        val direction = LocalLayoutDirection.current
        val column = Modifier
            .fillMaxSize()
            .padding(
                start = padding.calculateLeftPadding(direction),
                top = padding.calculateTopPadding(),
                end = padding.calculateRightPadding(direction)
            )

        // A page that scrolls lets its content pass under the navigation bar, and ends with a gap as
        // big as the bar. A page that does not scroll stops above the bar.
        Column(
            modifier = (if (isScrollable) column.verticalScroll(rememberScrollState()) else column)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            content()
            Spacer(Modifier.height(padding.calculateBottomPadding()))
        }
    }
}

@Preview
@Composable
private fun DemoScaffoldPreview() {
    DemoTheme {
        DemoScaffold(title = "Typeface Information", onBack = {}) {
            Section(title = "Names") {
                Definition("Family", "AlQalam Taj Nastaleeq")
                Definition("Style", "Regular")
            }
        }
    }
}
