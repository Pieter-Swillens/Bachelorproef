package io.pieterswillens.poc.cli.adapter

import java.nio.file.Path
import kotlin.io.path.extension

internal object OndersteundeEmailBestanden {
    // TODO: temp filtering - should be moved to domain
    private val ONDERSTEUNDE_EXTENSIES = listOf("eml", "txt")

    fun Path.wordtOndersteund() = extension in ONDERSTEUNDE_EXTENSIES
}
