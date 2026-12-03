package io.pieterswillens.poc.cli.adapter.beoordeel

import io.pieterswillens.poc.api.Uitlegpunt
import io.pieterswillens.poc.cli.adapter.config.CliTest
import io.pieterswillens.poc.cli.adapter.mocks.MockBeoordeelEmail.TestAction.*
import io.pieterswillens.poc.testdoubles.email.testbuilders.RawEmailTestBuilder
import io.pieterswillens.poc.vocabulary.RawEmail
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path
import kotlin.io.path.writeBytes

@DisplayName("Given a CLI interface allowing a user to beoordeel an email")
class BeoordeelEmailCliTest : CliTest {

    @TempDir
    lateinit var tempDir: Path

    private val command = "beoordeel"

    @Test
    fun `when successfully beoordelen an email then the risicoscore and the uitleg are provided`() {
        val rawEmail = RawEmailTestBuilder().build()
        context.beoordeelEmail.setNextAction(RISICOSCORE_BEPAALD)

        val result = runCli(command, rawEmail.toPath())

        assertThat(result.exitCode).isEqualTo(0)
        assertThat(result.stderr).isEmpty()
        assertThat(result.stdout).contains(
            "Risicoscore: 87%",
            "Dit valt op aan deze e-mail:",
            "- Je antwoord wordt naar een ander adres gestuurd."
        )
        assertThat(context.beoordeelEmail.receivedInput!!.content).isEqualTo(rawEmail.content)
    }

    @Test
    fun `when no kenmerken stand out then this is reported`() {
        context.beoordeelEmail.setNextAction(RISICOSCORE_BEPAALD)
        context.beoordeelEmail.uitleg = emptyList()

        val result = runCli(command, RawEmailTestBuilder().build().toPath())

        assertThat(result.stdout).contains("Er zijn geen opvallende kenmerken gevonden in deze e-mail.")
        assertThat(result.stdout).doesNotContain("Dit valt op")
    }

    @Test
    fun `when a kenmerk contributes without bewijs then this is reported honestly`() {
        context.beoordeelEmail.setNextAction(RISICOSCORE_BEPAALD)
        context.beoordeelEmail.uitleg = listOf(Uitlegpunt(kenmerk = "A4_AANTAL_VERSCHILLENDE_DOMEINEN", bewijs = null))

        val result = runCli(command, RawEmailTestBuilder().build().toPath())

        assertThat(result.stdout).contains("- Het kenmerk A4_AANTAL_VERSCHILLENDE_DOMEINEN verhoogt de score, maar er is geen concreet bewijs beschikbaar.")
    }

    @Test
    fun `when the email cannot be processed then feedback is provided`() {
        context.beoordeelEmail.setNextAction(EMAIL_KON_NIET_WORDEN_VERWERKT)

        val result = runCli(command, RawEmailTestBuilder().with(bestandsnaam = "mail.eml").build().toPath())

        assertThat(result.exitCode).isEqualTo(1)
        assertThat(result.stdout).isEmpty()
        assertThat(result.stderr).isEqualTo("E-mail kon niet worden verwerkt: mail.eml")
    }

    @Test
    fun `when no risicomodel has been trained then feedback is provided`() {
        context.beoordeelEmail.setNextAction(NO_RISICOMODEL_AVAILABLE)

        val result = runCli(command, RawEmailTestBuilder().build().toPath())

        assertThat(result.exitCode).isEqualTo(1)
        assertThat(result.stdout).isEmpty()
        assertThat(result.stderr).isEqualTo("Er is nog geen risicomodel getraind. Een onderzoeker moet eerst een model trainen.")
    }

    @Test
    fun `when the file does not exist then the use case is not called`() {
        val result = runCli(command, tempDir.resolve("bestaat-niet.eml").toString())

        assertThat(result.exitCode).isEqualTo(64)
        assertThat(context.beoordeelEmail.receivedInput).isNull()
        assertThat(result.stderr).contains("Pad kon niet geresolved worden")
    }

    @Test
    fun `when the path refers to a directory then the use case is not called`() {
        val result = runCli(command, tempDir.toString())

        assertThat(result.exitCode).isEqualTo(64)
        assertThat(context.beoordeelEmail.receivedInput).isNull()
        assertThat(result.stderr).contains("Een map kan niet beoordeeld worden")
    }

    @ParameterizedTest
    @ValueSource(strings = ["pdf", "docx", "png", "zip"])
    fun `when the file has an unsupported extension then the use case is not called`(extension: String) {
        val result = runCli(command, RawEmailTestBuilder().with(bestandsnaam = "mail.$extension").build().toPath())

        assertThat(result.exitCode).isEqualTo(64)
        assertThat(context.beoordeelEmail.receivedInput).isNull()
        assertThat(result.stderr).contains("$extension wordt niet ondersteund.")
    }

    @Test
    fun `when the file argument is missing then the use case is not called`() {
        val result = runCli(command)

        assertThat(result.exitCode).isEqualTo(64)
        assertThat(context.beoordeelEmail.receivedInput).isNull()
        assertThat(result.stderr).isNotEmpty()
    }

    @ParameterizedTest
    @ValueSource(strings = ["-h", "--help"])
    fun `when the user requests help then documentation is provided`(argument: String) {
        val expectedOutput = javaClass.getResource("/beoordeel-help-output.txt")!!.readText()

        val result = runCli(command, argument)

        assertThat(result.exitCode).isEqualTo(0)
        assertThat(result.stdout).isEqualTo(expectedOutput)
    }

    private fun RawEmail.toPath(): String {
        val bestand = tempDir.resolve(this.bestandsnaam)
        bestand.writeBytes(this.content)
        return bestand.toString()
    }
}
