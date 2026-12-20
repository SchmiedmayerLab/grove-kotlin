//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.WheelPicker
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.theme.Spacings
import org.junit.Test

class QuestionnaireScreenshotTest : ScreenshotTest() {

    @Test
    fun `QuestionCard with header and options`() {
        screenshotCard(
            card(
                title = "Do you currently smoke?",
                rows = yesNo(selected = "No"),
            ),
        )
    }

    @Test
    fun `QuestionCard blocking with message`() {
        screenshotCard(
            card(
                title = "Do you currently smoke?",
                rows = yesNo(selected = null),
                message = "Answer this question to continue",
                isBlocking = true,
            ),
        )
    }

    @Test
    fun `QuestionCard without header`() {
        screenshotCard(
            card(
                title = null,
                rows = listOf(InstructionRow(text = StringResource("The following questions ask about your sleep."))),
            ),
        )
    }

    @Test
    fun `QuestionCard with footer`() {
        screenshotCard(
            card(
                title = "What was your last LDL cholesterol value?",
                rows = listOf(numberField(value = "", suffix = "mg/dL")),
                footer = "You find it on your latest lab report. [More Information](https://example.org)",
            ),
        )
    }

    @Test
    fun `QuestionHeader title only`() {
        screenshotRowContent(header(title = "How many hours of sleep do you usually get?"))
    }

    @Test
    fun `QuestionHeader with subtitle`() {
        screenshotRowContent(
            header(
                title = "How many hours of sleep do you usually get?",
                subtitle = "Count the hours you are actually asleep.",
            ),
        )
    }

    @Test
    fun `QuestionHeader with position and selection hint`() {
        screenshotRowContent(
            header(
                title = "Which of these conditions **have you been diagnosed with**?",
                position = "Question 3 of 12",
                selectionHint = "Select all that apply",
            ),
        )
    }

    @Test
    fun `QuestionHeader with line breaks`() {
        screenshotRowContent(header(title = "On workdays:\n\nWhat time do you usually go to bed?"))
    }

    @Test
    fun `QuestionMessage`() {
        screenshotRowContent(QuestionMessage(text = MutableStateFlow(StringResource("Enter a value between 60 and 250"))))
    }

    @Test
    fun `InstructionRow plain`() {
        screenshotRow(InstructionRow(text = StringResource("The following questions ask about your sleep.")))
    }

    @Test
    fun `InstructionRow with paragraphs and markdown`() {
        screenshotRow(
            InstructionRow(
                text = StringResource(
                    "Thank you for completing this survey.\n\nYour answers help us **understand heart health**. " +
                        "Read more on [our website](https://example.org).",
                ),
            ),
        )
    }

    @Test
    fun `OptionRow single choice`() {
        screenshotRows(
            option(title = "Most of the day", isSelected = true),
            option(title = "Some of the day", isSelected = false),
        )
    }

    @Test
    fun `OptionRow multiple choice`() {
        screenshotRows(
            option(title = "High blood pressure", isSelected = true, mark = OptionRow.Mark.Multiple),
            option(title = "Diabetes", isSelected = false, mark = OptionRow.Mark.Multiple),
        )
    }

    @Test
    fun `OptionRow with subtitle`() {
        screenshotRows(
            option(title = "Long sleeper", subtitle = "More than 9 hours", isSelected = false),
            option(title = "Short sleeper", subtitle = "Less than 6 hours", isSelected = true),
        )
    }

    @Test
    fun `OptionInputRow picked and empty`() {
        screenshotRows(
            option(title = "Night shifts", isSelected = false),
            optionInput(text = "", isSelected = true),
        )
    }

    @Test
    fun `OptionInputRow picked with text`() {
        screenshotRows(
            option(title = "Night shifts", isSelected = false),
            optionInput(text = "Caring for a relative", isSelected = true),
        )
    }

    @Test
    fun `OptionInputRow not picked`() {
        screenshotRows(
            option(title = "Night shifts", isSelected = true),
            optionInput(text = "", isSelected = false),
        )
    }

