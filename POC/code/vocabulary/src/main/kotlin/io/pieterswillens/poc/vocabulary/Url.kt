package io.pieterswillens.poc.vocabulary

data class Url private constructor(val value: String) {
    val gebruikersinfo: String?
        get() = authority()
            .substringBeforeLast('@', missingDelimiterValue = "")
            .takeIf { it.isNotEmpty() }

    val domeinnaam: Domeinnaam?
        get() {
            val authority = authority().substringAfterLast('@')

            val host = if (authority.startsWith("[")) authority else authority.substringBefore(':')

            return host.trimEnd('.')
                .takeIf { it.isNotEmpty() }
                ?.let { Domeinnaam(it) }
        }

    val pad: String
        get() = value.substringAfter("://", missingDelimiterValue = "")
            .dropWhile { it !in EINDE_VAN_AUTHORITY }
            .takeWhile { it !in EINDE_VAN_PAD }

    private fun authority() = value.substringAfter("://", missingDelimiterValue = "")
        .takeWhile { it !in EINDE_VAN_AUTHORITY }

    data class Domeinnaam internal constructor(val value: String)

    companion object {
        private const val EINDE_VAN_AUTHORITY = "/?#\\"
        private const val EINDE_VAN_PAD = "?#"

        fun from(value: String) = Url(value.trim())
    }
}
