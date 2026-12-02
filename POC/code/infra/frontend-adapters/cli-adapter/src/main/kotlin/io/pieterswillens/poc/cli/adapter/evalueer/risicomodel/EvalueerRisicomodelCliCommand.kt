package io.pieterswillens.poc.cli.adapter.evalueer.risicomodel

import io.pieterswillens.poc.api.EvalueerRisicomodel
import io.pieterswillens.poc.cli.adapter.ExitCode
import picocli.CommandLine.*
import picocli.CommandLine.Model.CommandSpec
import java.util.concurrent.Callable

@Command(
    name = "evalueer",
    description = ["Evalueert het meest recente risicomodel op de evaluatieset van de meest recente dataset: classificatieprestaties en kwaliteit van de uitleg."],
    mixinStandardHelpOptions = true,
    exitCodeOnInvalidInput = ExitCode.GEBRUIK,
)
class EvalueerRisicomodelCliCommand(private val evalueerRisicomodel: EvalueerRisicomodel): Callable<Int> {

    @Spec
    private lateinit var spec: CommandSpec

    @Option(
        names = ["-s", "--seed"],
        description = ["Seed voor de willekeurige steekproef waarmee de uitleg gecontroleerd wordt, voor reproduceerbare resultaten."]
    )
    private var seed: String? = null

    override fun call() = EvalueerRisicomodelDelegate(
        evalueerRisicomodel = evalueerRisicomodel,
        seed = seed,
        commandLine = spec.commandLine()
    ).run()
}
