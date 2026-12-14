package org.vaachak.reader.core.data.remote

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class F456HybridPolicyTest {
    @Test fun separateCredentials() {
        val hybrid = "v_" + "a".repeat(43)
        val private = "p_" + "a".repeat(43)
        assertTrue(F456HybridPolicy.allowed("hybrid-chat", hybrid))
        assertFalse(F456HybridPolicy.allowed("hybrid-chat", private))
        assertFalse(F456HybridPolicy.allowed("hybrid-chat", ""))
        assertFalse(F456HybridPolicy.allowed("hybrid-chat", "v_bad"))
        assertFalse(F456HybridPolicy.allowed("local-chat", hybrid))
        assertTrue(F456HybridPolicy.allowed("local-chat", private))
    }
}
