package io.pieterswillens.poc.jakarta.mail.adapter

import io.pieterswillens.poc.domain.email.ports.EmailParser
import io.pieterswillens.poc.domain.email.ports.EmailParsingResult
import io.pieterswillens.poc.domain.email.ports.ParsedEmail
import io.pieterswillens.poc.jakarta.mail.adapter.UrlExtractor.extractAfbeeldingskaartLinks
import io.pieterswillens.poc.jakarta.mail.adapter.UrlExtractor.extractHyperlinks
import io.pieterswillens.poc.jakarta.mail.adapter.UrlExtractor.extractUrls
import io.pieterswillens.poc.jakarta.mail.adapter.config.JakartaMailParserConfig
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailDisplayName
import io.pieterswillens.poc.vocabulary.EmailMessageId
import io.pieterswillens.poc.vocabulary.ReceivedHeader
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MailDateFormat
import jakarta.mail.internet.MimeMessage
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.text.ParseException
import kotlin.time.Instant
import kotlin.time.toKotlinInstant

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

    private fun MimeMessage.toParsedEmail(): ParsedEmail {
        val fromHeader = parseHeader("From")!!
        return ParsedEmail(
            from = fromHeader.toEmailAdress()!!,
            replyTo = parseHeader("Reply-To")?.toEmailAdress(),
            returnPath = parseHeader("Return-Path")?.toEmailAdress(),
            displayName = fromHeader.personal?.let { EmailDisplayName.from(it) },
            messageId = EmailMessageId.from(messageID),
            receivedHeaders = parseReceivedHeaders(),
            verzendDatum = sentDate?.toInstant()?.toKotlinInstant(),
            urls = extractUrls(),
            hyperlinks = extractHyperlinks(),
            afbeeldingskaartLinks = extractAfbeeldingskaartLinks(),
        )
    }

    private fun MimeMessage.parseHeader(header: String): InternetAddress? {
      return getHeader(header, ONLY_FIRST_HEADER)
            ?.let { InternetAddress.parse(it) }
            ?.firstOrNull()
    }

    private fun MimeMessage.parseReceivedHeaders(): List<ReceivedHeader> =
        getHeader("Received")?.map { ReceivedHeader.from(it, parseReceivedTijdstip(it)) }.orEmpty()

    private fun parseReceivedTijdstip(header: String): Instant? {
        val datum = header.substringAfterLast(';', missingDelimiterValue = "").trim()

        return try {
            MailDateFormat().parse(datum)?.toInstant()?.toKotlinInstant()
        } catch (_: ParseException) {
            null
        }
    }

    private fun InternetAddress.toEmailAdress(): EmailAdres? {
        return this.address?.let { EmailAdres.from(it) }
    }

    companion object {
        private val LOGGER = LoggerFactory.getLogger(JakartaMailParser::class.java)

        private val ONLY_FIRST_HEADER = null
    }
}
