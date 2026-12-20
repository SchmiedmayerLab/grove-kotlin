//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A [MutableGroveScaffoldState] that records the dialogs and toast messages it is asked to show,
 * handing the dialogs back unwrapped so that tests can press their buttons.
 */
class FakeMutableGroveScaffoldState : MutableGroveScaffoldState {
    private val _dialogs = mutableListOf<DialogComposableContent>()
    private val _toasts = mutableListOf<StringResource>()
    private val _widgets = MutableStateFlow(
        GroveScaffoldWidgets(
            appBar = null,
            ignoreAppBarPadding = false,
            navBar = null,
            toast = null,
            bottomSheet = null,
            dialog = null,
            overlay = null,
        )
    )

    /**
     * The dialogs shown, in call order.
     */
    val dialogs: List<DialogComposableContent> get() = _dialogs

    /**
     * The messages of the toasts shown, in call order.
     */
    val toasts: List<StringResource> get() = _toasts

    override val widgets: StateFlow<GroveScaffoldWidgets> = _widgets.asStateFlow()

    override fun setAppBar(appBar: GroveAppBar?) {
        _widgets.value = _widgets.value.copy(appBar = appBar)
    }

    override fun setNavBar(navBar: GroveNavBar?) {
        _widgets.value = _widgets.value.copy(navBar = navBar)
    }

    override fun showBottomSheet(sheet: BottomSheetComposableContent) = Unit

    override fun dismissBottomSheet() = Unit

    override fun showDialog(dialog: DialogComposableContent) {
        _dialogs.add(dialog)
    }

    override fun dismissDialog() = Unit

    override fun showOverlay(overlay: ComposableContent) = Unit

    override fun dismissOverlay() = Unit

    override fun showToast(
        imageResource: ImageResource?,
        message: StringResource,
        displayStyle: GroveToastDisplayStyle,
    ) {
        _toasts.add(message)
    }

    override fun hideToast() = Unit

    override fun setIgnoreAppBarPadding(ignoreAppBarPadding: Boolean) = Unit

    override fun asScaffoldState(): GroveScaffoldState = this
}