    @Test
    fun `OptionInputRow multiple choice`() {
        screenshotRows(
            option(title = "Asthma", isSelected = true, mark = OptionRow.Mark.Multiple),
            optionInput(text = "Migraine", isSelected = true, mark = OptionRow.Mark.Multiple),
        )
    }

    @Test
    fun `InputFieldRow empty with unit`() {
        screenshotRow(numberField(value = "", placeholder = "60 – 250", suffix = "mmHg"))
    }

    @Test
    fun `InputFieldRow with value`() {
        screenshotRow(numberField(value = "120", placeholder = "60 – 250", suffix = "mmHg"))
    }

    @Test
    fun `InputFieldRow text without suffix`() {
        screenshotRow(
            InputFieldRow(
                value = MutableStateFlow("Stanford Hospital"),
                placeholder = StringResource("Your answer"),
                suffix = null,
                keyboardType = KeyboardType.Text,
                hasNextField = MutableStateFlow(false),
                onValueChange = {},
                onDone = {},
            ),
        )
    }

    @Test
    fun `InputFieldRow with unit menu`() {
        screenshotRow(
            InputFieldRow(
                value = MutableStateFlow("5.4"),
                placeholder = StringResource("Enter a number"),
                suffix = InputFieldRow.Suffix.Menu(
                    value = MutableStateFlow(StringResource("mmol/L")),
                    items = MutableStateFlow(menuItems("mmol/L", "mg/dL", selected = "mmol/L")),
                ),
                keyboardType = KeyboardType.Decimal,
                hasNextField = MutableStateFlow(false),
                onValueChange = {},
                onDone = {},
            ),
        )
    }

    @Test
    fun `TextAreaRow empty`() {
        screenshotRow(textArea(value = ""))
    }

    @Test
    fun `TextAreaRow with text`() {
        screenshotRow(
            textArea(
                value = "The questionnaire was easy to follow.\n\nSome questions about sleep were hard to answer for shift workers.",
            ),
        )
    }

    @Test
    fun `PickerRow empty`() {
        screenshotRow(picker(label = "Time", value = null, placeholder = "Choose a time"))
    }

    @Test
    fun `PickerRow with value`() {
        screenshotRows(
            picker(label = "Time", value = "22:30", placeholder = "Choose a time"),
            picker(label = "Date", value = "Mar 14, 2026", placeholder = "Choose a date"),
            picker(label = "Date & Time", value = "Mar 14, 2026, 22:30", placeholder = "Choose a date and time"),
        )
    }

    @Test
    fun `PickerRow without label`() {
        screenshotRow(picker(label = null, value = null, placeholder = "Choose a date"))
    }

    @Test
    fun `WheelPickerRow empty and with value`() {
        screenshotRows(
            wheelPicker(value = null),
            wheelPicker(value = "5 ft 6 in", isInitiallyExpanded = true),
        )
    }

    @Test
    fun `MenuRow empty`() {
        screenshotRow(menu(value = null))
    }

    @Test
    fun `MenuRow with value`() {
        screenshotRow(menu(value = "Sometimes"))
    }

    @Test
    fun `MenuRow file picker`() {
        screenshotRow(fileMenu())
    }

    @Test
    fun `SliderRow unanswered`() {
        screenshotRow(slider(value = null))
    }

    @Test
    fun `SliderRow answered`() {
        screenshotRow(slider(value = SEVEN))
    }

    @Test
    fun `SliderRow with decimal steps`() {
        screenshotRow(
            SliderRow(
                value = MutableStateFlow(value = 2.5f),
                range = 1f..5f,
                step = 0.5f,
                onValueChange = {},
            ),
        )
    }

    @Test
    fun `OptionStripRow single choice`() {
        screenshotRow(strip(mark = OptionRow.Mark.Single))
    }

    @Test
    fun `OptionStripRow multiple choice`() {
        screenshotRow(strip(mark = OptionRow.Mark.Multiple))
    }

