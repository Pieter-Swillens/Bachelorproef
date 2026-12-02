package io.pieterswillens.poc.cli.adapter.evalueer

import io.pieterswillens.poc.api.EvaluatieResultaat
import io.pieterswillens.poc.api.UitlegResultaat
import io.pieterswillens.poc.api.UitlegTekortkomingResultaat
import io.pieterswillens.poc.cli.adapter.config.CliTest
import io.pieterswillens.poc.cli.adapter.mocks.MockEvalueerRisicomodel.Companion.DEFAULT_EVALUATIE_RESULTAAT
import io.pieterswillens.poc.cli.adapter.mocks.MockEvalueerRisicomodel.TestAction.*
import io.pieterswillens.poc.vocabulary.dataset.Seed
import io.pieterswillens.poc.vocabulary.risicomodel.UitlegTekortkomingReden
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("Given a CLI interface allowing a user to evalueer the risicomodel")
class EvalueerRisicomodelCliTest : CliTest {

    private val command = "evalueer"

    @Test
    fun `when succesfully evaluating the risicomodel then the classificatieprestaties are reported`() {
        context.evalueerRisicomodel.setNextAction(SUCCESSFULLY_EVALUATED)

        val result = runCli(command)

        assertThat(result.exitCode).isEqualTo(0)
        assertThat(result.stderr).isEmpty()
        assertThat(result.stdout).contains(
            "FPR (false-positive-rate): 10.0%",
            "Recall: 80.0%",
            "Precision: 88.9%",
            "Accuracy: 85.0%",
            "F1: 84.2%",
            "Confusionmatrix: TP=8 FP=1 TN=9 FN=2"
        )
        assertThat(context.evalueerRisicomodel.usedSeed).isEqualTo(Seed.DEFAULT)
    }

    @Test
    fun `when a metriek cannot be determined then it is reported as not applicable`() {
        context.evalueerRisicomodel.setNextAction(SUCCESSFULLY_EVALUATED)
        context.evalueerRisicomodel.evaluatieResultaat = DEFAULT_EVALUATIE_RESULTAAT.copy(
            classificatie = DEFAULT_EVALUATIE_RESULTAAT.classificatie.copy(fpr = null)
        )

        val result = runCli(command)

        assertThat(result.stdout).contains("FPR (false-positive-rate): n.v.t.")
    }

    @Test
    fun `when the uitleg meets the uitgangspunten then this is reported`() {
        context.evalueerRisicomodel.setNextAction(SUCCESSFULLY_EVALUATED)

        val result = runCli(command)

        assertThat(result.stdout).contains(
            "Steekproef: 20 e-mails, 5 bijdragende kenmerken gecontroleerd",
            "de uitleg is waarheidsgetrouw en controleerbaar voor alle gecontroleerde kenmerken"
        )
    }

    @Test
    fun `when the uitleg has tekortkomingen then each tekortkoming is reported`() {
        context.evalueerRisicomodel.setNextAction(SUCCESSFULLY_EVALUATED)
        context.evalueerRisicomodel.evaluatieResultaat = EvaluatieResultaat(
            classificatie = DEFAULT_EVALUATIE_RESULTAAT.classificatie,
            uitleg = UitlegResultaat(
                steekproefGrootte = 20,
                gecontroleerdeBijdragen = 5,
                tekortkomingen = listOf(
                    UitlegTekortkomingResultaat("a.eml", "A4_AANTAL_VERSCHILLENDE_DOMEINEN", UitlegTekortkomingReden.GEEN_CONCREET_BEWIJS),
                    UitlegTekortkomingResultaat("b.eml", "A1_FROM_WIJKT_AF_VAN_REPLY_TO", UitlegTekortkomingReden.KENMERK_NIET_VASTGESTELD),
                )
            )
        )

        val result = runCli(command)

        assertThat(result.exitCode).isEqualTo(0)
        assertThat(result.stdout).contains(
            "de uitleg voldoet niet - 2 tekortkoming(en):",
            "- a.eml: A4_AANTAL_VERSCHILLENDE_DOMEINEN - draagt bij, maar verwijst niet naar concreet bewijs",
            "- b.eml: A1_FROM_WIJKT_AF_VAN_REPLY_TO - draagt bij, maar is niet vastgesteld in de e-mail"
        )
    }

    @ParameterizedTest
    @ValueSource(strings = ["-s", "--seed"])
    fun `when the seed is provided then it is used for the steekproef`(argument: String) {
        context.evalueerRisicomodel.setNextAction(SUCCESSFULLY_EVALUATED)

        val result = runCli(command, argument, "1234")

        assertThat(result.exitCode).isEqualTo(0)
        assertThat(context.evalueerRisicomodel.usedSeed).isEqualTo(Seed(1234))
    }

    @Test
    fun `when the seed is not a whole number then the use case is not called`() {
        val result = runCli(command, "--seed", "abc")

        assertThat(result.exitCode).isEqualTo(64)
        assertThat(result.stderr).contains("abc is een ongeldige seed")
        assertThat(context.evalueerRisicomodel.usedSeed).isNull()
    }

    @Test
    fun `when no risicomodel has been trained then feedback is provided`() {
        context.evalueerRisicomodel.setNextAction(NO_RISICOMODEL_AVAILABLE)

        val result = runCli(command)

        assertThat(result.exitCode).isEqualTo(1)
        assertThat(result.stdout).isEmpty()
        assertThat(result.stderr).isEqualTo("Er is nog geen risicomodel getraind. Train eerst een model.")
    }

    @Test
    fun `when no dataset is available then feedback is provided`() {
        context.evalueerRisicomodel.setNextAction(NO_DATASET_AVAILABLE)

        val result = runCli(command)

        assertThat(result.exitCode).isEqualTo(1)
        assertThat(result.stdout).isEmpty()
        assertThat(result.stderr).isEqualTo("Er is nog geen dataset aangemaakt. De evaluatieset is onderdeel van de dataset.")
    }

    @Test
    fun `when the evaluatieset contains emails of which detectiekenmerken are not yet berekend then feedback is provided`() {
        context.evalueerRisicomodel.setNextAction(NO_DETECTIEKENMERKEN_BEREKEND)

        val result = runCli(command)

        assertThat(result.exitCode).isEqualTo(1)
        assertThat(result.stdout).isEmpty()
        assertThat(result.stderr).isEqualTo("Het systeem is nog bezig met de verwerking van de data. Probeer later opnieuw.")
    }

    @Test
    fun `when running the command in an interactive shell then the responses do not deviate from the normal cli usage`() {
        context.evalueerRisicomodel.setNextAction(SUCCESSFULLY_EVALUATED)

        val result = runInteractiveCli(command, "exit")

        assertThat(result.exitCode).isEqualTo(0)
        assertThat(result.stdout).contains("FPR (false-positive-rate): 10.0%")
    }

    @ParameterizedTest
    @ValueSource(strings = ["-h", "--help"])
    fun `when the user requests help then documentation is provided`(argument: String) {
        val expectedOutput = javaClass.getResource("/evalueer-help-output.txt")!!.readText()

        val result = runCli(command, argument)

        assertThat(result.exitCode).isEqualTo(0)
        assertThat(result.stdout).isEqualTo(expectedOutput)
    }
}
