package io.pieterswillens.poc.suspicious.words.adapter

import io.pieterswillens.poc.domain.email.ports.VerdachteWoordenService
import io.pieterswillens.poc.testdoubles.email.MockVerdachteWoordenService
import io.pieterswillens.poc.suspicious.words.adapter.config.SuspiciousWordsConfigProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface VerdachteWoordenServiceTest {
    fun service(): VerdachteWoordenService
    fun serviceZonderWoorden(): VerdachteWoordenService

    @Test
    fun `then the service returns exactly the words it knows`() {
        assertThat(service().verdachteWoorden()).containsExactlyInAnyOrderElementsOf(VERDACHTE_WOORDEN)
    }

    @Test
    fun `then asking again returns the same words`() {
        val service = service()

        assertThat(service.verdachteWoorden()).isEqualTo(service.verdachteWoorden())
    }

    @Test
    fun `then no word is blank`() {
        assertThat(service().verdachteWoorden()).noneMatch { it.isBlank() }
    }

    @Test
    fun `then a service without words returns an empty set`() {
        assertThat(serviceZonderWoorden().verdachteWoorden()).isEmpty()
    }

    companion object {
        val VERDACHTE_WOORDEN = setOf("login", "secure", "update")
    }
}

@DisplayName("Given a VerdachteWoordenService backed by a reference list")
class ReferenceListVerdachteWoordenServiceTest : VerdachteWoordenServiceTest {
    override fun service() = ReferenceListVerdachteWoordenService(
        SuspiciousWordsConfigProperties(resource = "/suspicious-words/contract.txt")
    )

    override fun serviceZonderWoorden() = ReferenceListVerdachteWoordenService(
        SuspiciousWordsConfigProperties(resource = "/suspicious-words/leeg.txt")
    )
}

@DisplayName("Given a mock VerdachteWoordenService")
class MockVerdachteWoordenServiceTest : VerdachteWoordenServiceTest {
    override fun service() = MockVerdachteWoordenService(VerdachteWoordenServiceTest.VERDACHTE_WOORDEN)

    override fun serviceZonderWoorden() = MockVerdachteWoordenService(emptySet())
}
