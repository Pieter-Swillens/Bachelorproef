package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.ReceivedHeader
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream

@DisplayName("Given an extractor to determine the number of Received headers after cleaning")
class AantalReceivedHeadersNaOpschoningTest {

    private val extractor = AantalReceivedHeadersNaOpschoning

    @Test
    fun `then the extractor identifies itself as B4`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.B4_AANTAL_RECEIVED_HEADERS_NA_OPSCHONING)
    }

    @Test
    fun `then an email without Received headers is measured as zero`() {
        assertThat(meet().waarde).isEqualTo(0)
    }

    @ParameterizedTest
    @ArgumentsSource(Hops::class)
    fun `then a transfer from another server is counted as a hop`(header: String) {
        assertThat(meet(header).waarde).isEqualTo(1)
    }

    @ParameterizedTest
    @ArgumentsSource(GeenHops::class)
    fun `then a header that is no transfer between servers is not counted`(header: String) {
        assertThat(meet(header).waarde).isEqualTo(0)
    }

    @Test
    fun `then identical headers are counted once, regardless of line folding`() {
        val header = "from 1019842893949 named unknown by gmailapi.google.com with HTTPREST; Tue, 7 Jul 2026 13:32:42 -0700"
        val gevouwenHeader = header.replace(" by ", "\r\n\tby ")

        assertThat(meet(header, gevouwenHeader).waarde).isEqualTo(1)
    }

    @Test
    fun `then the bewijs explains the measurement in everyday language`() {
        val result = meet(
            "from a.example.com (203.0.113.5) by b.example.com; Tue, 7 Jul 2026 13:32:42 +0000",
            "from localhost (localhost [127.0.0.1]) by b.example.com; Tue, 7 Jul 2026 13:32:43 +0000"
        )

        assertThat(result.bewijs).isEqualTo("Onderweg naar de ontvanger is de email 1 keer doorgegeven.")
    }

    private fun meet(vararg headers: String): ExtractieResult.Gemeten {
        val email = Email.fromSnapshot(
            EmailSnapshotTestBuilder()
                .with(receivedHeaders = headers.map { ReceivedHeader.from(it) })
                .build()
        )

        return extractor.evaluate(email) as ExtractieResult.Gemeten
    }

    class Hops : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("from mail-ej1-f51.google.com (209.85.218.51) by mx.outlook.com (10.167.242.73) with SMTP"),
            Arguments.of("from BY1P220CA0001.PROD.OUTLOOK.COM (2603:10b6:a03:59d::14) by CH3PR10MB7436.namprd10.prod.outlook.com"),
            Arguments.of("from [66.218.67.196] by n16.grp.scd.yahoo.com with NNFMP"),
            Arguments.of("from ubuntu-s-1vcpu-1gb (137.184.34.4) by BN8NAM11FT066.mail.protection.outlook.com"),
            Arguments.of("FROM mail.example.com (172.32.0.1) by mx.example.com"),
            Arguments.of("from localhost-mail.example.com (203.0.113.5) by mx.example.com"),
            // ook een doorgifte tussen interne servers is een hop in de keten
            Arguments.of("from DM6PR08MB5321.prod.outlook.com ([fe80::4653:add8:6e40:9feb]) by DS1PR08MB10272.prod.outlook.com"),
            Arguments.of("from relay.example.com ([fd12:3456:789a::1]) by mx.example.com"),
            Arguments.of("from int-mx1.example.org (int-mx1.example.org [172.16.52.254]) by listman.redhat.com"),
            Arguments.of("from worker (kmta-send@vmta.klaviyomail.com@10.6.254.211) by mx.example.com"),
            Arguments.of("from desktop ([192.168.1.20]) by mx.example.com"),
            Arguments.of("from host ([169.254.10.1]) by mx.example.com")
        )
    }

    class GeenHops : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            // geen overdracht: er is geen verzendende server
            Arguments.of("by mail-ej1-f51.google.com with SMTP id a640c23a62f3a for <phishing@pot>"),
            Arguments.of("(qmail 46517 invoked from network); 28 Aug 2002 07:59:14 -0000"),
            Arguments.of("(from mail@localhost) by int-mx1.example.org (8.11.6/8.11.6)"),
            Arguments.of("(EGP: mail-8_1_0_1); 28 Aug 2002 07:59:14 -0000"),

            // de email verlaat de machine niet
            Arguments.of("from localhost (localhost [127.0.0.1]) by phobos.labs.netnoteinc.com"),
            Arguments.of("from phobos [127.0.0.1] by localhost with IMAP (fetchmail-5.9.0)"),
            Arguments.of("from listman.example.org (localhost.localdomain [127.0.0.1]) by listman.redhat.com"),
            Arguments.of("from PH0PR10MB5872.namprd10.prod.outlook.com (::1) by MW4PR10MB5749.namprd10.prod.outlook.com"),
            Arguments.of("from client.example.com ([IPv6:::1]) by mx.example.com")
        )
    }
}
