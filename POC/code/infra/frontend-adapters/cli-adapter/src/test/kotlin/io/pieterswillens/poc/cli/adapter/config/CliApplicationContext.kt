package io.pieterswillens.poc.cli.adapter.config

import io.pieterswillens.poc.cli.adapter.CliApplication
import io.pieterswillens.poc.cli.adapter.beoordeel.email.BeoordeelEmailCliCommand
import io.pieterswillens.poc.cli.adapter.creeer.dataset.CreeerDatasetCliCommand
import io.pieterswillens.poc.cli.adapter.evalueer.risicomodel.EvalueerRisicomodelCliCommand
import io.pieterswillens.poc.cli.adapter.mocks.*
import io.pieterswillens.poc.cli.adapter.registreer.email.RegistreerEmailCliCommand
import io.pieterswillens.poc.cli.adapter.train.risicomodel.TrainRisicomodelCliCommand
import java.io.PrintStream

class CliApplicationContext {

    val registreerEmail = MockRegistreerEmail()
    val creeerDataset = MockCreeerDataset()
    val trainRisicomodel = MockTrainRisicomodel()
    val evalueerRisicomodel = MockEvalueerRisicomodel()
    val beoordeelEmail = MockBeoordeelEmail()

    private val mockApplicationApis = listOf<MockApplicationApi<*>>(
        registreerEmail,
        creeerDataset,
        trainRisicomodel,
        evalueerRisicomodel,
        beoordeelEmail
    )

    fun cliApplication(out: PrintStream, err: PrintStream) = CliApplication(
        commands = listOf(
            RegistreerEmailCliCommand(registreerEmail),
            CreeerDatasetCliCommand(creeerDataset),
            TrainRisicomodelCliCommand(trainRisicomodel),
            EvalueerRisicomodelCliCommand(evalueerRisicomodel),
            BeoordeelEmailCliCommand(beoordeelEmail)
        ),
        out = out,
        err = err,
    )

    internal fun reset() {
        mockApplicationApis.forEach { it.reset() }
    }

    companion object {
        val context = CliApplicationContext()
    }
}