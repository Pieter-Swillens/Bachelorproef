package io.pieterswillens.poc.cli.adapter.train.risicomodel

import io.pieterswillens.poc.api.TrainRisicomodel
import picocli.CommandLine

class TrainRisicomodelDelegate(
    private val creeerDataset: TrainRisicomodel,
    private val commandLine: CommandLine
) {
    fun run(): Int {
        val presenter = TrainRisicomodelCliPresenter(commandLine.out, commandLine.err)
        creeerDataset.trainRisicomodel(presenter)
        return presenter.getResponse()
    }
}
