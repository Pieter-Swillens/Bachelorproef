package io.pieterswillens.poc.domain.email

import io.pieterswillens.poc.vocabulary.*

data class EmailSnapshot(
    val emailId: EmailId,
    val fromEmail: EmailAdres,
    val replyToEmail: EmailAdres?,
    val returnPathEmail: EmailAdres?,
    val displayName: EmailDisplayName?,
    val emailMessageId: EmailMessageId,
    val receivedHeaders: List<ReceivedHeader>,
    val status: EmailStatus = EmailStatus.Geregistreerd
)
