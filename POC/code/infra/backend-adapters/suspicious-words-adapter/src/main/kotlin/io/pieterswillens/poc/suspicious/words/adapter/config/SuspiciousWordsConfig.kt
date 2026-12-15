package io.pieterswillens.poc.suspicious.words.adapter.config

data class SuspiciousWordsConfigProperties(
    val resource: String = STANDAARD_RESOURCE
) {
    companion object {
        const val STANDAARD_RESOURCE = "/suspicious-words/suspicious-words.txt"
    }
}