    @Test
    fun `OptionStripRow fitting`() {
        screenshotRow(
            OptionStripRow(
                options = listOf("1", "2", "3", "4", "5").map {
                    option(
                        title = it,
                        isSelected = it == "4",
                    )
                },
            ),
        )
    }

    @Test
    fun `OptionStripRow overflowing`() {
        screenshotRow(
            OptionStripRow(
                options = listOf(
                    "Strongly disagree",
                    "Disagree",
                    "Somewhat disagree",
                    "Neutral",
                    "Somewhat agree",
                    "Agree",
                    "Strongly agree",
                ).map {
                    option(
                        title = it,
                        isSelected = it == "Disagree",
                    )
                },
            ),
        )
    }

    @Test
    fun `SearchFieldRow empty`() {
        screenshotRow(search(query = ""))
    }

    @Test
    fun `SearchFieldRow with query and options`() {
        screenshotRows(
            search(query = "card"),
            OptionListRow(
                options = MutableStateFlow(
                    listOf(
                        option(title = "Cardiomyopathy", isSelected = false),
                        option(title = "Cardiac arrhythmia", isSelected = true),
                    ),
                ),
                emptyText = MutableStateFlow(StringResource("No matching options")),
            ),
        )
    }

    @Test
    fun `OptionListRow`() {
        screenshotRow(
            OptionListRow(
                options = MutableStateFlow(
                    listOf(
                        option(title = "Walking", isSelected = true, mark = OptionRow.Mark.Multiple),
                        option(title = "Running", isSelected = false, mark = OptionRow.Mark.Multiple),
                        option(title = "Cycling", isSelected = true, mark = OptionRow.Mark.Multiple),
                    ),
                ),
                emptyText = MutableStateFlow(StringResource("No matching options")),
            ),
        )
    }

    @Test
    fun `OptionListRow without options`() {
        screenshotRows(
            search(query = "xyz"),
            OptionListRow(
                options = MutableStateFlow(emptyList()),
                emptyText = MutableStateFlow(StringResource("No matching options for “xyz”")),
            ),
        )
    }

    @Test
    fun `AttachmentRow`() {
        screenshotRows(
            attachment(name = "blood-test-results.pdf", size = "284 KB"),
            attachment(name = "a-rather-long-file-name-from-the-scanner-2026-03-14-0931.pdf", size = null),
            fileMenu(),
        )
    }

    @Test
    fun `ImageRow`() {
        screenshotRow(
            ImageRow(
                image = sampleImage(),
                description = StringResource("Where to place the cuff"),
            ),
        )
    }

    @Test
    fun `ContentRow`() {
        screenshotRow(ContentRow(content = CustomContent))
    }

    @Test
    fun `QuestionnaireProgressLine`() {
        screenshot {
            QuestionnaireProgressLine(fraction = MutableStateFlow(value = 0.4f)).Content()
        }
    }

    @Test
    fun `QuestionnairePageLayout mixed page`() {
        screenshotPage(
            sections = groveSectionList {
                section(key = "introduction") {
                    content(
                        key = "introduction",
                        content = card(
                            title = null,
                            rows = listOf(InstructionRow(text = StringResource("The following questions ask about your sleep."))),
                        ),
                    )
                }
                section(key = "bedtime") {
                    content(
                        key = "bedtime",
                        content = card(
                            title = "What time do you usually go to bed?",
                            rows = listOf(picker(label = "Time", value = "22:30", placeholder = "Choose a time")),
                        ),
                    )
                }
                section(key = "latency") {
                    content(
                        key = "latency",
                        content = card(
                            title = "How long does it take you to fall asleep?",
                            rows = listOf(numberField(value = "15", suffix = "min")),
                        ),
                    )
                }
                section(key = "alarm") {
                    content(
                        key = "alarm",
                        content = card(
                            title = "Is your wake-up time due to the use of an alarm clock?",
                            rows = yesNo(selected = "Yes"),
                        ),
                    )
                }
            },
            primaryAction = "Continue",
        )
    }

