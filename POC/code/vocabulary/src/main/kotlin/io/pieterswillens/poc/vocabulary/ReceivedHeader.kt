package io.pieterswillens.poc.vocabulary

import kotlin.time.Instant

data class ReceivedHeader private constructor(val value: String, val tijdstip: Instant?) {
    companion object {
        private val WITRUIMTE_REGEX = Regex("\\s+")

        fun from(value: String, tijdstip: Instant? = null) =
            ReceivedHeader(value.replace(WITRUIMTE_REGEX, " ").trim(), tijdstip)
    }
}
