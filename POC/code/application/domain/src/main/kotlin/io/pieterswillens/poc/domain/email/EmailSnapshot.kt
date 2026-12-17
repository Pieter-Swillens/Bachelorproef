package io.pieterswillens.poc.domain.email

import io.pieterswillens.poc.vocabulary.*
import kotlin.time.Instant

data class EmailSnapshot(
    val emailId: EmailId,
    val fromEmail: EmailAdres,
    val replyToEmail: EmailAdres?,
    val returnPathEmail: EmailAdres?,
    val displayName: EmailDisplayName?,
    val emailMessageId: EmailMessageId,
    val receivedHeaders: List<ReceivedHeader>,
    val verzendDatum: Instant?,
    val urls: List<Url>,
    val hyperlinks: List<Hyperlink>,
    val afbeeldingskaartLinks: List<Url>,
    val status: EmailStatus = EmailStatus.Geregistreerd
)
