package io.pieterswillens.poc.vocabulary

data class Hyperlink(val bestemming: Url, val zichtbareTekst: String) {
    val heeftZichtbareTekst: Boolean
        get() = zichtbareTekst.isNotBlank()
}
