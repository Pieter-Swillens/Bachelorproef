package io.pieterswillens.poc.guava.adapter

import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.testdoubles.email.MockRegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.Url
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream

interface RegistreerbaarDomeinServiceTest {
    fun service(): RegistreerbaarDomeinService

    @ParameterizedTest
    @ArgumentsSource(ValidExamples::class)
    fun `when domainname has parsable registreerbaar domein then the registreerbaar domein Ok is returned containing registreerbaar domein`(input: EmailAdres, expectedRegistreerbaarDomein: String) {
        val response = service().bepaalRegistreerbaarDomein(input.domeinnaam)

        assertThat(response).isInstanceOfSatisfying(BepaalRegistreerbaarDomeinResponse.Ok::class.java) {
            assertThat(it.registreerbaarDomein).isEqualTo(expectedRegistreerbaarDomein)
        }
    }

    @ParameterizedTest
    @ArgumentsSource(InvalidExamples::class)
    fun `when domainname has no parsable registreerbaar domein then Ongelidg is returned`(input: EmailAdres) {
        val response = service().bepaalRegistreerbaarDomein(input.domeinnaam)

        assertThat(response).isEqualTo(BepaalRegistreerbaarDomeinResponse.Ongeldig)
    }

    @ParameterizedTest
    @ArgumentsSource(ValidUrlExamples::class)
    fun `when the domain of a URL has a registreerbaar domein then Ok is returned containing it`(url: String, expectedRegistreerbaarDomein: String) {
        val response = service().bepaalRegistreerbaarDomein(Url.from(url).domeinnaam!!)

        assertThat(response).isEqualTo(BepaalRegistreerbaarDomeinResponse.Ok(expectedRegistreerbaarDomein))
    }

    @ParameterizedTest
    @ArgumentsSource(InvalidUrlExamples::class)
    fun `when the domain of a URL has no registreerbaar domein then Ongeldig is returned`(url: String) {
        val response = service().bepaalRegistreerbaarDomein(Url.from(url).domeinnaam!!)

        assertThat(response).isEqualTo(BepaalRegistreerbaarDomeinResponse.Ongeldig)
    }

    @ParameterizedTest
    @ArgumentsSource(PrivateSectionUrlExamples::class)
    fun `when the domain of a URL is under the private section of the Public Suffix List then true is returned`(url: String) {
        assertThat(service().valtOnderPrivateSectie(Url.from(url).domeinnaam!!)).isTrue()
    }

    @ParameterizedTest
    @ArgumentsSource(OutsidePrivateSectionUrlExamples::class)
    fun `when the domain of a URL is not under the private section of the Public Suffix List then false is returned`(url: String) {
        assertThat(service().valtOnderPrivateSectie(Url.from(url).domeinnaam!!)).isFalse()
    }

    private class PrivateSectionUrlExamples : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of("https://jan.github.io/pad"),
                Arguments.of("https://www.Jan.Blogspot.com"),
                Arguments.of("https://mijn-app.herokuapp.com")
            )
        }
    }

    private class OutsidePrivateSectionUrlExamples : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of("https://email.be"),
                Arguments.of("https://github.com"),
                Arguments.of("https://github.io"),
                Arguments.of("http://203.0.113.5"),
                Arguments.of("http://localhost")
            )
        }
    }

    private class ValidUrlExamples : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of("https://email.be/pad", "email.be"),
                Arguments.of("https://Meerdere.Subdomeinen.EMAIL.be", "email.be")
            )
        }
    }

    private class InvalidUrlExamples : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of("http://localhost"),
                Arguments.of("https://github.io"),
                Arguments.of("http://203.0.113.5"),
                Arguments.of("http://[2001:db8::1]")
            )
        }
    }

    private class ValidExamples : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(EmailAdres.from("test@email.be"), "email.be"),
                Arguments.of(EmailAdres.from("test@EMAIL.be"), "email.be"),
                Arguments.of(EmailAdres.from("test@subdomein.email.be"), "email.be"),
                Arguments.of(EmailAdres.from("test@Subdomein.Email.BE"), "email.be"),
                Arguments.of(EmailAdres.from("test@meerdere.subdomeinen.email.be"), "email.be")
            )
        }
    }

    private class InvalidExamples : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(EmailAdres.from("test@email")),
                Arguments.of(EmailAdres.from("test@email!be"))
            )
        }
    }
}

@DisplayName("Given a guava service to bepaalRegistreerbaarDomein")
class GuavaRegistreerbaarDomeinServiceTest: RegistreerbaarDomeinServiceTest {
    override fun service() = GuavaRegistreerbaarDomeinService()
}

@DisplayName("Given a mock service to bepaalRegistreerbaarDomein")
class MockRegistreerbaarDomeinServiceTest: RegistreerbaarDomeinServiceTest {
    override fun service() = MockRegistreerbaarDomeinService()
}