package io.pieterswillens.poc.testdoubles.email

import io.pieterswillens.poc.domain.email.ports.EmailParser
import io.pieterswillens.poc.domain.email.ports.EmailParsingResult
import io.pieterswillens.poc.domain.email.ports.ParsedEmail
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailDisplayName
import io.pieterswillens.poc.vocabulary.EmailMessageId

class StubbedEmailParser : EmailParser {
    private var failOnNext = false

    var usedEmail: ByteArray? = null
        private set

    private var toReturn: () -> ParsedEmail = {
        ParsedEmail(
            replyTo = EmailAdres.noOps,
            from = EmailAdres.noOps,
            returnPath = EmailAdres.noOps,
            displayName = EmailDisplayName.from("Pieter Swillens"),
            messageId = EmailMessageId.random(),
            receivedHeaders = emptyList(),
            verzendDatum = null,
            urls = emptyList(),
            hyperlinks = emptyList(),
            afbeeldingskaartLinks = emptyList()
        )
    }


    override fun parse(email: ByteArray): EmailParsingResult {
        this.usedEmail = email
        return if (failOnNext) {
            EmailParsingResult.Mislukt
        } else {
            EmailParsingResult.Ok(toReturn())
        }
    }

    fun setEmailToReturn(parsedEmail: ParsedEmail) {
        toReturn = { parsedEmail }
    }

    fun failOnNextCall() {
        this.failOnNext = true
    }

}