    @Test
    fun `QuestionnairePageLayout blocking card`() {
        screenshotPage(
            sections = groveSectionList {
                section(key = "smoking") {
                    content(
                        key = "smoking",
                        content = card(
                            title = "Do you currently smoke?",
                            rows = yesNo(selected = "No"),
                        ),
                    )
                }
                section(key = "pressure") {
                    content(
                        key = "pressure",
                        content = card(
                            title = "What is your systolic blood pressure?",
                            rows = listOf(numberField(value = "", placeholder = "60 – 250", suffix = "mmHg")),
                            message = "Answer this question to continue",
                            isBlocking = true,
                        ),
                    )
                }
            },
            primaryAction = "Submit",
        )
    }

    @Test
    fun `QuestionnairePageLayout choices with titled group`() {
        screenshotPage(
            sections = groveSectionList {
                section(key = "conditions") {
                    title("Medical history")
                    content(
                        key = "conditions",
                        content = card(
                            title = "Which of these conditions have you been diagnosed with?",
                            position = "Question 1 of 2",
                            selectionHint = "Select all that apply",
                            rows = listOf(
                                option(title = "High blood pressure", isSelected = true, mark = OptionRow.Mark.Multiple),
                                option(title = "Diabetes", isSelected = false, mark = OptionRow.Mark.Multiple),
                                option(title = "Asthma", isSelected = false, mark = OptionRow.Mark.Multiple),
                                optionInput(text = "Migraine", isSelected = true, mark = OptionRow.Mark.Multiple),
                            ),
                        ),
                    )
                    content(
                        key = "reasons",
                        content = card(
                            title = "Are there particular reasons why you cannot freely choose your sleep times?",
                            position = "Question 2 of 2",
                            rows = listOf(
                                option(title = "No", isSelected = false),
                                option(title = "Yes – Children/Pets", isSelected = false),
                                option(title = "Yes – Hobbies", isSelected = false),
                                optionInput(text = "", isSelected = true),
                            ),
                        ),
                    )
                }
            },
            primaryAction = "Continue",
        )
    }

    @Test
    fun `QuestionnairePageLayout advanced answers`() {
        screenshotPage(
            sections = groveSectionList {
                section(key = "rating") {
                    content(
                        key = "rating",
                        content = card(
                            title = "How would you rate your sleep quality?",
                            rows = listOf(strip(mark = OptionRow.Mark.Single)),
                        ),
                    )
                }
                section(key = "stress") {
                    content(
                        key = "stress",
                        content = card(
                            title = "How stressed did you feel this week?",
                            rows = listOf(slider(value = SEVEN)),
                        ),
                    )
                }
                section(key = "frequency") {
                    content(
                        key = "frequency",
                        content = card(
                            title = "How often do you exercise?",
                            rows = listOf(menu(value = null)),
                        ),
                    )
                }
                section(key = "report") {
                    content(
                        key = "report",
                        content = card(
                            title = "Upload your latest lab report",
                            rows = listOf(
                                attachment(name = "blood-test-results.pdf", size = "284 KB"),
                                fileMenu(),
                            ),
                            footer = "PDF or photo, up to 10 MB.",
                        ),
                    )
                }
            },
            primaryAction = "Continue",
        )
    }

    @Test
    fun `QuestionnairePageLayout free text`() {
        screenshotPage(
            sections = groveSectionList {
                section(key = "feedback") {
                    content(
                        key = "feedback",
                        content = card(
                            title = "Is there anything else you would like to tell us?",
                            rows = listOf(textArea(value = "")),
                        ),
                    )
                }
            },
            primaryAction = "Submit",
        )
    }

    @Test
    fun `QuestionnairePageLayout with progress line`() {
        screenshot {
            Column {
                QuestionnaireProgressLine(fraction = MutableStateFlow(value = 0.6f)).Content()
                page(
                    sections = groveSectionList {
                        section(key = "alarm") {
                            content(
                                key = "alarm",
                                content = card(
                                    title = "Is your wake-up time due to the use of an alarm clock?",
                                    rows = yesNo(selected = null),
                                ),
                            )
                        }
                    },
                    primaryAction = "Continue",
                ).Content()
            }
        }
    }

