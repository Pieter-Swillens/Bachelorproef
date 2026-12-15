package io.pieterswillens.poc.suspicious.words.adapter

import io.pieterswillens.poc.suspicious.words.adapter.config.SuspiciousWordsConfigProperties
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given a VerdachteWoordenService that is configured through SuspiciousWordsConfigProperties")
class ReferenceListVerdachteWoordenServiceConfiguratieTest {

    private fun service(config: SuspiciousWordsConfigProperties) = ReferenceListVerdachteWoordenService(config)

    @Test
    fun `then the configured resource is read`() {
        val service = service(SuspiciousWordsConfigProperties(resource = "/suspicious-words/contract.txt"))

        assertThat(service.verdachteWoorden()).containsExactly("login", "secure", "update")
    }

    @Test
    fun `then the list is only read once`() {
        val service = service(SuspiciousWordsConfigProperties(resource = "/suspicious-words/contract.txt"))

        assertThat(service.verdachteWoorden()).isSameAs(service.verdachteWoorden())
    }

    @Test
    fun `then creating the service fails clearly if the list cannot be found`() {
        assertThatThrownBy { service(SuspiciousWordsConfigProperties(resource = "/suspicious-words/bestaat-niet.txt")) }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("/suspicious-words/bestaat-niet.txt")
    }

    @Test
    fun `then the bundled reference list is used by default`() {
        val woorden = ReferenceListVerdachteWoordenService().verdachteWoorden()

        assertThat(woorden)
            .hasSize(27)
            .contains("login", "pay", "app", "wachtwoord", "factuur", "invoice")
            .noneMatch { it.startsWith("#") }
    }
}
