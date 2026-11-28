package io.pieterswillens.poc.jakarta.mail.adapter

import io.pieterswillens.poc.domain.email.ports.EmailParser
import io.pieterswillens.poc.domain.email.ports.EmailParsingResult
import io.pieterswillens.poc.domain.email.ports.ParsedEmail
import io.pieterswillens.poc.jakarta.mail.adapter.config.JakartaMailParserConfig
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailMessageId
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream

class JakartaMailParser(private val config: JakartaMailParserConfig): EmailParser {
    override fun parse(email: ByteArray): EmailParsingResult {
        return try {
            val message = MimeMessage(config.session(), ByteArrayInputStream(email))
            EmailParsingResult.Ok(parsedEmail = message.toParsedEmail())
        } catch (e: Exception) {
            LOGGER.error("Failed to parse email: $e")
            EmailParsingResult.Mislukt
        }
    }

    private fun MimeMessage.toParsedEmail() = ParsedEmail(
        from = parseHeaderToEmailAdress("From")!!,
        replyTo = parseHeaderToEmailAdress("Reply-To"),
        returnPath = parseHeaderToEmailAdress("Return-Path"),
        messageId = EmailMessageId.from(messageID)
    )

    private fun MimeMessage.parseHeaderToEmailAdress(header: String): EmailAdres? {
      return getHeader(header, ONLY_FIRST_HEADER)
            ?.let { InternetAddress.parse(it) }
            ?.firstOrNull()
            ?.address
            ?.let { EmailAdres.from(it) }
    }

    companion object {
        private val LOGGER = LoggerFactory.getLogger(JakartaMailParser::class.java)

        private val ONLY_FIRST_HEADER = null
    }
}
