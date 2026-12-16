package io.pieterswillens.poc.domain.email.ports

import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailDisplayName
import io.pieterswillens.poc.vocabulary.EmailMessageId
import io.pieterswillens.poc.vocabulary.Hyperlink
import io.pieterswillens.poc.vocabulary.ReceivedHeader
import io.pieterswillens.poc.vocabulary.Url
import kotlin.time.Instant

fun interface EmailParser {
    fun parse(email: ByteArray): EmailParsingResult
}

sealed interface EmailParsingResult {
    data class Ok(val parsedEmail: ParsedEmail) : EmailParsingResult
    data object Mislukt : EmailParsingResult
}

data class ParsedEmail(
    val from: EmailAdres,
    val replyTo: EmailAdres?,
    val returnPath: EmailAdres?,
    val displayName: EmailDisplayName?,
    val messageId: EmailMessageId,
    val receivedHeaders: List<ReceivedHeader>,
    val verzendDatum: Instant?,
    val urls: List<Url>,
    val hyperlinks: List<Hyperlink>
)
