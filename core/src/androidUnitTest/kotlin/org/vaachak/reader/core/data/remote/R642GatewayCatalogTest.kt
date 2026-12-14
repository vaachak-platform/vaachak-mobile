package org.vaachak.reader.core.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class R642GatewayCatalogTest {
    private val url = "https://fixture.tailnet.ts.net:8443/v1"
    private val token = "synthetic-key"

    private fun client(body: String, status: Int = 200, onRequest: () -> Unit = {}): PrivateGatewayClient =
        PrivateGatewayClient(OkHttpClient.Builder().addInterceptor { chain ->
            onRequest()
            val request = chain.request()
            assertEquals("GET", request.method)
            assertEquals("/v1/models", request.url.encodedPath)
            assertEquals("Bearer $token", request.header("Authorization"))
            assertNull(request.body)
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .code(status).message("fixture").body(body.toResponseBody()).build()
        }.build())

    @Test fun catalogAcceptsEmptyValidDistinctAndBoundaryAliases() = runBlocking {
        assertEquals(emptyList<String>(), client("""{"data":[]}""").listModels(url, token))
        assertEquals(listOf("local-chat", "other:v2"), client("""{"data":[{"id":"local-chat"},{"id":"other:v2"},{"id":"local-chat"}]}""").listModels(url, token))
        val ids = (0 until GatewayCatalogChoice.MAX_MODELS).map { "model-$it" }
        val body = ids.joinToString(",", "{\"data\":[", "]}") { "{\"id\":\"$it\"}" }
        assertEquals(ids, client(body).listModels(url, token))
        val exact = """{"data":[]}""".padEnd(65_536, ' ')
        assertEquals(emptyList<String>(), client(exact).listModels(url, token))
    }

    @Test fun catalogRejectsBadStatusOversizedMalformedOrInvalidEntries() = runBlocking {
        for (status in listOf(302, 401, 404, 429, 500)) {
            try { client("{}", status).listModels(url, token); fail("Expected HTTP failure") }
            catch (expected: GatewayHttpException) { assertEquals(status, expected.status) }
        }
        val tooMany = (0..GatewayCatalogChoice.MAX_MODELS).joinToString(",", "{\"data\":[", "]}") { "{\"id\":\"model-$it\"}" }
        for (body in listOf("x".repeat(65_537), "{}", """{"data":{}}""", tooMany,
            """{"data":[null]}""", """{"data":[{"id":3}]}""", """{"data":[{}]}""")) {
            try { client(body).listModels(url, token); fail("Expected response failure") }
            catch (expected: GatewayResponseException) { assertTrue(expected.message.orEmpty().isNotBlank()) }
        }
        try { client("not json").listModels(url, token); fail("Expected JSON failure") }
        catch (expected: JSONException) { assertTrue(expected.message.orEmpty().isNotBlank()) }
        try { client("""{"data":[{"id":"bad alias"}]}""").listModels(url, token); fail("Expected alias failure") }
        catch (expected: IllegalArgumentException) { assertTrue(expected.message.orEmpty().isNotBlank()) }
    }

    @Test fun invalidBaseOrCredentialNeverReachesTransport() = runBlocking {
        var requests = 0
        val client = client("{}", onRequest = { requests++ })
        for ((base, bearer) in listOf("https://outside.invalid:8443/v1" to token, url to "")) {
            try { client.listModels(base, bearer); fail("Expected input failure") }
            catch (expected: GatewayInputException) { assertTrue(expected.message.orEmpty().isNotBlank()) }
        }
        assertEquals(0, requests)
    }
}
