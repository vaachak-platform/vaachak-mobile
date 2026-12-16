package org.vaachak.reader.leisure.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vaachak.reader.core.data.remote.PrivateGatewayEndpoint

class PrivateGatewayFormTextTest {
    @Test
    fun hintNamesTheFirstMissingStepInOrder() {
        assertEquals("Turn off Offline Mode to run these checks.",
            gatewayCheckHint(offline = true, active = false, keySaved = false, saved = false))
        assertEquals("Choose Private AI Gateway as the text provider in AI & Providers to run these checks.",
            gatewayCheckHint(offline = false, active = false, keySaved = false, saved = false))
        assertEquals("Save the access key in step 2 to run these checks.",
            gatewayCheckHint(offline = false, active = true, keySaved = false, saved = false))
        assertEquals("Tap Save Changes, then run these checks.",
            gatewayCheckHint(offline = false, active = true, keySaved = true, saved = false))
        assertNull(gatewayCheckHint(offline = false, active = true, keySaved = true, saved = true))
    }

    @Test
    fun exampleAddressIsAcceptedAndGeneric() {
        assertEquals(GATEWAY_URL_EXAMPLE, PrivateGatewayEndpoint.normalizedBase(GATEWAY_URL_EXAMPLE))
        assertTrue(GATEWAY_URL_EXAMPLE.startsWith("https://my-server."))
        assertFalse(PRIVATE_GATEWAY_LABEL.contains(Regex("[0-9]")))
    }
}
