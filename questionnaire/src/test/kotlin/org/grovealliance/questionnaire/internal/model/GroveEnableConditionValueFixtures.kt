//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Values that enable conditions compare answers with, one per kind of value.
 */
internal object GroveEnableConditionValueFixtures {

    fun createYesNo(value: Boolean = true): GroveEnableCondition.Value.YesNo = GroveEnableCondition.Value.YesNo(value = value)

    fun createInteger(value: Long = 1): GroveEnableCondition.Value.Integer = GroveEnableCondition.Value.Integer(value = value)

    fun createDecimal(value: Double = 1.0): GroveEnableCondition.Value.Decimal = GroveEnableCondition.Value.Decimal(value = value)

    fun createText(value: String = "Text"): GroveEnableCondition.Value.Text = GroveEnableCondition.Value.Text(value = value)

    fun createTemporal(
        value: GroveTemporalValue = GroveTemporalValueFixtures.createDate(),
    ): GroveEnableCondition.Value.Temporal = GroveEnableCondition.Value.Temporal(value = value)

    fun createQuantity(
        value: Double = 1.0,
        unitCode: String? = "kg",
    ): GroveEnableCondition.Value.Quantity = GroveEnableCondition.Value.Quantity(value = value, unitCode = unitCode)

    fun createOption(id: String = "option"): GroveEnableCondition.Value.Option = GroveEnableCondition.Value.Option(id = id)
}
