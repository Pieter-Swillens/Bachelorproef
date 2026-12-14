package io.pieterswillens.poc.domain.email.detectiekenmerken

sealed interface ExtractieResult {
    sealed interface Vastgesteld: ExtractieResult {
        val bewijs: String
    }

    data object NietAfwijkend: ExtractieResult
    data class Afwijkend(override val bewijs: String): Vastgesteld
    data class Gemeten(val waarde: Number, override val bewijs: String): Vastgesteld
    data object NietBepaalbaar: ExtractieResult

    fun toModelWaarde(): Double? {
        return when (this) {
            is Afwijkend -> 1.0
            is Gemeten -> waarde.toDouble()
            NietAfwijkend -> 0.0
            NietBepaalbaar -> null
        }
    }
}