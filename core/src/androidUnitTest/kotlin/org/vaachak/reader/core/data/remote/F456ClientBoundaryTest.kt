package org.vaachak.reader.core.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class F456ClientBoundaryTest {
    private val gateway = "https://reader.tailnet.ts.net:8443/v1"
    private val hybrid = "v_" + "a".repeat(43)
    private val privateKey = "p_" + "a".repeat(43)

    @Test
    fun credentialsRejectedBeforeDispatch() = runBlocking {
        val client = PrivateGatewayClient(OkHttpClient.Builder().addInterceptor {
            error("Denied credential must not dispatch")
        }.build())
        for ((model, token) in listOf("hybrid-chat" to privateKey, "local-chat" to hybrid)) {
            try {
                client.chat(gateway, model, token, "fixture")
                fail("Expected chat credential rejection")
            } catch (e: GatewayInputException) {
                assertTrue(e.message.orEmpty().contains("separate gateway credential"))
            }
            try {
                client.probe(gateway, model, token)
                fail("Expected probe credential rejection")
            } catch (e: GatewayInputException) {
                assertTrue(e.message.orEmpty().contains("separate gateway credential"))
            }
        }
    }

    private fun clientFor(body: String) = PrivateGatewayClient(OkHttpClient.Builder().addInterceptor { chain ->
        val request = chain.request()
        assertEquals("Bearer $hybrid", request.header("Authorization"))
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
            .code(200).message("OK").body(body.toResponseBody("application/json".toMediaType())).build()
    }.build())

    @Test
    fun authorizedHybridProbe() = runBlocking {
        val client = clientFor("""{"data":[{"id":"hybrid-chat"}]}""")
        assertEquals(GatewayProbeResult.MODEL_LISTED, client.probe(gateway, "hybrid-chat", hybrid))
    }

    @Test
    fun boundedChatResponse() = runBlocking {
        val json = """{"choices":[{"message":{"content":"fixture"}}]}"""
        val exact = json.padEnd(131_072, ' ')
        assertEquals("fixture", clientFor(exact).chat(gateway, "hybrid-chat", hybrid, "fixture"))
        try {
            clientFor(exact + " ").chat(gateway, "hybrid-chat", hybrid, "fixture")
            fail("Expected oversized response rejection")
        } catch (e: GatewayResponseException) {
            assertTrue(e.message.orEmpty().contains("Gateway response too large"))
        }
    }
}
