package org.vaachak.reader.core.data.remote

/** Accept only aliases that the existing gateway text client can actually request. */
object GatewayCatalogChoice {
    private val aliasPattern = Regex("^[A-Za-z0-9][A-Za-z0-9._:-]{0,100}$")
    const val MAX_MODELS = 128

    fun validated(ids: List<String>): List<String> {
        require(ids.size <= MAX_MODELS && ids.all { aliasPattern.matches(it) })
        return ids.distinct()
    }

    fun resolve(current: String, models: List<String>): String = when {
        current in models -> current
        models.size == 1 -> models.single()
        else -> current
    }
}
