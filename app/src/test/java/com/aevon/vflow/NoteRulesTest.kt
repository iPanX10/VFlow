package com.aevon.vflow.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteRulesTest {
    private fun draft(title: String = "Ide", content: String = "Isi") =
        NoteDraft(title, content, "personal")

    @Test fun titleUpTo100AllowedAnd101Rejected() {
        assertTrue(validateNote(draft(title = "a".repeat(100))).isEmpty())
        assertTrue("title" in validateNote(draft(title = "a".repeat(101))))
    }

    @Test fun contentUpTo10000AllowedAnd10001Rejected() {
        assertTrue(validateNote(draft(content = "a".repeat(10_000))).isEmpty())
        assertTrue("content" in validateNote(draft(content = "a".repeat(10_001))))
    }

    @Test fun emptyAndWhitespaceOnlyNotesAreBlank() {
        assertTrue(isBlankNote(draft(title = "", content = "")))
        assertTrue(isBlankNote(draft(title = "   ", content = "\n\t")))
        assertFalse(isBlankNote(draft(title = "", content = "Isi saja")))
    }
}
