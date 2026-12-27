package com.skohscripts.kairos.core.text

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Profondeur d'un fichier JSON reçu (docs/spec/export-import.md § Reading a file) ; tourne aussi dans Chrome (`kmp.yml`). */
class JsonNestingTest {
    private fun lists(levels: Int) = "[".repeat(levels) + "]".repeat(levels)

    @Serializable
    private class OneField(val format: String? = null)

    /** export-import R4: 32 levels of objects and lists are read, one more is not. */
    @Test
    fun thirtyTwoLevelsAreReadAndOneMoreIsNot() {
        assertFalse(JsonNesting.isTooDeep("""{"x":${lists(31)}}"""))
        assertTrue(JsonNesting.isTooDeep("""{"x":${lists(32)}}"""))
        assertTrue(JsonNesting.isTooDeep("""{"x":""".repeat(33) + "1" + "}".repeat(33)))
        // Des listes côte à côte ne s'ajoutent pas.
        assertFalse(JsonNesting.isTooDeep(List(100) { lists(31) }.joinToString(",", "[", "]")))
    }

    /** export-import R4: the brackets of a text do not count, and an escaped quote does not end it. */
    @Test
    fun bracketsInsideATextDoNotCount() {
        val brackets = "[{".repeat(100)
        assertFalse(JsonNesting.isTooDeep("""{"title":"$brackets"}"""))
        assertFalse(JsonNesting.isTooDeep("""{"title":"dit \" $brackets"}"""))
        assertTrue(JsonNesting.isTooDeep("""{"title":"C:\\","x":${lists(32)}}"""))
    }

    /** export-import R4: a hundred thousand nested lists are counted, and skipped by the reading of `format`, without a crash. */
    @Test
    fun aHundredThousandNestedListsDoNotOverflow() {
        val text = """{"x":${lists(100_000)},"format":"kairos-export"}"""
        assertTrue(JsonNesting.isTooDeep(text))
        // Une classe générée saute un champ inconnu sans s'appeler elle-même : `TeamExchangeCodec.detect` en dépend.
        assertEquals("kairos-export", Json { ignoreUnknownKeys = true }.decodeFromString(OneField.serializer(), text).format)
    }
}
