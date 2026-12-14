package com.example.shine.feature.shortcut

import com.example.shine.core.model.ConversationType
import org.junit.Assert.assertEquals
import org.junit.Test

class ShareShortcutIconLoaderTest {

    @Test
    fun extractMonogram_singleWord_returnsFirstUppercaseChar() {
        assertEquals("G", ShareShortcutIconLoader.extractMonogram("general", ConversationType.CHANNEL))
        assertEquals("A", ShareShortcutIconLoader.extractMonogram("alice", ConversationType.DIRECT))
    }

    @Test
    fun extractMonogram_multiWordOrHyphenated_returnsTwoInitials() {
        assertEquals("DT", ShareShortcutIconLoader.extractMonogram("design team", ConversationType.CHANNEL))
        assertEquals("EB", ShareShortcutIconLoader.extractMonogram("eng-backend", ConversationType.CHANNEL))
        assertEquals("JD", ShareShortcutIconLoader.extractMonogram("Jane Doe", ConversationType.GROUP))
    }

    @Test
    fun extractMonogram_hashPrefixed_stripsHash() {
        assertEquals("G", ShareShortcutIconLoader.extractMonogram("#general", ConversationType.CHANNEL))
    }

    @Test
    fun extractMonogram_blank_returnsTypeFallback() {
        assertEquals("#", ShareShortcutIconLoader.extractMonogram("   ", ConversationType.CHANNEL))
        assertEquals("?", ShareShortcutIconLoader.extractMonogram("", ConversationType.DIRECT))
    }
}
