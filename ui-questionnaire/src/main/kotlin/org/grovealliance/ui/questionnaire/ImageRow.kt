//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.ThemePreviews

/**
 * An image scaled to the row's width.
 *
 * @param description `null` when decorative
 */
data class ImageRow(
    val image: ImageBitmap,
    val description: StringResource?,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        Image(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    horizontal = Spacings.medium,
                    vertical = Spacings.small,
                ),
            bitmap = image,
            contentDescription = description?.text(),
            contentScale = ContentScale.FillWidth,
        )
    }
}

private class ImageRowPreviewProvider : PreviewParameterProvider<ImageRow> {
    private val base = ImageRow(
        image = ImageBitmap(width = 320, height = 180),
        description = StringResource("Where to place the cuff"),
    )

    override val values = sequenceOf(base)
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(ImageRowPreviewProvider::class) content: ImageRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
