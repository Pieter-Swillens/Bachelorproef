package io.pieterswillens.poc.main

import io.pieterswillens.poc.cli.adapter.CliApplication
import io.pieterswillens.poc.cli.adapter.beoordeel.email.BeoordeelEmailCliCommand
import io.pieterswillens.poc.cli.adapter.creeer.dataset.CreeerDatasetCliCommand
import io.pieterswillens.poc.cli.adapter.evalueer.risicomodel.EvalueerRisicomodelCliCommand
import io.pieterswillens.poc.cli.adapter.registreer.email.RegistreerEmailCliCommand
import io.pieterswillens.poc.cli.adapter.train.risicomodel.TrainRisicomodelCliCommand
import io.pieterswillens.poc.main.dependencies.Dependencies
import kotlin.system.exitProcess

fun main(args: Array<String>) {

    val cliCommands = listOf(
        RegistreerEmailCliCommand(Dependencies.registreerEmail),
        CreeerDatasetCliCommand(Dependencies.creeerDataset),
        TrainRisicomodelCliCommand(Dependencies.trainRisicomodel),
        EvalueerRisicomodelCliCommand(Dependencies.evalueerRisicomodel),
        BeoordeelEmailCliCommand(Dependencies.beoordeelEmail)
    )

    val cli = CliApplication(commands = cliCommands)

    exitProcess(
        if (args.isEmpty()) cli.runInteractive()
        else cli.run(args)
    )
}