//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.junit.Test

class LoadingSkeletonWidgetsScreenshotTest : ScreenshotTest() {

    @Test
    fun `LoadingSkeletonWidgets card with text`() {
        screenshot {
            GroveCard(
                modifier = Modifier
                    .padding(Spacings.medium)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacings.medium),
                    verticalArrangement = Arrangement.spacedBy(Spacings.small),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacings.small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LoadingSkeletonWidgets.Block(
                            size = DpSize(
                                width = Sizes.Icon.small,
                                height = Sizes.Icon.small,
                            ),
                        )
                        LoadingSkeletonWidgets.Text(
                            style = TextStyles.titleMedium,
                            fraction = TITLE_FRACTION,
                        )
                    }
                    LoadingSkeletonWidgets.Text(style = TextStyles.bodyMedium)
                    LoadingSkeletonWidgets.Text(
                        style = TextStyles.bodyMedium,
                        fraction = LAST_LINE_FRACTION,
                    )
                }
            }
        }
    }

    @Test
    fun `LoadingSkeletonWidgets block`() {
        screenshot {
            LoadingSkeletonWidgets.Block(
                height = Sizes.Icon.large,
                modifier = Modifier.padding(Spacings.medium),
            )
        }
    }

    private companion object {
        const val TITLE_FRACTION = 0.4f
        const val LAST_LINE_FRACTION = 0.6f
    }
}
