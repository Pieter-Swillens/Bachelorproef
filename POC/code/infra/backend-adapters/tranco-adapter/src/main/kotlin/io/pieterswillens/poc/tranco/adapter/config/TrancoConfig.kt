package io.pieterswillens.poc.tranco.adapter.config

data class TrancoConfigProperties(
    val minimumLengte: Int = 4,
    val uitgeslotenMerken: Set<String> = setOf("mail"),
    val resource: String = STANDAARD_RESOURCE
) {
    companion object {
        const val STANDAARD_RESOURCE = "/tranco/20261206.csv"
    }
}
