package com.noor.quran.feature.profile

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.AppAppearance
import com.noor.quran.core.model.AppUser
import com.noor.quran.core.recitation.RecitationModelStorage
import androidx.lifecycle.viewmodel.compose.viewModel as composeViewModel

/**
 * Profile & Settings tab (iOS `ProfileView`): Account; General (language,
 * country, appearance, reading text); Offline & storage (the AI recitation
 * model and the tajweed-checks opt-in); Feedback; and App notes.
 *
 * @param modelStorage null hides the Offline & storage section (no Quran Lab key in this build).
 * @param onOpenReadingText null hides the Reading text row.
 */
@Composable
public fun ProfileScreen(
    viewModel: ProfileViewModel,
    modelStorage: RecitationModelStorage?,
    onOpenFeedback: () -> Unit,
    onOpenReadingText: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val modelRow = modelStorage?.let { storage ->
        composeViewModel(key = MODEL_ROW_KEY) { RecitationModelRowModel(storage) }
    }
    ProfileContent(
        state = state,
        actions = ProfileActions(
            onSignIn = viewModel::signInWithGoogle,
            onSignOut = viewModel::signOut,
            onLanguage = viewModel::setLanguage,
            onAppearance = viewModel::setAppearance,
            onShowTajweedChecks = viewModel::setShowTajweedChecks,
            onOpenFeedback = onOpenFeedback,
            onOpenReadingText = onOpenReadingText,
        ),
        modelRow = modelRow?.let { row -> { RecitationModelRow(row) } },
        modifier = modifier,
    )
}

private const val MODEL_ROW_KEY = "profile.recitationModelRow"

/** What the Profile rows can ask for; events go up, state comes down. */
internal class ProfileActions(
    val onSignIn: () -> Unit,
    val onSignOut: () -> Unit,
    val onLanguage: (String) -> Unit,
    val onAppearance: (AppAppearance) -> Unit,
    val onShowTajweedChecks: (Boolean) -> Unit,
    val onOpenFeedback: () -> Unit,
    val onOpenReadingText: (() -> Unit)?,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileContent(
    state: ProfileUiState,
    actions: ProfileActions,
    modelRow: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val systemAppearance = if (isSystemInDarkTheme()) AppAppearance.DARK else AppAppearance.LIGHT

    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.groupedBackground,
        topBar = {
            LargeTopAppBar(
                title = {
                    // LargeTopAppBar styles the expanded and collapsed titles itself.
                    Text(text = stringResource(R.string.tabs_profile), fontWeight = FontWeight.Bold)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.groupedBackground,
                    scrolledContainerColor = colors.groupedBackground,
                    titleContentColor = colors.text,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        val direction = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(direction),
                end = padding.calculateEndPadding(direction),
                top = padding.calculateTopPadding() + Spacing.sm,
                bottom = padding.calculateBottomPadding() + Spacing.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
        ) {
            item(key = "account", contentType = "section") {
                GroupedSection(header = stringResource(R.string.settingsPage_account)) {
                    val user = state.user
                    if (user != null) {
                        SignedInRows(user = user, onSignOut = actions.onSignOut)
                    } else {
                        SignedOutBlock(isSigningIn = state.isSigningIn, authError = state.authError, onSignIn = actions.onSignIn)
                    }
                }
            }
            item(key = "general", contentType = "section") {
                GroupedSection(header = stringResource(R.string.settingsPage_general)) {
                    LanguageRow(languages = state.languages, selectedCode = state.languageCode, onSelect = actions.onLanguage)
                    GroupedDivider()
                    CountryRow(countryName = state.countryName)
                    GroupedDivider()
                    AppearanceRow(selected = state.settings.appearance ?: systemAppearance, onSelect = actions.onAppearance)
                    actions.onOpenReadingText?.let { open ->
                        GroupedDivider()
                        ReadingTextRow(onClick = open)
                    }
                }
            }
            if (modelRow != null) {
                item(key = "downloads", contentType = "section") {
                    GroupedSection(header = stringResource(R.string.downloads_title)) {
                        modelRow()
                        GroupedDivider()
                        TajweedChecksToggle(checked = state.settings.showTajweedChecks, onCheckedChange = actions.onShowTajweedChecks)
                    }
                }
            }
            item(key = "feedback", contentType = "section") {
                GroupedSection(header = stringResource(R.string.feedback_title)) {
                    FeedbackRow(onClick = actions.onOpenFeedback)
                }
            }
            item(key = "app", contentType = "section") {
                GroupedSection(header = stringResource(R.string.settingsPage_app)) {
                    NoteRow(R.string.settingsPage_storageNote)
                    GroupedDivider()
                    NoteRow(R.string.practice_privacyNote)
                }
            }
        }
    }
}

private val previewActions = ProfileActions({}, {}, {}, {}, {}, {}, {})

private val previewLanguages = ProfileViewModel.OFFERED_LANGUAGE_CODES.map {
    LanguageOption(it, ProfileViewModel.languageDisplayName(it))
}

@Preview
@Composable
private fun ProfileSignedOutPreview() {
    NoorTheme {
        ProfileContent(
            state = ProfileUiState(languages = previewLanguages, authError = R.string.auth_notConfigured),
            actions = previewActions,
            modelRow = { RecitationModelRowContent(RecitationModelPhase.Downloaded(55_000_000), onDownload = {}, onDelete = {}) },
        )
    }
}

@Preview
@Composable
private fun ProfileSignedInDarkPreview() {
    NoorTheme(darkTheme = true) {
        ProfileContent(
            state = ProfileUiState(
                user = AppUser(id = "preview", email = "reader@example.com", displayName = "Reader"),
                languages = previewLanguages,
            ),
            actions = previewActions,
            modelRow = null,
        )
    }
}