    private fun screenshotRow(row: QuestionRow) = screenshotRows(row)

    private fun screenshotRows(vararg rows: QuestionRow) {
        screenshotCard(
            card(
                title = null,
                rows = rows.toList(),
            ),
        )
    }

    private fun screenshotRowContent(content: ComposableContent) {
        screenshot {
            GroveCard(modifier = Modifier.padding(Spacings.medium)) {
                content.Content()
            }
        }
    }

    private fun screenshotCard(card: QuestionCard) {
        screenshot {
            card.Content(modifier = Modifier.padding(Spacings.medium))
        }
    }

    private fun screenshotPage(
        sections: GroveSectionList,
        primaryAction: String,
    ) {
        screenshot {
            page(
                sections = sections,
                primaryAction = primaryAction,
            ).Content()
        }
    }
}

private fun page(
    sections: GroveSectionList,
    primaryAction: String,
) = QuestionnairePageLayout(
    sections = MutableStateFlow(sections),
    primaryAction = AsyncTextButton(
        title = StringResource(primaryAction),
        action = {},
    ),
)

private fun card(
    title: String?,
    rows: List<QuestionRow>,
    position: String? = null,
    selectionHint: String? = null,
    footer: String? = null,
    message: String? = null,
    isBlocking: Boolean = false,
) = QuestionCard(
    header = title?.let {
        header(
            title = it,
            position = position,
            selectionHint = selectionHint,
        )
    },
    rows = rows,
    footer = footer?.let { StringResource(it) },
    message = QuestionMessage(text = MutableStateFlow(message?.let { StringResource(it) })),
    isBlocking = MutableStateFlow(isBlocking),
)

private fun header(
    title: String,
    subtitle: String? = null,
    position: String? = null,
    selectionHint: String? = null,
) = QuestionHeader(
    position = MutableStateFlow(position?.let { StringResource(it) }),
    title = StringResource(title),
    subtitle = subtitle?.let { StringResource(it) },
    selectionHint = selectionHint?.let { StringResource(it) },
)

private fun yesNo(selected: String?) = listOf("Yes", "No").map {
    option(
        title = it,
        isSelected = it == selected,
    )
}

private fun option(
    title: String,
    isSelected: Boolean,
    subtitle: String? = null,
    mark: OptionRow.Mark = OptionRow.Mark.Single,
) = OptionRow(
    title = StringResource(title),
    subtitle = subtitle?.let { StringResource(it) },
    mark = mark,
    isSelected = MutableStateFlow(isSelected),
    onClick = {},
)

private fun optionInput(
    text: String,
    isSelected: Boolean,
    mark: OptionRow.Mark = OptionRow.Mark.Single,
) = OptionInputRow(
    title = StringResource("Other"),
    placeholder = StringResource("Your answer"),
    mark = mark,
    isSelected = MutableStateFlow(isSelected),
    text = MutableStateFlow(text),
    onClick = {},
    onTextChange = {},
)

private fun numberField(
    value: String,
    suffix: String,
    placeholder: String = "Enter a number",
) = InputFieldRow(
    value = MutableStateFlow(value),
    placeholder = StringResource(placeholder),
    suffix = InputFieldRow.Suffix.Label(StringResource(suffix)),
    keyboardType = KeyboardType.Decimal,
    hasNextField = MutableStateFlow(false),
    onValueChange = {},
    onDone = {},
)

private fun textArea(value: String) = TextAreaRow(
    value = MutableStateFlow(value),
    placeholder = StringResource("Your answer"),
    onValueChange = {},
)

private fun picker(
    label: String?,
    value: String?,
    placeholder: String,
) = PickerRow(
    label = label?.let { StringResource(it) },
    value = MutableStateFlow(value?.let { StringResource(it) }),
    placeholder = StringResource(placeholder),
    onClick = {},
)

