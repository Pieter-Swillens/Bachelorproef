package io.pieterswillens.poc.testdoubles.email.testbuilders

import io.pieterswillens.poc.domain.email.EmailSnapshot
import io.pieterswillens.poc.domain.email.EmailStatus
import io.pieterswillens.poc.vocabulary.*
import kotlin.time.Instant

class EmailSnapshotTestBuilder {

    private var emailId = EmailId.createNew()
    private var fromEmail = EmailAdres.noOps
    private var replyToEmail = EmailAdres.noOps
    private var returnPathEmail = EmailAdres.noOps
    private var emailMessageId = EmailMessageId.random()
    private var displayName = EmailDisplayName.from("Pieter Swillens")
    private var receivedHeaders = emptyList<ReceivedHeader>()
    private var verzendDatum: Instant? = null
    private var urls = emptyList<Url>()
    private var hyperlinks = emptyList<Hyperlink>()
    private var afbeeldingskaartLinks = emptyList<Url>()
    private var status: EmailStatus = EmailStatus.Geregistreerd

    fun with(
        emailId: EmailId? = null,
        fromEmail: EmailAdres? = null,
        replyToEmail: EmailAdres? = null,
        returnPathEmail: EmailAdres? = null,
        emailMessageId: EmailMessageId? = null,
        displayName: EmailDisplayName? = null,
        status: EmailStatus? =  null,
        receivedHeaders: List<ReceivedHeader>? = null,
        verzendDatum: Instant? = null,
        urls: List<Url>? = null,
        hyperlinks: List<Hyperlink>? = null,
        afbeeldingskaartLinks: List<Url>? = null
    ): EmailSnapshotTestBuilder {
        emailId?.let { this.emailId = it }
        fromEmail?.let { this.fromEmail = it }
        replyToEmail?.let { this.replyToEmail = it }
        returnPathEmail?.let { this.returnPathEmail = it }
        emailMessageId?.let { this.emailMessageId = it }
        displayName?.let { this.displayName = it }
        status?.let { this.status = it }
        receivedHeaders?.let { this.receivedHeaders = it }
        verzendDatum?.let { this.verzendDatum = it }
        urls?.let { this.urls = it }
        hyperlinks?.let { this.hyperlinks = it }
        afbeeldingskaartLinks?.let { this.afbeeldingskaartLinks = it }

        return this
    }

    fun build(): EmailSnapshot {
        return EmailSnapshot(
            emailId = emailId,
            fromEmail = fromEmail,
            replyToEmail = replyToEmail,
            returnPathEmail = returnPathEmail,
            emailMessageId = emailMessageId,
            displayName = displayName,
            receivedHeaders = receivedHeaders,
            verzendDatum = verzendDatum,
            urls = urls,
            hyperlinks = hyperlinks,
            afbeeldingskaartLinks = afbeeldingskaartLinks,
            status = status
        )
    }
}