//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.ConsumeEvents
import org.grovealliance.ui.EventSourceFlow
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.horizontalSlideBackward
import org.grovealliance.ui.horizontalSlideForward
import org.grovealliance.ui.questionnaire.QuestionnairePageLayout
import org.grovealliance.ui.questionnaire.QuestionnaireProgressLine

/**
 * A questionnaire being answered: the [progress] line above the current [page], the
 * [pageIndex]-th page visited. Every message of [announcements] is read out by accessibility
 * services, also when it repeats the one before.
 */
internal data class QuestionnaireAnsweringLayout(
    val progress: QuestionnaireProgressLine,
    val page: QuestionnairePageLayout,
    val pageIndex: Int,
    val announcements: EventSourceFlow<StringResource>,
    val onBack: () -> Unit,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val context = LocalContext.current
        val haptics = LocalHapticFeedback.current
        val scope = rememberCoroutineScope()
        var text by remember { mutableStateOf<String?>(null) }
        BackHandler(onBack = onBack)
        ConsumeEvents(eventFlow = announcements) { message ->
            haptics.performHapticFeedback(HapticFeedbackType.Reject)
            scope.launch {
                if (text != null) {
                    text = null
                    delay(ANNOUNCEMENT_RESET_MILLIS)
                }
                text = message.get(context)
            }
        }
        Column(modifier = modifier.fillMaxSize()) {
            progress.Content(modifier = Modifier.fillMaxWidth())
            val announced = text
            Box(
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                    if (announced != null) contentDescription = announced
                },
            )
            AnimatedContent(
                targetState = this@QuestionnaireAnsweringLayout,
                transitionSpec = {
                    if (targetState.pageIndex < initialState.pageIndex) horizontalSlideBackward else horizontalSlideForward
                },
                contentKey = { it.pageIndex },
                label = "questionnairePage",
                modifier = Modifier.weight(1f),
            ) { shown ->
                shown.page.Content(modifier = Modifier.fillMaxSize())
            }
        }
    }

    private companion object {
        /**
         * How long the previous message stays cleared before a repeated one is set, longer than
         * accessibility services take to notice a change.
         */
        const val ANNOUNCEMENT_RESET_MILLIS = 150L
    }
}
