package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.testdoubles.email.MockMerknaamService
import io.pieterswillens.poc.testdoubles.email.MockRegistreerbaarDomeinService
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailDisplayName
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream

@DisplayName("Given an extractor to check whether a brand is named in the DisplayName but absent from the sender's domain")
class MerknaamInDisplayNameMaarNietInDomeinTest {

    private val extractor = MerknaamInDisplayNameMaarNietInDomein(
        registreerbaarDomeinService = MockRegistreerbaarDomeinService(),
        merknaamService = MockMerknaamService("PayPal", "Microsoft Teams", "ING", "bpost")
    )

    @Nested
    internal inner class `when the displayname names no known brand, or the brand is part of the domain` {

        @ParameterizedTest
        @ArgumentsSource(NietAfwijkendExamplesTestParams::class)
        fun `then extractor should report NietAfwijkend`(displayName: EmailDisplayName, emailAdres: EmailAdres) {
            val result = extractor.evaluate(anEmail(displayName, emailAdres))

            assertThat(result).isEqualTo(ExtractieResult.NietAfwijkend)
        }

        @Test
        fun `then extractor should not need a valid domain if no brand is named`() {
            val email = anEmail(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("pieter@localhost"))

            assertThat(extractor.evaluate(email)).isEqualTo(ExtractieResult.NietAfwijkend)
        }
    }

    @Nested
    internal inner class `when the displayname names a known brand that is not part of the domain` {

        @ParameterizedTest
        @ArgumentsSource(AfwijkendExamplesTestParams::class)
        fun `then extractor should report Afwijkend`(displayName: EmailDisplayName, emailAdres: EmailAdres) {
            val result = extractor.evaluate(anEmail(displayName, emailAdres))

            assertThat(result).isInstanceOf(ExtractieResult.Afwijkend::class.java)
        }

        @Test
        fun `then extractor should provide evidence for the inconsistency`() {
            val email = anEmail(EmailDisplayName.from("PayPal Support"), EmailAdres.from("service@gmail.com"))

            val result = extractor.evaluate(email)

            assertThat(result).isInstanceOfSatisfying(ExtractieResult.Afwijkend::class.java) {
                assertThat(it.bewijs).isEqualTo("De naam van de afzender (PayPal Support) verwijst naar PayPal, maar dit merk komt niet voor in het domein van het gebruikte email adres: service@gmail.com")
            }
        }

        @Test
        fun `then extractor should name every brand found in the displayname, in order of appearance`() {
            val email = anEmail(EmailDisplayName.from("PayPal via ING"), EmailAdres.from("service@gmail.com"))

            val result = extractor.evaluate(email)

            assertThat(result).isInstanceOfSatisfying(ExtractieResult.Afwijkend::class.java) {
                assertThat(it.bewijs).isEqualTo("De naam van de afzender (PayPal via ING) verwijst naar PayPal, ING, maar dit merk komt niet voor in het domein van het gebruikte email adres: service@gmail.com")
            }
        }
    }

    @Nested
    internal inner class `when the list of known brands is long or loaded by an adapter` {

        private val aantalMerken = 100_000
        private val langeLijst = (1..aantalMerken).map { "merk$it" }.toSet() + "PayPal"
        private val extractorMetLangeLijst = MerknaamInDisplayNameMaarNietInDomein(
            registreerbaarDomeinService = MockRegistreerbaarDomeinService(),
            merknaamService = MockMerknaamService(langeLijst)
        )

        @Test
        fun `then a brand at the very end of the list is still recognised`() {
            val email = anEmail(EmailDisplayName.from("PayPal Support"), EmailAdres.from("service@gmail.com"))

            assertThat(extractorMetLangeLijst.evaluate(email)).isInstanceOf(ExtractieResult.Afwijkend::class.java)
        }

        @Test
        fun `then a brand in the middle of the list is recognised and may be part of the domain`() {
            val afwijkend = anEmail(EmailDisplayName.from("Merk${aantalMerken / 2} Support"), EmailAdres.from("service@gmail.com"))
            val nietAfwijkend = anEmail(EmailDisplayName.from("Merk${aantalMerken / 2} Support"), EmailAdres.from("service@merk${aantalMerken / 2}.com"))

            assertThat(extractorMetLangeLijst.evaluate(afwijkend)).isInstanceOf(ExtractieResult.Afwijkend::class.java)
            assertThat(extractorMetLangeLijst.evaluate(nietAfwijkend)).isEqualTo(ExtractieResult.NietAfwijkend)
        }

        @Test
        fun `then a word that is not in the list is not mistaken for a brand`() {
            val email = anEmail(EmailDisplayName.from("Merk0 Support"), EmailAdres.from("service@gmail.com"))

            assertThat(extractorMetLangeLijst.evaluate(email)).isEqualTo(ExtractieResult.NietAfwijkend)
        }

        @Test
        fun `then the adapter is asked for brands only once, however many e-mails are evaluated`() {
            val merknaamService = MockMerknaamService("PayPal")
            val extractor = MerknaamInDisplayNameMaarNietInDomein(MockRegistreerbaarDomeinService(), merknaamService)

            extractor.evaluate(anEmail(EmailDisplayName.from("PayPal"), EmailAdres.from("service@paypal.com")))
            extractor.evaluate(anEmail(EmailDisplayName.from("PayPal"), EmailAdres.from("service@gmail.com")))
            extractor.evaluate(anEmail(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("pieter@gmail.com")))

            assertThat(merknaamService.timesCalled).isEqualTo(1)
        }
    }

