package io.pieterswillens.poc.cli.adapter.train.risicomodel

import io.pieterswillens.poc.api.TrainRisicomodelPresenter
import io.pieterswillens.poc.cli.adapter.CliPresenter
import io.pieterswillens.poc.cli.adapter.ExitCode
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId
import org.slf4j.LoggerFactory
import java.io.PrintWriter

class TrainRisicomodelCliPresenter(
    private val out: PrintWriter,
    private val err: PrintWriter
): TrainRisicomodelPresenter, CliPresenter() {
    override fun risicoModelGetraind(risicoModelId: RisicomodelId) {
        LOGGER.info("Risicomodel met ID $risicoModelId successvol getrained.")
        out.println("Risicomodel succesvol getrained.")
        exitCode = ExitCode.OK
    }

    override fun nogGeenDatasetAangemaakt() {
        LOGGER.info("Risicomodel kan niet worden getrained - geen dataset beschikbaar.")
        err.println("Er is nog geen dataset aangemaakt. Het model het een dataset nodig om op getrained te worden.")
        exitCode = ExitCode.MISLUKT
    }

    override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() {
        LOGGER.info("Risicomodel kan niet worden getrained - nog niet alle detectiekenmerken werden berekend.")
        err.println("Het systeem is nog bezig met de verwerking van de data. Probeer later opnieuw.")
        exitCode = ExitCode.MISLUKT
    }

    override fun geenModelVoldoetAanPrestatieEisen() {
        LOGGER.info("Risicomodel kan niet worden getrained - geen enkel model voldoet aan de prestatie-eisen.")
        err.println("Geen enkel model haalt de vereiste prestaties (te veel false positives of te weinig herkende phishing). Er werd geen nieuw model bewaard.")
        exitCode = ExitCode.MISLUKT
    }

    companion object {
        private val LOGGER = LoggerFactory.getLogger(TrainRisicomodelPresenter::class.java)
    }

}
