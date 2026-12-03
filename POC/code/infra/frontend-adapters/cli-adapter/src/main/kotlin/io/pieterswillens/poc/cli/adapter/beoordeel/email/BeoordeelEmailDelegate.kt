package io.pieterswillens.poc.cli.adapter.beoordeel.email

import io.pieterswillens.poc.api.BeoordeelEmail
import io.pieterswillens.poc.api.BeoordeelEmailInput
import io.pieterswillens.poc.cli.adapter.OndersteundeEmailBestanden.wordtOndersteund
import picocli.CommandLine
import picocli.CommandLine.ParameterException
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.readBytes

class BeoordeelEmailDelegate(
    private val beoordeelEmail: BeoordeelEmail,
    private val path: Path,
    private val commandLine: CommandLine
) {
    fun run(): Int {
        when {
            path.isDirectory() -> throw ParameterException(commandLine, "Een map kan niet beoordeeld worden. Verwijs naar één e-mailbestand.")
            !path.isRegularFile() -> throw ParameterException(commandLine, "Pad kon niet geresolved worden: $path")
            !path.wordtOndersteund() -> throw ParameterException(commandLine, "${path.extension} wordt niet ondersteund.")
        }

        val presenter = BeoordeelEmailCliPresenter(commandLine.out, commandLine.err, path.fileName.toString())
        beoordeelEmail.beoordeelEmail(BeoordeelEmailInput(content = path.readBytes()), presenter)
        return presenter.getResponse()
    }
}
