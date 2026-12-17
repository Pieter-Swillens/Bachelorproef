package io.pieterswillens.poc.jakarta.mail.adapter

import io.pieterswillens.poc.domain.email.ports.EmailParsingResult
import io.pieterswillens.poc.domain.email.ports.ParsedEmail
import io.pieterswillens.poc.jakarta.mail.adapter.config.JakartaMailParserConfig
import io.pieterswillens.poc.testdoubles.email.testbuilders.RawEmailTestBuilder
import io.pieterswillens.poc.vocabulary.*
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
            assertThat(it.parsedEmail.copy(receivedHeaders = emptyList(), verzendDatum = null, urls = emptyList(), hyperlinks = emptyList(), afbeeldingskaartLinks = emptyList())).isEqualTo(expectedEmail)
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
            verzendDatum = null,
            urls = emptyList(),
            hyperlinks = emptyList(),
            afbeeldingskaartLinks = emptyList()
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

    @Test
    fun `then the URLs of links, image maps and forms in HTML are parsed`() {
        val urls = parseUrls(
            "text/html; charset=utf-8",
            """
            <a href="https://link.example.com/a?x=1&amp;y=2">klik</a>
            <map><area href="http://area.example.com"></map>
            <form action="https://formulier.example.com/verstuur"></form>
            <a href=" HTTPS://spaties.example.com ">klik</a>
            """
        )

        assertThat(urls).containsExactlyInAnyOrder(
            Url.from("https://link.example.com/a?x=1&y=2"),
            Url.from("http://area.example.com"),
            Url.from("https://formulier.example.com/verstuur"),
            Url.from("HTTPS://spaties.example.com")
        )
    }

    @Test
    fun `then images, stylesheets, link texts and non web links in HTML are ignored`() {
        val urls = parseUrls(
            "text/html; charset=utf-8",
            """
            <link rel="stylesheet" href="https://css.example.com/stijl.css">
            <img src="https://afbeelding.example.com/pixel.png">
            <a href="mailto:iemand@example.com">mail</a>
            <a href="/relatief">relatief</a>
            <a href="https://">leeg</a>
            <p>https://tekst.example.com</p>
            """
        )

        assertThat(urls).isEmpty()
    }

    @Test
    fun `then written URLs in plain text are parsed without surrounding punctuation`() {
        val urls = parseUrls(
            "text/plain; charset=utf-8",
            """
            Ga naar https://a.example.com/pad. Of (http://b.example.com)!
            <https://c.example.com> en https://nl.wikipedia.org/wiki/Phishing_(fraude)
            Niet: www.example.com, ftp://d.example.com of iemand@example.com
            """
        )

        assertThat(urls).containsExactly(
            Url.from("https://a.example.com/pad"),
            Url.from("http://b.example.com"),
            Url.from("https://c.example.com"),
            Url.from("https://nl.wikipedia.org/wiki/Phishing_(fraude)")
        )
    }

    @Test
    fun `then URLs are parsed from nested parts, but not from attachments`() {
        val email = """
            From: afzender@example.com
            Message-Id: <123@example.com>
            Content-Type: multipart/mixed; boundary="buiten"

            --buiten
            Content-Type: multipart/alternative; boundary="binnen"

            --binnen
            Content-Type: text/plain

            https://tekst.example.com
            --binnen
            Content-Type: text/html
            Content-Transfer-Encoding: base64

            PGEgaHJlZj0iaHR0cHM6Ly9odG1sLmV4YW1wbGUuY29tIj5rbGlrPC9hPg==
            --binnen--
            --buiten
            Content-Type: text/plain
            Content-Disposition: attachment; filename="bijlage.txt"

            https://bijlage.example.com
            --buiten--
        """.trimIndent().toByteArray()

        val result = parser.parse(email)

        assertThat(result).isInstanceOfSatisfying(EmailParsingResult.Ok::class.java) {
            assertThat(it.parsedEmail.urls).containsExactly(
                Url.from("https://tekst.example.com"),
                Url.from("https://html.example.com")
            )
        }
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "Content-Type: text/plain; charset=DEFAULT_CHARSET",
            "Content-Transfer-Encoding: onbekend"
        ]
    )
    fun `then URLs are still parsed when the encoding of the text is unknown`(header: String) {
        val email = listOf(
            "From: afzender@example.com",
            "Message-Id: <123@example.com>",
            header,
            "",
            "https://example.com"
        ).joinToString("\r\n").toByteArray()

        val result = parser.parse(email)

        assertThat(result).isInstanceOfSatisfying(EmailParsingResult.Ok::class.java) {
            assertThat(it.parsedEmail.urls).containsExactly(Url.from("https://example.com"))
        }
    }

    @Test
    fun `then the links in HTML are parsed with their destination and visible text`() {
        val hyperlinks = parseHyperlinks(
            "text/html; charset=utf-8",
            """
            <a href="https://link.example.com/a?x=1&amp;y=2" title="Ga naar https://www.example.com">www.example.com</a>
            <a href=" HTTPS://spaties.example.com ">Klik <b>hier</b>
               nu</a>
            <a href="https://afbeelding.example.com"><img src="https://afbeelding.example.com/knop.png"></a>
            <a href="https://leeg.example.com" title="  ">leeg</a>
            """
        )

        assertThat(hyperlinks).containsExactly(
            Hyperlink(Url.from("https://link.example.com/a?x=1&y=2"), "www.example.com", "Ga naar https://www.example.com"),
            Hyperlink(Url.from("HTTPS://spaties.example.com"), "Klik hier nu", null),
            Hyperlink(Url.from("https://afbeelding.example.com"), "", null),
            Hyperlink(Url.from("https://leeg.example.com"), "leeg", null)
        )
    }

    @Test
    fun `then image maps, forms, non web links and written URLs are not parsed as hyperlinks`() {
        val hyperlinks = parseHyperlinks(
            "text/html; charset=utf-8",
            """
            <map><area href="http://area.example.com"></map>
            <form action="https://formulier.example.com/verstuur"></form>
            <a href="mailto:iemand@example.com">mail</a>
            <a href="/relatief">relatief</a>
            <p>https://tekst.example.com</p>
            """
        )

        assertThat(hyperlinks).isEmpty()
    }

    @Test
    fun `then plain text has no hyperlinks`() {
        val hyperlinks = parseHyperlinks("text/plain; charset=utf-8", "Ga naar https://example.com")

        assertThat(hyperlinks).isEmpty()
    }

    @Test
    fun `then hyperlinks are parsed from nested HTML parts, but not from attachments`() {
        val email = """
            From: afzender@example.com
            Message-Id: <123@example.com>
            Content-Type: multipart/mixed; boundary="buiten"

            --buiten
            Content-Type: multipart/alternative; boundary="binnen"

            --binnen
            Content-Type: text/plain

            https://tekst.example.com
            --binnen
            Content-Type: text/html
            Content-Transfer-Encoding: base64

            PGEgaHJlZj0iaHR0cHM6Ly9odG1sLmV4YW1wbGUuY29tIj5rbGlrPC9hPg==
            --binnen--
            --buiten
            Content-Type: text/html
            Content-Disposition: attachment; filename="bijlage.html"

            <a href="https://bijlage.example.com">bijlage</a>
            --buiten--
        """.trimIndent().toByteArray()

        val result = parser.parse(email)

        assertThat(result).isInstanceOfSatisfying(EmailParsingResult.Ok::class.java) {
            assertThat(it.parsedEmail.hyperlinks).containsExactly(Hyperlink(Url.from("https://html.example.com"), "klik", null))
        }
    }

    @Test
    fun `then the links of image maps in HTML are parsed`() {
        val afbeeldingskaartLinks = parseAfbeeldingskaartLinks(
            "text/html; charset=utf-8",
            """
            <map name="kaart">
                <area href="http://area.example.com/a" alt="a">
                <area href=" https://%70aypal.com " alt="b">
                <area href="mailto:iemand@example.com" alt="c">
                <area href="/relatief" alt="d">
            </map>
            <a href="https://anker.example.com">anker</a>
            <form action="https://formulier.example.com/verstuur"></form>
            """
        )

        assertThat(afbeeldingskaartLinks).containsExactly(
            Url.from("http://area.example.com/a"),
            Url.from("https://%70aypal.com")
        )
    }

    @Test
    fun `then plain text has no image map links`() {
        assertThat(parseAfbeeldingskaartLinks("text/plain; charset=utf-8", "Ga naar https://example.com")).isEmpty()
    }

    private fun parseAfbeeldingskaartLinks(contentType: String, inhoud: String): List<Url> =
        parse(contentType, inhoud).afbeeldingskaartLinks

    private fun parseHyperlinks(contentType: String, inhoud: String): List<Hyperlink> =
        parse(contentType, inhoud).hyperlinks

    private fun parse(contentType: String, inhoud: String): ParsedEmail {
        val email = listOf(
            "From: afzender@example.com",
            "Message-Id: <123@example.com>",
            "Content-Type: $contentType",
            "",
            inhoud.trimIndent()
        ).joinToString("\n").toByteArray()

        return (parser.parse(email) as EmailParsingResult.Ok).parsedEmail
    }

    private fun parseUrls(contentType: String, inhoud: String): List<Url> {
        val email = listOf(
            "From: afzender@example.com",
            "Message-Id: <123@example.com>",
            "Content-Type: $contentType",
            "",
            inhoud.trimIndent()
        ).joinToString("\n").toByteArray()

        return (parser.parse(email) as EmailParsingResult.Ok).parsedEmail.urls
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
                        verzendDatum = null,
                        urls = emptyList(),
                        hyperlinks = emptyList(),
                        afbeeldingskaartLinks = emptyList()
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
                        verzendDatum = null,
                        urls = emptyList(),
                        hyperlinks = emptyList(),
                        afbeeldingskaartLinks = emptyList()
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
                        verzendDatum = null,
                        urls = emptyList(),
                        hyperlinks = emptyList(),
                        afbeeldingskaartLinks = emptyList()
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
                        verzendDatum = null,
                        urls = emptyList(),
                        hyperlinks = emptyList(),
                        afbeeldingskaartLinks = emptyList()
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

