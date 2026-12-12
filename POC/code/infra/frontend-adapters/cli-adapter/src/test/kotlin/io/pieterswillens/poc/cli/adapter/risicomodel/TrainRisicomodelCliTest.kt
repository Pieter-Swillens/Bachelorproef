package io.pieterswillens.poc.cli.adapter.risicomodel

import io.pieterswillens.poc.cli.adapter.config.CliTest
import io.pieterswillens.poc.cli.adapter.mocks.MockTrainRisicomodel.TestAction
import io.pieterswillens.poc.cli.adapter.mocks.MockTrainRisicomodel.TestAction.NO_DATASET_AVAILABLE
import io.pieterswillens.poc.cli.adapter.mocks.MockTrainRisicomodel.TestAction.SUCCESSFULLY_TRAINED
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("Given a CLI interface allowing a user to train a risicomodel")
class TrainRisicomodelCliTest: CliTest {

    private val command = "train"

    @Test
    fun `when succesfully training a risicomodel`() {
        context.trainRisicomodel.setNextAction(SUCCESSFULLY_TRAINED)

        val result = runCli(command)

        assertThat(result.exitCode).isEqualTo(0)
        assertThat(result.stdout).isEqualTo("Risicomodel succesvol getrained.")
        assertThat(result.stderr).isEmpty()
    }

    @Test
    fun `when no dataset is available`() {
        context.trainRisicomodel.setNextAction(NO_DATASET_AVAILABLE)

        val result = runCli(command)

        assertThat(result.exitCode).isEqualTo(1)
        assertThat(result.stdout).isEmpty()
        assertThat(result.stderr).isEqualTo("Er is nog geen dataset aangemaakt. Het model het een dataset nodig om op getrained te worden.")
    }

    @Test
    fun `when no model satisfies the prestatie-eisen`() {
        context.trainRisicomodel.setNextAction(TestAction.NO_MODEL_SATISFIES_REQUIREMENTS)

        val result = runCli(command)

        assertThat(result.exitCode).isEqualTo(1)
        assertThat(result.stdout).isEmpty()
        assertThat(result.stderr).isEqualTo("Geen enkel model haalt de vereiste prestaties (te veel false positives of te weinig herkende phishing). Er werd geen nieuw model bewaard.")
    }

    @Test
    fun `when the command is unknown then the use case is not called`() {
        val result = runCli("$command-bestaat-niet")

        assertThat(result.exitCode).isEqualTo(64)
        assertThat(result.stderr).contains("bestaat-niet")
        assertThat(context.creeerDataset.usedSeed).isNull()
    }

    @Test
    fun `when trainingsdataset contains emails of which detectiekenmerken are not yet berekend`() {
        context.trainRisicomodel.setNextAction(TestAction.NO_DETECTIEKENMERKEN_BEREKEND)

        val result = runCli(command)

        assertThat(result.exitCode).isEqualTo(1)
        assertThat(result.stdout).isEmpty()
        assertThat(result.stderr).isEqualTo("Het systeem is nog bezig met de verwerking van de data. Probeer later opnieuw.")
    }


    @Test
    fun `when running the command in an interactive shell then the responses do not deviate from the normal cli usage`() {
        context.trainRisicomodel.setNextAction(SUCCESSFULLY_TRAINED)

        val result = runInteractiveCli(command, "exit")

        assertThat(result.exitCode).isEqualTo(0)
        assertThat(result.stdout).contains("Risicomodel succesvol getrained.")
    }

    @ParameterizedTest
    @ValueSource(strings = ["-h", "--help"])
    fun `when the user requests help then documentation is provided`(argument: String) {
        val expectedOutput = javaClass.getResource("/train-help-output.txt")!!.readText()

        val result = runCli(command, argument)

        assertThat(result.exitCode).isEqualTo(0)
        assertThat(result.stdout).isEqualTo(expectedOutput)
    }

}