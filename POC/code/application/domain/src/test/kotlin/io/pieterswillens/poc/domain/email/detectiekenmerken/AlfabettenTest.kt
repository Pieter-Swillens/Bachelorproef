package io.pieterswillens.poc.domain.email.detectiekenmerken

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.lang.Character.UnicodeScript
import java.util.stream.Stream

@DisplayName("Given a domain name, the alfabetten it uses can be determined")
class AlfabettenTest {

    @ParameterizedTest
    @ArgumentsSource(DomainNames::class)
    fun `then the alfabetten are the scripts of its letters`(domeinnaam: String, verwachteAlfabetten: Set<UnicodeScript>) {
        assertThat(domeinnaam.alfabetten()).isEqualTo(verwachteAlfabetten)
    }

    @ParameterizedTest
    @ArgumentsSource(ReadableNames::class)
    fun `then an alfabet has a readable name`(alfabet: UnicodeScript, leesbareNaam: String) {
        assertThat(alfabet.leesbareNaam()).isEqualTo(leesbareNaam)
    }

    class DomainNames : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("student.hogent.be", setOf(UnicodeScript.LATIN)),
            Arguments.of("mijn-bank24.be", setOf(UnicodeScript.LATIN)),
            Arguments.of("xn--80a1acny.xn--p1ai", setOf(UnicodeScript.CYRILLIC)),
            Arguments.of("p\u0430ypal.com", setOf(UnicodeScript.LATIN, UnicodeScript.CYRILLIC)),
            Arguments.of("xn--pypal-4ve.com", setOf(UnicodeScript.LATIN, UnicodeScript.CYRILLIC)),
            Arguments.of("203.0.113.5", emptySet<UnicodeScript>())
        )
    }

    class ReadableNames : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(UnicodeScript.LATIN, "Latin"),
            Arguments.of(UnicodeScript.CYRILLIC, "Cyrillic")
        )
    }
}
