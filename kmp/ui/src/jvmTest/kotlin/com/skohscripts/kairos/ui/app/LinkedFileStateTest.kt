package com.skohscripts.kairos.ui.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Ce que la version web fait de la réponse du navigateur sur son stockage (docs/spec/export-import.md R19, R20). */
class LinkedFileStateTest {
    /** export-import R19: a page outside a secure context is the page served without HTTPS. */
    @Test
    fun anInsecurePageKeepsNothing() {
        assertEquals(LinkedFileState.InsecurePage, LinkedFileState.ofPage("insecure"))
        assertTrue(LinkedFileState.InsecurePage.keepsNothing)
    }

    /** export-import R20: a storage that the browser refuses is told apart from a page without HTTPS. */
    @Test
    fun aRefusedStorageKeepsNothing() {
        assertEquals(LinkedFileState.StorageRefused, LinkedFileState.ofPage("refused"))
        assertTrue(LinkedFileState.StorageRefused.keepsNothing)
    }

    /** export-import R19: a page that keeps its data has no such state, whatever else the browser answers. */
    @Test
    fun aPageThatKeepsItsDataHasNoSuchState() {
        assertNull(LinkedFileState.ofPage("ok"))
        assertNull(LinkedFileState.ofPage(""))
        assertFalse(LinkedFileState.NotLinked.keepsNothing)
        assertFalse(LinkedFileState.SaveFailed("quota").keepsNothing)
    }
}
