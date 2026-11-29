package com.nabadi.groundwork.feature.sites.editor

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteEditorUiStateTest {

    @Test
    fun `isBusy is false by default`() {
        val state = SiteEditorUiState()

        assertFalse(state.isBusy)
    }

    @Test
    fun `isBusy is true when loading`() {
        val state = SiteEditorUiState(isLoading = true)

        assertTrue(state.isBusy)
    }

    @Test
    fun `isBusy is true when saving`() {
        val state = SiteEditorUiState(isSaving = true)

        assertTrue(state.isBusy)
    }

    @Test
    fun `isBusy is true when deleting`() {
        val state = SiteEditorUiState(isDeleting = true)

        assertTrue(state.isBusy)
    }

    @Test
    fun `isClosing is false by default`() {
        assertFalse(SiteEditorUiState().isClosing)
    }

    @Test
    fun `isClosing is true once a completion is set`() {
        val state = SiteEditorUiState(completion = SiteEditorCompletion.DELETED)

        assertTrue(state.isClosing)
    }

    @Test
    fun `isBusy is true while the editor is closing`() {
        val state = SiteEditorUiState(
            name = "North Warehouse",
            completion = SiteEditorCompletion.SAVED,
        )

        assertTrue(state.isBusy)
        assertFalse(state.canSave)
    }

    @Test
    fun `canSave is false when name is blank`() {
        val state = SiteEditorUiState(name = "")

        assertFalse(state.canSave)
    }

    @Test
    fun `canSave is false when name contains only whitespace`() {
        val state = SiteEditorUiState(name = "   ")

        assertFalse(state.canSave)
    }

    @Test
    fun `canSave is true when name is not blank and state is not busy`() {
        val state = SiteEditorUiState(name = "Client site")

        assertTrue(state.canSave)
    }

    @Test
    fun `showNameRequiredError is false for a blank name that was not edited`() {
        val state = SiteEditorUiState(name = "")

        assertFalse(state.showNameRequiredError)
    }

    @Test
    fun `showNameRequiredError is true when an edited name is blank`() {
        val state = SiteEditorUiState(name = "   ", isNameEdited = true)

        assertTrue(state.showNameRequiredError)
    }

    @Test
    fun `showNameRequiredError is false when an edited name is not blank`() {
        val state = SiteEditorUiState(name = "Client site", isNameEdited = true)

        assertFalse(state.showNameRequiredError)
    }

    @Test
    fun `canSave is false after the site failed to load`() {
        val state = SiteEditorUiState(
            name = "North Warehouse",
            isEditing = true,
            error = SiteEditorError.LOAD_FAILED,
        )

        assertTrue(state.isLoadFailed)
        assertFalse(state.canSave)
    }

    @Test
    fun `a failed save does not block saving again`() {
        val state = SiteEditorUiState(
            name = "North Warehouse",
            error = SiteEditorError.SAVE_FAILED,
        )

        assertFalse(state.isLoadFailed)
        assertTrue(state.canSave)
    }

    @Test
    fun `canSave is false while loading`() {
        val state = SiteEditorUiState(
            name = "Client site",
            isLoading = true,
        )

        assertFalse(state.canSave)
    }

    @Test
    fun `canSave is false while saving`() {
        val state = SiteEditorUiState(
            name = "Client site",
            isSaving = true,
        )

        assertFalse(state.canSave)
    }

    @Test
    fun `canSave is false while deleting`() {
        val state = SiteEditorUiState(
            name = "Client site",
            isDeleting = true,
        )

        assertFalse(state.canSave)
    }
}