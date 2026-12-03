package io.pieterswillens.poc.api

import io.pieterswillens.poc.vocabulary.Presenter
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore

fun interface BeoordeelEmail {
    fun beoordeelEmail(input: BeoordeelEmailInput, presenter: BeoordeelEmailPresenter)
}

data class BeoordeelEmailInput(
    val content: ByteArray
)

interface BeoordeelEmailPresenter: Presenter {
    fun risicoscoreBepaald(risicoscore: Risicoscore, uitleg: List<Uitlegpunt>)
    fun emailKonNietWordenVerwerkt()
    fun nogGeenRisicomodelGetraind()
}

data class Uitlegpunt(
    val kenmerk: String,
    val bewijs: String?
)