private fun wheelPicker(
    value: String?,
    isInitiallyExpanded: Boolean = false,
) = WheelPickerRow(
    label = StringResource("ft, in"),
    value = MutableStateFlow(value?.let { StringResource(it) }),
    placeholder = StringResource("Height"),
    wheels = listOf(
        WheelPicker(
            title = null,
            labels = listOf("4 ft", "5 ft", "6 ft"),
            isLooping = false,
            selection = MutableStateFlow(1),
            onSelectionChange = {},
        ),
        WheelPicker(
            title = null,
            labels = listOf("0 in", "3 in", "6 in", "9 in"),
            isLooping = false,
            selection = MutableStateFlow(2),
            onSelectionChange = {},
        ),
    ),
    onUnfold = {},
    isInitiallyExpanded = isInitiallyExpanded,
)

private fun menu(value: String?) = MenuRow(
    label = null,
    value = MutableStateFlow(value?.let { StringResource(it) }),
    placeholder = StringResource("Select…"),
    items = MutableStateFlow(menuItems("Never", "Sometimes", "Often", selected = value)),
)

private fun fileMenu() = MenuRow(
    label = null,
    value = MutableStateFlow(null),
    placeholder = StringResource("Select File"),
    items = MutableStateFlow(
        listOf(
            MenuRow.Item(
                title = StringResource("Take Photo"),
                icon = ImageResource(Icons.Outlined.PhotoCamera),
                isSelected = false,
                onClick = {},
            ),
            MenuRow.Item(
                title = StringResource("Select Photo"),
                icon = ImageResource(Icons.Outlined.PhotoLibrary),
                isSelected = false,
                onClick = {},
            ),
            MenuRow.Item(
                title = StringResource("Select File"),
                icon = ImageResource(Icons.Outlined.Description),
                isSelected = false,
                onClick = {},
            ),
        ),
    ),
)

private fun menuItems(
    vararg titles: String,
    selected: String?,
) = titles.map {
    MenuRow.Item(
        title = StringResource(it),
        icon = null,
        isSelected = it == selected,
        onClick = {},
    )
}

private fun slider(value: Float?) = SliderRow(
    value = MutableStateFlow(value),
    range = 0f..10f,
    step = 1f,
    onValueChange = {},
)

private fun strip(mark: OptionRow.Mark) = OptionStripRow(
    options = listOf("Very poor", "Poor", "Fair", "Good", "Very good").map {
        option(
            title = it,
            isSelected = it == "Good" || (mark == OptionRow.Mark.Multiple && it == "Fair"),
            mark = mark,
        )
    },
)

private fun search(query: String) = SearchFieldRow(
    query = MutableStateFlow(query),
    placeholder = StringResource("Search options…"),
    onQueryChange = {},
)

private fun attachment(
    name: String,
    size: String?,
) = AttachmentRow(
    name = StringResource(name),
    size = size?.let { StringResource(it) },
    thumbnail = null,
    removeDescription = StringResource("Remove"),
    onRemove = {},
)

private fun sampleImage(): ImageBitmap {
    val image = ImageBitmap(
        width = IMAGE_WIDTH,
        height = IMAGE_HEIGHT,
    )
    Canvas(image).apply {
        drawRect(
            rect = Rect(
                offset = Offset.Zero,
                size = Size(
                    width = IMAGE_WIDTH.toFloat(),
                    height = IMAGE_HEIGHT.toFloat(),
                ),
            ),
            paint = Paint().apply { color = Color.LightGray },
        )
        drawCircle(
            center = Offset(
                x = IMAGE_WIDTH / 2f,
                y = IMAGE_HEIGHT / 2f,
            ),
            radius = IMAGE_HEIGHT / 3f,
            paint = Paint().apply { color = Color.Gray },
        )
    }
    return image
}

private object CustomContent : ComposableContent {
    @Composable
    override fun Content(modifier: Modifier) {
        Box(modifier = modifier.padding(Spacings.medium)) {
            Text(text = "Custom content provided by the app")
        }
    }
}

private const val SEVEN = 7f
private const val IMAGE_WIDTH = 320
private const val IMAGE_HEIGHT = 180
