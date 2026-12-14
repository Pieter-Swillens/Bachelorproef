package io.pieterswillens.poc.jakarta.mail.adapter

import io.pieterswillens.poc.domain.email.ports.EmailParsingResult
import io.pieterswillens.poc.domain.email.ports.ParsedEmail
import io.pieterswillens.poc.jakarta.mail.adapter.config.JakartaMailParserConfig
import io.pieterswillens.poc.testdoubles.email.testbuilders.RawEmailTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailDisplayName
import io.pieterswillens.poc.vocabulary.EmailMessageId
import io.pieterswillens.poc.vocabulary.ReceivedHeader
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.provider.ValueSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream
import kotlin.time.Instant

@DisplayName("Given a Jakarta mail parser")
class JakartaMailParserTest {

    val parser = JakartaMailParser(
        config = JakartaMailParserConfig
    )

    @ParameterizedTest
    @ArgumentsSource(ValidEmailTestParams::class)
    fun `when valid mail provided then the mail is succesfully parsed`(filePath: String, expectedEmail: ParsedEmail) {
        val resource = javaClass.getResource(filePath)!!.readBytes()

        val result = parser.parse(resource)

        assertThat(result).isInstanceOfSatisfying(EmailParsingResult.Ok::class.java) {
            assertThat(it.parsedEmail.copy(receivedHeaders = emptyList(), verzendDatum = null)).isEqualTo(expectedEmail)
        }
    }

    @Test
    fun `when the parser receives an email of which some headers are missing then those missing headers are parsed as null`() {
        val messageId = EmailMessageId.random()
        val expectedEmail = ParsedEmail(
            from = EmailAdres.noOps,
            replyTo = null,
            returnPath = null,
            displayName = null,
            messageId = messageId,
            receivedHeaders = emptyList(),
            verzendDatum = null
        )

        val result = parser.parse(
            RawEmailTestBuilder()
                .with(fromEmail = EmailAdres.noOps, messageId = messageId.value)
                .buildEmpty()
                .content
        )

        assertThat(result).isInstanceOfSatisfying(EmailParsingResult.Ok::class.java) {
            assertThat(it.parsedEmail).isEqualTo(expectedEmail)
        }
    }

    @Test
    fun `then every Received header is parsed unfolded and in the order of the mail`() {
        val email = """
            Received: from relay.example.com (203.0.113.5)
             by mx.example.com; Tue, 7 Jul 2026 13:32:44 +0000
            X-Received: by 2002:a17:906:4787 with SMTP id a640c23a62f3a
            Received: by relay.example.com with SMTP id a640c23a62f3a
            From: afzender@example.com
            Message-Id: <123@example.com>

            Dit is een test email
        """.trimIndent().toByteArray()

        val result = parser.parse(email)

        assertThat(result).isInstanceOfSatisfying(EmailParsingResult.Ok::class.java) {
            assertThat(it.parsedEmail.receivedHeaders).containsExactly(
                ReceivedHeader.from(
                    "from relay.example.com (203.0.113.5) by mx.example.com; Tue, 7 Jul 2026 13:32:44 +0000",
                    Instant.parse("2026-07-07T13:32:44Z")
                ),
                ReceivedHeader.from("by relay.example.com with SMTP id a640c23a62f3a")
            )
        }
    }

