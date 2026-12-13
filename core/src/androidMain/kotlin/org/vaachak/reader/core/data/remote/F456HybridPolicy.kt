package org.vaachak.reader.core.data.remote

/** Keep hybrid and private bearer namespaces separate before dispatch. */
internal object F456HybridPolicy {
    private const val HYBRID = "hybrid-chat"
    private val hybridToken = Regex("v_[A-Za-z0-9_-]{43}")

    fun allowed(model: String, bearer: String): Boolean =
        if (model == HYBRID) {
            hybridToken.matches(bearer)
        } else {
            !bearer.startsWith("v_")
        }
}
