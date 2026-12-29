package com.keino.minispotify

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class LibraryScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun waitFor(matcher: SemanticsMatcher) {
        ui.waitUntil(10_000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun openSavedAlbumAndReturnToLibrary() {
        ui.onNodeWithText("Albums").performClick()
        waitFor(hasScrollToIndexAction())
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Focus Session"))
        ui.onNodeWithText("Focus Session").performClick()
        waitFor(hasText("Quiet Study"))
        val save = hasContentDescription("Save album to favorites")
        val remove = hasContentDescription("Remove album from favorites")
        val wasSaved = ui.onAllNodes(remove).fetchSemanticsNodes().isNotEmpty()
        if (!wasSaved) {
            ui.onNode(save).performClick()
            waitFor(remove)
        }
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Favorites").performClick()
        waitFor(hasText("Focus Session"))
        ui.onNodeWithText("Focus Session").performClick()
        waitFor(hasText("Morning Notes"))
        ui.onNode(remove).assertExists()
        if (!wasSaved) {
            ui.onNode(remove).performClick()
            waitFor(save)
        }
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onAllNodesWithText("Favorites").assertCountEquals(2)
        if (!wasSaved) ui.onNodeWithText("Focus Session").assertDoesNotExist()
    }
}