    @Nested
    internal inner class `when necessary data to evaluate condition is missing` {

        @Test
        fun `then extractor should report NietBepaalbaar if no displayname is present`() {
            val email = Email.fromSnapshot(anEmailSnapshot.copy(displayName = null))

            assertThat(extractor.evaluate(email)).isEqualTo(ExtractieResult.NietBepaalbaar)
        }

        @Test
        fun `then extractor should report NietBepaalbaar if a brand is named and the domain is invalid`() {
            val email = anEmail(EmailDisplayName.from("PayPal"), EmailAdres.from("service@localhost"))

            assertThat(extractor.evaluate(email)).isEqualTo(ExtractieResult.NietBepaalbaar)
        }
    }

    private fun anEmail(displayName: EmailDisplayName, emailAdres: EmailAdres) =
        Email.fromSnapshot(anEmailSnapshot.copy(fromEmail = emailAdres, displayName = displayName))

    private val anEmailSnapshot = EmailSnapshotTestBuilder()
        .with(
            fromEmail = EmailAdres.from("pieter.swillens@student.hogent.be"),
            displayName = EmailDisplayName.from("Pieter Swillens")
        )
        .build()

    class NietAfwijkendExamplesTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("pieter.swillens@student.hogent.be")),
                Arguments.of(EmailDisplayName.from("PayPal"), EmailAdres.from("service@paypal.com")),
                Arguments.of(EmailDisplayName.from("PAYPAL Support"), EmailAdres.from("service@paypal.com")),
                Arguments.of(EmailDisplayName.from("PayPal"), EmailAdres.from("service@mail.paypal.com")),
                Arguments.of(EmailDisplayName.from("Pay Pal"), EmailAdres.from("service@paypal.com")),
                Arguments.of(EmailDisplayName.from("ING Bank"), EmailAdres.from("info@ing.be")),
                Arguments.of(EmailDisplayName.from("bpost"), EmailAdres.from("noreply@bpost.be")),
                Arguments.of(EmailDisplayName.from("Microsoft Teams"), EmailAdres.from("noreply@microsoftteams.com")),
                Arguments.of(EmailDisplayName.from("Shipping Support"), EmailAdres.from("info@mail.com")),
                Arguments.of(EmailDisplayName.from("PayPal via ING"), EmailAdres.from("info@ing.be")),
                Arguments.of(EmailDisplayName.from("Pingpong Club"), EmailAdres.from("info@gmail.com")),
            )
        }

    }

    class AfwijkendExamplesTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(EmailDisplayName.from("PayPal"), EmailAdres.from("service@gmail.com")),
                Arguments.of(EmailDisplayName.from("PAYPAL"), EmailAdres.from("service@gmail.com")),
                Arguments.of(EmailDisplayName.from("Pay Pal Support"), EmailAdres.from("service@gmail.com")),
                Arguments.of(EmailDisplayName.from("Microsoft Teams"), EmailAdres.from("noreply@gmail.com")),
                Arguments.of(EmailDisplayName.from("bpost - Uw pakje"), EmailAdres.from("info@mail.com")),
                Arguments.of(EmailDisplayName.from("PayPal"), EmailAdres.from("service@paypal.evil.com")),
                Arguments.of(EmailDisplayName.from("PayPal"), EmailAdres.from("paypal@gmail.com")),
            )
        }

    }
}
