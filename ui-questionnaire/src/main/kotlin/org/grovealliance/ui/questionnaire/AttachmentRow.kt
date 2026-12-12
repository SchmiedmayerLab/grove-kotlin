//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.internal.QuestionRowLayout
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveShapes
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * An attached file with a button removing it.
 *
 * @param size already formatted, `null` when unknown
 * @param thumbnail a preview of the file, `null` for a document icon
 */
data class AttachmentRow(
    val name: StringResource,
    val size: StringResource?,
    val thumbnail: ImageBitmap?,
    val removeDescription: StringResource,
    val onRemove: () -> Unit,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        QuestionRowLayout(modifier = modifier) {
            Thumbnail()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacings.tiny),
            ) {
                Text(
                    text = name.text(),
                    style = TextStyles.bodyLarge,
                    color = Colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                )
                size?.let {
                    Text(
                        text = it.text(),
                        style = TextStyles.bodySmall,
                        color = Colors.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Filled.Cancel,
                    contentDescription = removeDescription.text(),
                    tint = Colors.onSurfaceVariant,
                )
            }
        }
    }

    @Composable
    private fun Thumbnail() {
        val shape = GroveShapes.small
        if (thumbnail != null) {
            Image(
                modifier = Modifier
                    .size(THUMBNAIL_SIZE)
                    .clip(shape),
                bitmap = thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(THUMBNAIL_SIZE)
                    .clip(shape)
                    .background(Colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    modifier = Modifier.size(Sizes.Icon.small),
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = Colors.onSurfaceVariant,
                )
            }
        }
    }

    private companion object {
        val THUMBNAIL_SIZE = 36.dp
    }
}

private class AttachmentRowPreviewProvider : PreviewParameterProvider<AttachmentRow> {
    private val base = AttachmentRow(
        name = StringResource("blood-test-results.pdf"),
        size = StringResource("284 KB"),
        thumbnail = null,
        removeDescription = StringResource("Remove"),
        onRemove = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(size = null),
        base.copy(name = StringResource("a-rather-long-file-name-from-the-scanner-2026-03-14-0931.pdf")),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(AttachmentRowPreviewProvider::class) content: AttachmentRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
