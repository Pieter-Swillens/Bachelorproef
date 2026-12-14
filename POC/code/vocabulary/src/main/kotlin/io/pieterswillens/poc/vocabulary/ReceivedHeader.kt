package io.pieterswillens.poc.vocabulary

data class ReceivedHeader private constructor(val value: String) {
    companion object {
        private val WITRUIMTE_REGEX = Regex("\\s+")

        fun from(value: String) = ReceivedHeader(value.replace(WITRUIMTE_REGEX, " ").trim())
    }
}
