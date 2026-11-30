package com.nabadi.groundwork.feature.fieldnotes.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nabadi.groundwork.domain.model.SiteId
import com.nabadi.groundwork.ui.theme.GroundWorkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FieldNoteEditorScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun associatedSiteSelector_assignsAndClearsSite() {
        val siteId = SiteId("site-001")
        var selectedSiteId by mutableStateOf<SiteId?>(null)

        composeTestRule.setContent {
            GroundWorkTheme {
                FieldNoteEditorScreen(
                    uiState = FieldNoteEditorUiState(
                        siteId = selectedSiteId,
                        availableSites = listOf(
                            SiteOptionUiState(
                                id = siteId,
                                name = "North Warehouse",
                            ),
                        ),
                    ),
                    onTitleChange = {},
                    onAssociatedSiteChange = { selectedSiteId = it },
                    onStatusChange = {},
                    onBodyChange = {},
                    onSaveClick = {},
                    onDeleteClick = {},
                    onDiscardClick = {},
                    onBackClick = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(FIELD_NOTE_SITE_SELECTOR_TAG).performClick()
        composeTestRule.onNodeWithTag(fieldNoteSiteOptionTag(siteId)).performClick()

        composeTestRule.runOnIdle {
            assertEquals(siteId, selectedSiteId)
        }
        composeTestRule.onNodeWithText("North Warehouse").assertIsDisplayed()

        composeTestRule.onNodeWithTag(FIELD_NOTE_SITE_SELECTOR_TAG).performClick()
        composeTestRule.onNodeWithTag(FIELD_NOTE_UNASSIGNED_SITE_OPTION_TAG).performClick()

        composeTestRule.runOnIdle {
            assertNull(selectedSiteId)
        }
        composeTestRule.onNodeWithText("None / Unassigned").assertIsDisplayed()
    }

    @Test
    fun formFields_areEnabledWhenIdle() {
        setScreen(FieldNoteEditorUiState(title = "North gate issue"))

        assertFormFields(enabled = true)
    }

    @Test
    fun formFields_areDisabledWhileSaving() {
        setScreen(FieldNoteEditorUiState(title = "North gate issue", isSaving = true))

        assertFormFields(enabled = false)
    }

    @Test
    fun formFields_areDisabledWhileLoading() {
        // A load replaces the form, so input typed meanwhile would be lost.
        setScreen(FieldNoteEditorUiState(isEditing = true, isLoading = true))

        assertFormFields(enabled = false)
    }

    @Test
    fun siteOptionsError_preservesSelectedSiteLabelAndShowsError() {
        val siteId = SiteId("site-existing")

        composeTestRule.setContent {
            GroundWorkTheme {
                FieldNoteEditorScreen(
                    uiState = FieldNoteEditorUiState(
                        siteId = siteId,
                        siteOptionsLoadFailed = true,
                    ),
                    onTitleChange = {},
                    onAssociatedSiteChange = {},
                    onStatusChange = {},
                    onBodyChange = {},
                    onSaveClick = {},
                    onDeleteClick = {},
                    onDiscardClick = {},
                    onBackClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText(siteId.value).assertIsDisplayed()
        composeTestRule.onNodeWithText("Unable to load sites.").assertIsDisplayed()
    }

    private fun setScreen(uiState: FieldNoteEditorUiState) {
        composeTestRule.setContent {
            GroundWorkTheme {
                FieldNoteEditorScreen(
                    uiState = uiState,
                    onTitleChange = {},
                    onAssociatedSiteChange = {},
                    onStatusChange = {},
                    onBodyChange = {},
                    onSaveClick = {},
                    onDeleteClick = {},
                    onDiscardClick = {},
                    onBackClick = {},
                )
            }
        }
    }

    private fun assertFormFields(enabled: Boolean) {
        listOf(
            FIELD_NOTE_TITLE_FIELD_TAG,
            FIELD_NOTE_SITE_SELECTOR_TAG,
            FIELD_NOTE_BODY_FIELD_TAG,
        ).forEach { tag ->
            val node = composeTestRule.onNodeWithTag(tag)
            if (enabled) node.assertIsEnabled() else node.assertIsNotEnabled()
        }
    }
}
