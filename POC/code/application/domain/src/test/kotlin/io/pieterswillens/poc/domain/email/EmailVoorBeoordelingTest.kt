package io.pieterswillens.poc.domain.email

import io.pieterswillens.poc.domain.email.ports.ParsedEmail
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailDisplayName
import io.pieterswillens.poc.vocabulary.EmailMessageId
import io.pieterswillens.poc.vocabulary.Hyperlink
import io.pieterswillens.poc.vocabulary.ReceivedHeader
import io.pieterswillens.poc.vocabulary.Url
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import kotlin.time.Instant

@DisplayName("Given an email that is only offered for beoordeling")
class EmailVoorBeoordelingTest {

    private val parsedEmail = ParsedEmail(
        from = EmailAdres.from("afzender@bedrijf.be"),
        replyTo = EmailAdres.from("antwoord@ander.be"),
        returnPath = null,
        displayName = EmailDisplayName.from("Afzender"),
        messageId = EmailMessageId.random(),
        receivedHeaders = listOf(ReceivedHeader.from("from mail.bedrijf.be (203.0.113.5) by mx.example.com")),
        verzendDatum = Instant.parse("2026-07-07T12:00:00Z"),
        urls = listOf(Url.from("https://example.com")),
        hyperlinks = listOf(Hyperlink(Url.from("https://example.com"), "example.com", "Ga naar example.com"))
    )

    @Test
    fun `when an email is created for beoordeling then it takes over the data of the parsed email`() {
        val email = Email.voorBeoordeling(parsedEmail)

        assertThat(email.fromEmail).isEqualTo(parsedEmail.from)
        assertThat(email.replyToEmail).isEqualTo(parsedEmail.replyTo)
        assertThat(email.returnPath).isNull()
        assertThat(email.displayName).isEqualTo(parsedEmail.displayName)
        assertThat(email.emailMessageId).isEqualTo(parsedEmail.messageId)
        assertThat(email.receivedHeaders).isEqualTo(parsedEmail.receivedHeaders)
        assertThat(email.verzendDatum).isEqualTo(parsedEmail.verzendDatum)
        assertThat(email.urls).isEqualTo(parsedEmail.urls)
        assertThat(email.hyperlinks).isEqualTo(parsedEmail.hyperlinks)
    }

    @Test
    fun `when an email is created for beoordeling then it is not marked as geregistreerd`() {
        val email = Email.voorBeoordeling(parsedEmail)

        assertThat(email.status).isEqualTo(EmailStatus.TerBeoordeling)
    }
}
