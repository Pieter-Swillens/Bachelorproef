package io.pieterswillens.poc.domain.email.detectiekenmerken

sealed interface ExtractieResult {
    data object NietAfwijkend: ExtractieResult
    data class Afwijkend(val bewijs: String): ExtractieResult
    data class Gemeten(val waarde: Int): ExtractieResult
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