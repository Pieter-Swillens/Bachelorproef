package io.pieterswillens.poc.cli.adapter.beoordeel.email

import io.pieterswillens.poc.api.BeoordeelEmail
import io.pieterswillens.poc.cli.adapter.ExitCode
import picocli.CommandLine.*
import picocli.CommandLine.Model.CommandSpec
import java.nio.file.Path
import java.util.concurrent.Callable

@Command(
    name = "beoordeel",
    description = ["Beoordeelt een e-mail en geeft de risicoscore met uitleg terug. De e-mail wordt niet bewaard."],
    mixinStandardHelpOptions = true,
    exitCodeOnInvalidInput = ExitCode.GEBRUIK,
)
class BeoordeelEmailCliCommand(private val beoordeelEmail: BeoordeelEmail) : Callable<Int> {

    @Spec
    private lateinit var spec: CommandSpec

    @Parameters(
        index = "0",
        paramLabel = "<pad>",
        description = ["Pad naar het .eml-bestand dat beoordeeld moet worden"]
    )
    private lateinit var path: Path

    override fun call() = BeoordeelEmailDelegate(
        beoordeelEmail = beoordeelEmail,
        path = path,
        commandLine = spec.commandLine()
    ).run()
}