    @Test
    fun `then the Date header and the Received timestamps are parsed with their time zone`() {
        val email = """
            Received: from relay.example.com by mx.example.com; Tue, 7 Jul 2026 13:32:44 -0700 (PDT)
            Date: Tue, 7 Jul 2026 14:00:00 +0200
            From: afzender@example.com
            Message-Id: <123@example.com>

            Dit is een test email
        """.trimIndent().toByteArray()

        val result = parser.parse(email)

        assertThat(result).isInstanceOfSatisfying(EmailParsingResult.Ok::class.java) {
            assertThat(it.parsedEmail.verzendDatum).isEqualTo(Instant.parse("2026-07-07T12:00:00Z"))
            assertThat(it.parsedEmail.receivedHeaders.single().tijdstip).isEqualTo(Instant.parse("2026-07-07T20:32:44Z"))
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["geen datum", ""])
    fun `then an unreadable date is left empty without failing the email`(datum: String) {
        val email = """
            Received: from relay.example.com by mx.example.com; $datum
            Received: by mx.example.com with SMTP id 1
            Date: $datum
            From: afzender@example.com
            Message-Id: <123@example.com>

            Dit is een test email
        """.trimIndent().toByteArray()

        val result = parser.parse(email)

        assertThat(result).isInstanceOfSatisfying(EmailParsingResult.Ok::class.java) {
            assertThat(it.parsedEmail.verzendDatum).isNull()
            assertThat(it.parsedEmail.receivedHeaders).extracting<Instant> { header -> header.tijdstip }.containsOnlyNulls()
        }
    }

    @ParameterizedTest
    @ArgumentsSource(InvalidEmailTestParams::class)
    fun `when an invalid mail provided then Mislukt is returned`(filePath: String) {
        val resource = javaClass.getResource(filePath)!!.readBytes()

        val result = parser.parse(resource)

        assertThat(result).isEqualTo(EmailParsingResult.Mislukt)
    }

    class ValidEmailTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(
                    "/mails/valid/eml/eml-same-from-and-reply-to-mail.eml",
                    ParsedEmail(
                        replyTo = null,
                        from = EmailAdres.from("reese.white@dfggameroud222.onmicrosoft.com"),
                        returnPath = EmailAdres.from("reese.white@dfggameroud222.onmicrosoft.com"),
                        displayName = EmailDisplayName.from("Laatste Waarschuwing ⚠️"),
                        messageId = EmailMessageId.from("<CAMuz91Kr6tyUvpP22m95jg4OVCvOkLwCUrZ0VdNQFxPPNp--Ug@mail.gmail.com>"),
                        receivedHeaders = emptyList(),
                        verzendDatum = null
                    )
                ),
                Arguments.of(
                    "/mails/valid/eml/eml-deviating-from-and-to-mail.eml",
                    ParsedEmail(
                        replyTo = EmailAdres.from("reply@2ndal7.com"),
                        from = EmailAdres.from("bowen.mo@up.ac.pa"),
                        returnPath = EmailAdres.from("bowen.mo@up.ac.pa"),
                        displayName = EmailDisplayName.from("TribalForce Secrets"),
                        messageId = EmailMessageId.from("<DM6PR08MB5321007CA5B0E0F01F8755BBB1202@DM6PR08MB5321.namprd08.prod.outlook.com>"),
                        receivedHeaders = emptyList(),
                        verzendDatum = null
                    )
                ),
                Arguments.of(
                    "/mails/valid/txt/txt-same-from-and-reply-to-mail.txt",
                    ParsedEmail(
                        replyTo = null,
                        from = EmailAdres.from("kre@munnari.OZ.AU"),
                        returnPath = EmailAdres.from("exmh-workers-admin@spamassassin.taint.org"),
                        displayName = EmailDisplayName.from("Robert Elz"),
                        messageId = EmailMessageId.from("<13258.1030015585@munnari.OZ.AU>"),
                        receivedHeaders = emptyList(),
                        verzendDatum = null
                    )
                ),
                Arguments.of(
                    "/mails/valid/txt/txt-deviating-from-and-to-mail.txt",
                    ParsedEmail(
                        replyTo = EmailAdres.from("zzzzteana@yahoogroups.com"),
                        from = EmailAdres.from("Stewart.Smith@ee.ed.ac.uk"),
                        returnPath = EmailAdres.from("Stewart.Smith@ee.ed.ac.uk"),
                        displayName = EmailDisplayName.from("Stewart Smith"),
                        messageId = EmailMessageId.from("<3D6C82CB.5040109@ee.ed.ac.uk>"),
                        receivedHeaders = emptyList(),
                        verzendDatum = null
                    )
                )
            )
        }
    }

    class InvalidEmailTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of("/mails/invalid/eml/eml-empty.eml"),
                Arguments.of("/mails/invalid/eml/eml-invalid-email-adress.eml"),
                Arguments.of("/mails/invalid/eml/eml-invalid-headers.eml"),
                Arguments.of("/mails/invalid/eml/eml-random-text.eml"),
                Arguments.of("/mails/invalid/txt/txt-empty.txt"),
                Arguments.of("/mails/invalid/txt/txt-invalid-email-adress.txt"),
                Arguments.of("/mails/invalid/txt/txt-invalid-headers.txt"),
                Arguments.of("/mails/invalid/txt/txt-random-text.txt")
            )
        }
    }
}

