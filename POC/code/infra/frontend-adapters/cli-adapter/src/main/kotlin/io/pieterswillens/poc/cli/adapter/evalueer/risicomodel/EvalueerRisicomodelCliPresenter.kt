package io.pieterswillens.poc.cli.adapter.evalueer.risicomodel

import io.pieterswillens.poc.api.ClassificatieResultaat
import io.pieterswillens.poc.api.EvaluatieResultaat
import io.pieterswillens.poc.api.EvalueerRisicomodelPresenter
import io.pieterswillens.poc.api.UitlegResultaat
import io.pieterswillens.poc.cli.adapter.CliPresenter
import io.pieterswillens.poc.cli.adapter.ExitCode
import io.pieterswillens.poc.vocabulary.risicomodel.UitlegTekortkomingReden
import org.slf4j.LoggerFactory
import java.io.PrintWriter
import java.util.*

class EvalueerRisicomodelCliPresenter(
    private val out: PrintWriter,
    private val err: PrintWriter
) : EvalueerRisicomodelPresenter, CliPresenter() {

    override fun risicomodelGeevalueerd(evaluatieResultaat: EvaluatieResultaat) {
        LOGGER.info("Risicomodel geëvalueerd.")
        out.println("Classificatieprestaties (phishing is de positieve klasse)")
        evaluatieResultaat.classificatie.printNaar(out)
        out.println()
        out.println("Kwaliteit van de uitleg")
        evaluatieResultaat.uitleg.printNaar(out)
        exitCode = ExitCode.OK
    }

    override fun nogGeenRisicomodelGetraind() {
        LOGGER.info("Risicomodel kan niet worden geëvalueerd - geen risicomodel beschikbaar.")
        err.println("Er is nog geen risicomodel getraind. Train eerst een model.")
        exitCode = ExitCode.MISLUKT
    }

    override fun nogGeenDatasetAangemaakt() {
        LOGGER.info("Risicomodel kan niet worden geëvalueerd - geen dataset beschikbaar.")
        err.println("Er is nog geen dataset aangemaakt. De evaluatieset is onderdeel van de dataset.")
        exitCode = ExitCode.MISLUKT
    }

    override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() {
        LOGGER.info("Risicomodel kan niet worden geëvalueerd - nog niet alle detectiekenmerken werden berekend.")
        err.println("Het systeem is nog bezig met de verwerking van de data. Probeer later opnieuw.")
        exitCode = ExitCode.MISLUKT
    }

    private fun ClassificatieResultaat.printNaar(out: PrintWriter) {
        out.println("  FPR (false-positive-rate): ${fpr.asPercentage()}")
        out.println("  Recall: ${recall.asPercentage()}")
        out.println("  Precision: ${precision.asPercentage()}")
        out.println("  Accuracy: ${accuracy.asPercentage()}")
        out.println("  F1: ${f1.asPercentage()}")
        out.println("  Confusionmatrix: TP=$truePositives FP=$falsePositives TN=$trueNegatives FN=$falseNegatives")
    }

    private fun UitlegResultaat.printNaar(out: PrintWriter) {
        out.println("  Steekproef: $steekproefGrootte e-mails, $gecontroleerdeBijdragen bijdragende kenmerken gecontroleerd")
        if (voldoetAanUitgangspunten) {
            out.println("  Resultaat: de uitleg is waarheidsgetrouw en controleerbaar voor alle gecontroleerde kenmerken.")
        } else {
            out.println("  Resultaat: de uitleg voldoet niet - ${tekortkomingen.size} tekortkoming(en):")
            tekortkomingen.forEach { out.println("  - ${it.bestandsnaam}: ${it.kenmerk} - ${it.reden.asTekst()}") }
        }
    }

    private fun UitlegTekortkomingReden.asTekst() = when (this) {
        UitlegTekortkomingReden.KENMERK_NIET_VASTGESTELD -> "draagt bij, maar is niet vastgesteld in de e-mail"
        UitlegTekortkomingReden.GEEN_CONCREET_BEWIJS -> "draagt bij, maar verwijst niet naar concreet bewijs"
    }

    private fun Double?.asPercentage() = if (this == null) "n.v.t." else String.format(Locale.ROOT, "%.1f%%", this * 100)

    companion object {
        private val LOGGER = LoggerFactory.getLogger(EvalueerRisicomodelCliPresenter::class.java)
    }
}
