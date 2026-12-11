//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * The value of an answer to a task, as the participant gives it or as the questionnaire seeds it.
 */
internal sealed interface GroveAnswerValue {

    /**
     * Whether the value holds no answer.
     */
    val isEmpty: Boolean
        get() = when (this) {
            is Text -> text.isEmpty()
            is Choice -> selected.isEmpty() && other == null
            is Attachments -> files.isEmpty()
            is YesNo, is Temporal, is Number, is Quantity, is Custom -> false
        }

    data class Text(val text: String) : GroveAnswerValue

    data class YesNo(val value: Boolean) : GroveAnswerValue

    data class Temporal(val value: GroveTemporalValue) : GroveAnswerValue

    data class Number(val value: Double) : GroveAnswerValue

    data class Quantity(
        val value: Double,
        val unitCode: String,
    ) : GroveAnswerValue

    /**
     * The answer to a question of an app-defined kind, in the kind's own type.
     */
    data class Custom(val value: Any) : GroveAnswerValue

    /**
     * The options picked, by [GroveTaskKind.Choice.Option.id], and the "Other" text: `null` while
     * "Other" is not chosen.
     */
    data class Choice(
        val selected: Set<String>,
        val other: String?,
    ) : GroveAnswerValue {

        /**
         * This choice after a tap on [option], honouring single choice and exclusive options.
         */
        fun toggled(
            option: GroveTaskKind.Choice.Option,
            kind: GroveTaskKind.Choice,
        ): Choice {
            val wasSelected = option.id in selected
            return when {
                !kind.allowsMultipleSelection -> Choice(selected = if (wasSelected) emptySet() else setOf(option.id), other = null)
                wasSelected -> copy(selected = selected - option.id)
                option.isExclusive -> Choice(selected = setOf(option.id), other = null)
                else -> copy(selected = selected - kind.options.filter { it.isExclusive }.map { it.id }.toSet() + option.id)
            }
        }

        /**
         * This choice after a tap on "Other"; a newly chosen "Other" has an empty text.
         */
        fun toggledOther(kind: GroveTaskKind.Choice): Choice {
            val wasChosen = other != null
            return when {
                kind.allowsMultipleSelection -> copy(other = if (wasChosen) null else "")
                wasChosen -> Empty
                else -> Choice(selected = emptySet(), other = "")
            }
        }

        /**
         * This choice with [text] for "Other", or unchanged while "Other" is not chosen.
         */
        fun withOtherText(text: String): Choice = if (other == null) this else copy(other = text)

        companion object {
            val Empty = Choice(selected = emptySet(), other = null)
        }
    }

    /**
     * The [files] attached as the answer.
     */
    data class Attachments(val files: List<File>) : GroveAnswerValue {

        /**
         * One attached file, identified by [id], with its name, MIME type when known, and content.
         */
        data class File(
            val id: String,
            val fileName: String,
            val contentType: String?,
            val data: ByteArray,
        ) {

            /**
             * The size of the content in bytes.
             */
            val size: Int
                get() = data.size

            override fun equals(other: Any?): Boolean = other is File &&
                id == other.id &&
                fileName == other.fileName &&
                contentType == other.contentType &&
                data.contentEquals(other.data)

            override fun hashCode(): Int = listOf(id, fileName, contentType, data.contentHashCode()).hashCode()
        }
    }
}
