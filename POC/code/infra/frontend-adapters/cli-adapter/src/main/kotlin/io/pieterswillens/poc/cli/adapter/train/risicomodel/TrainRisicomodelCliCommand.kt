package io.pieterswillens.poc.cli.adapter.train.risicomodel

import io.pieterswillens.poc.api.TrainRisicomodel
import io.pieterswillens.poc.cli.adapter.ExitCode
import picocli.CommandLine
import picocli.CommandLine.Command
import picocli.CommandLine.Spec
import java.util.concurrent.Callable

@Command(
    name = "train",
    description = ["Traint een risicomodel op basis van de meest recente dataset. Het verkregen risicomodel kan later gebruikt worden om emails tegen af te toetsen."],
    mixinStandardHelpOptions = true,
    exitCodeOnInvalidInput = ExitCode.GEBRUIK,
)
class TrainRisicomodelCliCommand(private val trainRisicomodel: TrainRisicomodel): Callable<Int> {

    @Spec
    private lateinit var spec: CommandLine.Model.CommandSpec

    override fun call() = TrainRisicomodelDelegate(
        creeerDataset = trainRisicomodel,
        commandLine = spec.commandLine()
    ).run()
}