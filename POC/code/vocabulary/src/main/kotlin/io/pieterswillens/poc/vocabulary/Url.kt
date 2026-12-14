package io.pieterswillens.poc.vocabulary

data class Url private constructor(val value: String) {
    val domeinnaam: Domeinnaam?
        get() {
            val authority = value.substringAfter("://", missingDelimiterValue = "")
                .takeWhile { it !in EINDE_VAN_AUTHORITY }
                .substringAfterLast('@')

            val host = if (authority.startsWith("[")) authority else authority.substringBefore(':')

            return host.trimEnd('.')
                .takeIf { it.isNotEmpty() }
                ?.let { Domeinnaam(it) }
        }

    data class Domeinnaam internal constructor(val value: String)

    companion object {
        private const val EINDE_VAN_AUTHORITY = "/?#\\"

        fun from(value: String) = Url(value.trim())
    }
}
