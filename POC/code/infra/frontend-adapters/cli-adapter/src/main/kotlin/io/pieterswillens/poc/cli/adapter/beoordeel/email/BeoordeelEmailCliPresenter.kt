package io.pieterswillens.poc.cli.adapter.beoordeel.email

import io.pieterswillens.poc.api.BeoordeelEmailPresenter
import io.pieterswillens.poc.api.Uitlegpunt
import io.pieterswillens.poc.cli.adapter.CliPresenter
import io.pieterswillens.poc.cli.adapter.ExitCode
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore
import org.slf4j.LoggerFactory
import java.io.PrintWriter
import kotlin.math.roundToInt

internal class BeoordeelEmailCliPresenter(
    private val out: PrintWriter,
    private val err: PrintWriter,
    private val bestandNaam: String
) : CliPresenter(), BeoordeelEmailPresenter {

    override fun risicoscoreBepaald(risicoscore: Risicoscore, uitleg: List<Uitlegpunt>) {
        LOGGER.info("E-mail beoordeeld: $bestandNaam - risicoscore: ${risicoscore.value}")
        out.println("Risicoscore: ${risicoscore.asPercentage()}")
        if (uitleg.isEmpty()) {
            out.println("Er zijn geen opvallende kenmerken gevonden in deze e-mail.")
        } else {
            out.println("Dit valt op aan deze e-mail:")
            uitleg.forEach { out.println("- ${it.asTekst()}") }
        }
        exitCode = ExitCode.OK
    }

    override fun emailKonNietWordenVerwerkt() {
        LOGGER.warn("E-mail kon niet worden verwerkt: $bestandNaam")
        err.println("E-mail kon niet worden verwerkt: $bestandNaam")
        exitCode = ExitCode.MISLUKT
    }

    override fun nogGeenRisicomodelGetraind() {
        LOGGER.info("E-mail kan niet worden beoordeeld - geen risicomodel beschikbaar.")
        err.println("Er is nog geen risicomodel getraind. Een onderzoeker moet eerst een model trainen.")
        exitCode = ExitCode.MISLUKT
    }

    private fun Risicoscore.asPercentage() = "${(value * 100).roundToInt()}%"

    private fun Uitlegpunt.asTekst() = bewijs ?: "Het kenmerk $kenmerk verhoogt de score, maar er is geen concreet bewijs beschikbaar."

    companion object {
        private val LOGGER = LoggerFactory.getLogger(BeoordeelEmailCliPresenter::class.java)
    }
}
