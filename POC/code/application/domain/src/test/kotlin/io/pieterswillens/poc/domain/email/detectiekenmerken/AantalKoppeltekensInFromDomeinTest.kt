package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAdres
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream

@DisplayName("Given an extractor to determine the number of hyphens in the from domain")
class AantalKoppeltekensInFromDomeinTest {

    private val extractor = AantalKoppeltekensInFromDomein

    @ParameterizedTest
    @ArgumentsSource(TestParams::class)
    fun `then extractor should report Gemeten with the number of hyphens`(
        fromEmail: EmailAdres,
        expectedWaarde: Int
    ) {
        val email = Email.fromSnapshot(
            EmailSnapshotTestBuilder()
                .with(fromEmail = fromEmail)
                .build()
        )

        val result = extractor.evaluate(email)

        assertThat(result).isEqualTo(ExtractieResult.Gemeten(expectedWaarde))
    }

    class TestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(EmailAdres.from("info@hogent.be"), 0),
                Arguments.of(EmailAdres.from("info@hoge-nt.be"), 1),
                Arguments.of(EmailAdres.from("info@heel-lang-domein.be"), 2),
                Arguments.of(EmailAdres.from("info@a-b-c-d.be"), 3),
                Arguments.of(EmailAdres.from("info@localhost"), 0),
                Arguments.of(EmailAdres.from("info@xn--d1acpjx3f.com"), 0), // яндекс.com
            )
        }
    }
}