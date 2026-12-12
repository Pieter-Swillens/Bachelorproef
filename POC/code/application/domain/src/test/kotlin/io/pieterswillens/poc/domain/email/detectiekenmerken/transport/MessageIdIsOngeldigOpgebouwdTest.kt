package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.EmailMessageId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream

@DisplayName("Given an extractor to check whether the Message-ID is incorrectly structured")
class MessageIdIsOngeldigOpgebouwdTest {

    private val extractor = MessageIdIsOngeldigOpgebouwd

    @Nested
    internal inner class `when the Message-ID is correctly structured` {

        @ParameterizedTest
        @ArgumentsSource(GeldigeExamplesTestParams::class)
        fun `then extractor should report NietAfwijkend`(email: Email) {
            val result = extractor.evaluate(email)

            assertThat(result).isEqualTo(ExtractieResult.NietAfwijkend)
        }
    }

    @Nested
    internal inner class `when the Message-ID is incorrectly structured` {

        @ParameterizedTest
        @ArgumentsSource(OngeldigeExamplesTestParams::class)
        fun `then extractor should report Afwijkend`(email: Email) {
            val result = extractor.evaluate(email)

            assertThat(result)
                .isInstanceOf(ExtractieResult.Afwijkend::class.java)
        }
    }

    class GeldigeExamplesTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@hogent.be>")).build())),
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<abc123@example.com>")).build())),
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@mail.hogent.be>")).build())),
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<abc.123@hogent.be>")).build())),
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<abc+123@example.com>")).build())),
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@[127.0.0.1]>")).build()))
            )
        }
    }

    class OngeldigeExamplesTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("123@hogent.be")).build())), // Hoekhaken ontbreken
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("123@hogent.be>")).build())), // Openende hoekhaak ontbreekt
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@hogent.be")).build())), // Sluitende hoekhaak ontbreekt
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<>")).build())), // Lege Message-ID
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<@hogent.be>")).build())), // Identificatie ontbreekt
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@>")).build())), // Domein ontbreekt
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123hogent.be>")).build())), // @ ontbreekt
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@@hogent.be>")).build())), // Meerdere @-tekens
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@hogent.be@example.com>")).build())), // Meerdere Message-ID-domeinen
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<12 3@hogent.be>")).build())), // Spatie in identificatie
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@hoge nt.be>")).build())), // Spatie in domein
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123..456@hogent.be>")).build())), // Meerdere opeenvolgende punten in id-left
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<.123@hogent.be>")).build())), // Identificatie begint met een punt
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123.@hogent.be>")).build())), // Identificatie eindigt met een punt
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@hogent..be>")).build())), // Meerdere opeenvolgende punten in domein
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("prefix <123@hogent.be>")).build())) // Extra tekst buiten de hoekhaken
            )
        }
    }

}
