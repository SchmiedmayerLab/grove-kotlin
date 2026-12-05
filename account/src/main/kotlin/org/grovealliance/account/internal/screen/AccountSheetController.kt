//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account.internal.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Lock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.grovealliance.account.Account
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.AccountKey
import org.grovealliance.account.AccountKeyCategory
import org.grovealliance.account.AccountKeys
import org.grovealliance.account.AccountService
import org.grovealliance.account.AnyAccountKey
import org.grovealliance.account.isAnonymousUser
import org.grovealliance.account.isHiddenCredential
import org.grovealliance.core.coroutines.CoroutinesLauncher
import org.grovealliance.resources.Strings
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.MutableGroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.account.AccountOverviewItem
import org.grovealliance.ui.account.AccountSectionOverviewLayout
import org.grovealliance.ui.account.AnyAccountOverviewItem
import org.grovealliance.ui.account.StringDataDisplay
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.groveSection

/**
 * Single entry-point for all account-related bottom sheets.
 *
 * Accepts an [AccountSheetRequest] sealed type and returns the matching [AccountSheet]. Screens
 * opened from within a sheet, such as editing the name from the name overview, are pushed onto
 * that sheet's pages rather than opened as another sheet.
 */
internal class AccountSheetController(
    private val account: Account,
    private val accountService: AccountService,
    private val signUpSheetController: AccountSignUpSheetController,
    private val editKeyPageController: AccountKeyEditPageController,
    private val changePasswordPageController: AccountChangePasswordPageController,
) {

    /**
     * Returns a fully configured [AccountSheet] for the given [request].
     *
     * @param request Describes which sheet to build and carries its result callback.
     * @param coroutinesLauncher Launcher used for scaffold coroutines and async submission.
     */
    fun getSheet(
        request: AccountSheetRequest,
        coroutinesLauncher: CoroutinesLauncher,
    ): AccountSheet {
        if (request is AccountSheetRequest.SignUp) {
            return signUpSheetController.buildSheet(request, coroutinesLauncher)
        }
        val navigation = SheetNavigation(
            scaffoldState = MutableGroveScaffoldState(coroutinesLauncher = coroutinesLauncher),
            onClose = { request.onEvent(AccountSheetEvent.Dismissed) },
            onFinished = { request.onEvent(AccountSheetEvent.Success) },
        )
        when (request) {
            is AccountSheetRequest.EditKey -> pushEditKey(
                key = request.key,
                currentValue = request.currentValue,
                navigation = navigation,
            )
            is AccountSheetRequest.NameOverview -> navigation.push(
                title = request.title,
                page = buildNameOverviewPage(navigation = navigation),
            )
            is AccountSheetRequest.SecurityOverview -> navigation.push(
                title = StringResource(Strings.account_overview_sign_in_security),
                page = buildSecurityOverviewPage(navigation = navigation),
            )
            is AccountSheetRequest.ChangePassword -> pushChangePassword(navigation = navigation)
            is AccountSheetRequest.SignUp -> Unit
        }
        return AccountSheet(
            scaffoldState = navigation.scaffoldState,
            pages = navigation.pages,
            onBack = navigation::pop,
            onDismiss = { request.onEvent(AccountSheetEvent.Dismissed) },
        )
    }

    private fun pushEditKey(
        key: AnyAccountKey,
        currentValue: Any,
        navigation: SheetNavigation,
    ) {
        navigation.push(
            title = editKeyPageController.title(key = key),
            page = editKeyPageController.buildPage(
                key = key,
                currentValue = currentValue,
                scaffoldState = navigation.scaffoldState,
                onSaved = navigation::finish,
            ),
        )
    }

    private fun pushChangePassword(navigation: SheetNavigation) {
        navigation.push(
            title = changePasswordPageController.title,
            page = changePasswordPageController.buildPage(
                scaffoldState = navigation.scaffoldState,
                onSaved = navigation::finish,
            ),
        )
    }

    private fun buildNameOverviewPage(navigation: SheetNavigation) = AccountSheet.Page(
        key = NAME_SECTION_KEY,
        layout = account.details.map { details ->
            AccountSectionOverviewLayout(
                section = groveSection(key = NAME_SECTION_KEY) {
                    card(key = "items") {
                        nameItems(details = details, navigation = navigation).forEachIndexed { index, item ->
                            row(key = "$index", content = item)
                        }
                    }
                },
                icon = ImageResource(Icons.Default.AccountCircle),
            )
        },
    )

    private fun nameItems(
        details: AccountDetails?,
        navigation: SheetNavigation,
    ): List<AnyAccountOverviewItem> = buildList {
        val nameKeys = account.configuration
            .all()
            .filter { key -> key.category == AccountKeyCategory.Name && key.entry != null }
        // userId is the only credential shown in the name overview
        val userIdKeys = if (details != null && !details.isAnonymousUser && account.configuration[AccountKeys.userId::class] != null) {
            listOf(AccountKeys.userId)
        } else {
            emptyList()
        }
        (nameKeys + userIdKeys).forEach { key ->
            @Suppress("UNCHECKED_CAST")
            add(valueRow(key = key as AccountKey<Any>, details = details, navigation = navigation))
        }
    }

    private fun <V : Any> valueRow(
        key: AccountKey<V>,
        details: AccountDetails?,
        navigation: SheetNavigation,
    ): AnyAccountOverviewItem {
        @Suppress("UNCHECKED_CAST")
        val currentValue = details?.getAnyOrNull(key::class) as? V
        val onClick = {
            pushEditKey(
                key = key,
                currentValue = currentValue ?: key.initialValue.value,
                navigation = navigation,
            )
        }
        val display = key.display
        return if (display != null && currentValue != null) {
            AccountOverviewItem(
                title = accountService.displayName(key),
                valueDisplay = display,
                value = currentValue,
                leadingImage = null,
                showArrow = true,
                onClick = onClick,
            )
        } else {
            emptyValueRow(
                title = accountService.displayName(key),
                onClick = onClick,
            )
        }
    }

    private fun buildSecurityOverviewPage(navigation: SheetNavigation) = AccountSheet.Page(
        key = SECURITY_SECTION_KEY,
        layout = flowOf(
            AccountSectionOverviewLayout(
                section = groveSection(key = SECURITY_SECTION_KEY) {
                    card(key = "items") {
                        securityItems(navigation = navigation).forEachIndexed { index, item ->
                            row(key = "$index", content = item)
                        }
                    }
                },
                icon = ImageResource(Icons.Default.Lock),
            )
        ),
    )

    private fun securityItems(navigation: SheetNavigation): List<AnyAccountOverviewItem> = buildList {
        if (account.configuration[AccountKeys.password::class] != null) {
            add(
                emptyValueRow(
                    title = changePasswordPageController.title,
                    onClick = { pushChangePassword(navigation = navigation) },
                )
            )
        }
        account.configuration
            .all()
            .filter { key ->
                key !== AccountKeys.password &&
                    key.category == AccountKeyCategory.Credentials &&
                    key.entry != null &&
                    !key.isHiddenCredential
            }
            .forEach { key ->
                add(
                    emptyValueRow(
                        title = key.name,
                        onClick = {
                            pushEditKey(
                                key = key,
                                currentValue = key.initialValue.value,
                                navigation = navigation,
                            )
                        },
                    )
                )
            }
    }

    private fun emptyValueRow(
        title: StringResource,
        onClick: () -> Unit,
    ) = AccountOverviewItem(
        title = title,
        valueDisplay = StringDataDisplay(),
        value = "",
        leadingImage = null,
        showArrow = true,
        onClick = onClick,
    )

    /**
     * The pages of one sheet, with the app bar of the page on top: a close button on the first
     * page, a back button on every page stacked above it.
     */
    private class SheetNavigation(
        val scaffoldState: MutableGroveScaffoldState,
        private val onClose: () -> Unit,
        private val onFinished: () -> Unit,
    ) {
        private val titles = mutableListOf<StringResource>()
        private val _pages = MutableStateFlow<List<AccountSheet.Page>>(emptyList())

        val pages: StateFlow<List<AccountSheet.Page>> = _pages.asStateFlow()

        fun push(title: StringResource, page: AccountSheet.Page) {
            titles += title
            _pages.update { it + page }
            showAppBar()
        }

        fun pop() {
            if (titles.size <= 1) {
                onClose()
                return
            }
            titles.removeAt(titles.lastIndex)
            _pages.update { it.dropLast(1) }
            showAppBar()
        }

        /**
         * Leaves the page on top once its work is done: back to the page below it, or the whole
         * sheet when it is the first.
         */
        fun finish() {
            if (titles.size <= 1) onFinished() else pop()
        }

        private fun showAppBar() {
            val title = titles.last()
            val isStacked = titles.size > 1
            scaffoldState.setAppBar(
                appBar = groveAppBar {
                    title(title)
                    if (isStacked) back { pop() } else close { onClose() }
                },
            )
        }
    }

    private companion object {
        const val NAME_SECTION_KEY = "name"
        const val SECURITY_SECTION_KEY = "security"
    }
}
