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

@DisplayName("Given an extractor to determine the number of labels in the from domain")
class AantalLabelsInFromDomeinTest {

    private val extractor = AantalLabelsInFromDomein

    @ParameterizedTest
    @ArgumentsSource(TestParams::class)
    fun `then extractor should report Gemeten with the number of labels`(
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
                Arguments.of(EmailAdres.from("info@hogent.be"), 2),
                Arguments.of(EmailAdres.from("info@student.hogent.be"), 3),
                Arguments.of(EmailAdres.from("info@mail.student.hogent.be"), 4),
                Arguments.of(EmailAdres.from("info@localhost"), 1),
                Arguments.of(EmailAdres.from("info@яндекс.com"), 2),
                Arguments.of(EmailAdres.from("info@xn--d1acpjx3f.com"), 2),
            )
        }
    }
}