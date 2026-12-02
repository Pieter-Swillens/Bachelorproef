package io.pieterswillens.poc.vocabulary.risicomodel

data class Risicoscore(val value: Double) {
    init {
        require(value in MINIMUM..MAXIMUM) { "Een risicoscore ligt tussen $MINIMUM en $MAXIMUM: $value" }
    }

    private companion object {
        private const val MINIMUM = 0.0
        private const val MAXIMUM = 1.0
    }
}
