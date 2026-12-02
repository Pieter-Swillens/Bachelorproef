package io.pieterswillens.poc.cli.adapter.evalueer.risicomodel

import io.pieterswillens.poc.api.EvalueerRisicomodel
import io.pieterswillens.poc.vocabulary.dataset.Seed
import picocli.CommandLine

class EvalueerRisicomodelDelegate(
    private val evalueerRisicomodel: EvalueerRisicomodel,
    private val seed: String?,
    private val commandLine: CommandLine
) {
    fun run(): Int {
        val presenter = EvalueerRisicomodelCliPresenter(commandLine.out, commandLine.err)
        evalueerRisicomodel.evalueerRisicomodel(seed.toVocabulary(), presenter)
        return presenter.getResponse()
    }

    private fun String?.toVocabulary(): Seed {
        if (this == null) {
            return Seed.DEFAULT
        }

        val parsedInt = this.toIntOrNull()
        if (parsedInt == null) {
            throw CommandLine.ParameterException(commandLine, "$this is een ongeldige seed. De seed moet een geheel getal zijn.")
        }

        return Seed(parsedInt)
    }

}
