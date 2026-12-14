package org.vaachak.reader.core.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GatewayCatalogChoiceTest {
    @Test fun validateAndResolve() {
        assertEquals(listOf("local-chat", "other:1"), GatewayCatalogChoice.validated(listOf("local-chat", "other:1", "local-chat")))
        assertEquals("local-chat", GatewayCatalogChoice.resolve("", listOf("local-chat")))
        assertEquals("other:1", GatewayCatalogChoice.resolve("other:1", listOf("local-chat", "other:1")))
        assertEquals("", GatewayCatalogChoice.resolve("", listOf("a", "b")))
        assertEquals("saved", GatewayCatalogChoice.resolve("saved", emptyList()))
    }
    @Test fun rejectsInvalidOrOversizedCatalog() {
        for (ids in listOf(listOf(""), listOf("bad alias"), listOf("/bad"), List(129) { "m$it" })) {
            assertTrue(runCatching { GatewayCatalogChoice.validated(ids) }.isFailure)
        }
    }
}
