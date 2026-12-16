package com.italeex.huiney.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.italeex.huiney.domain.Note
import com.italeex.huiney.ui.notes.NotesScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NotesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyState_showsHint_andAddCallsBack() {
        var added: String? = null
        composeRule.setContent {
            NotesScreen(notes = emptyList(), onAdd = { added = it }, onDelete = {})
        }

        composeRule.onNodeWithText("Записок пока нет").assertExists()
        composeRule.onNodeWithTag("note_input").performTextInput("хотел проверить сообщение")
        composeRule.onNodeWithTag("note_add").performClick()
        assertEquals("хотел проверить сообщение", added)
    }

    @Test
    fun note_showsTextAndFormattedDate_andDeleteConfirms() {
        var deleted: Long? = null
        val createdAt = 1_700_000_000_000L
        composeRule.setContent {
            NotesScreen(
                notes = listOf(Note(5, "хотел залипнуть", createdAt)),
                onAdd = {},
                onDelete = { deleted = it },
            )
        }

        composeRule.onNodeWithText("хотел залипнуть").assertExists()
        composeRule.onNodeWithText(formatDateTime(createdAt)).assertExists()
        composeRule.onNodeWithTag("note_delete_5").performClick()
        composeRule.onNodeWithTag("confirm_delete").performClick()
        assertEquals(5L, deleted)
    }
}
