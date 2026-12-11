package io.pieterswillens.poc.tranco.adapter

import io.pieterswillens.poc.domain.email.ports.MerknaamService
import io.pieterswillens.poc.guava.adapter.GuavaRegistreerbaarDomeinService
import io.pieterswillens.poc.testdoubles.email.MockMerknaamService
import io.pieterswillens.poc.tranco.adapter.config.TrancoConfigProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface MerknaamServiceTest {
    fun service(): MerknaamService
    fun serviceZonderMerken(): MerknaamService

    @Test
    fun `then the service returns exactly the brands it knows`() {
        assertThat(service().bekendeMerken()).containsExactlyInAnyOrderElementsOf(BEKENDE_MERKEN)
    }

    @Test
    fun `then asking again returns the same brands`() {
        val service = service()

        assertThat(service.bekendeMerken()).isEqualTo(service.bekendeMerken())
    }

    @Test
    fun `then no brand is blank`() {
        assertThat(service().bekendeMerken()).noneMatch { it.isBlank() }
    }

    @Test
    fun `then a service without brands returns an empty set`() {
        assertThat(serviceZonderMerken().bekendeMerken()).isEmpty()
    }

    companion object {
        val BEKENDE_MERKEN = setOf("paypal", "amazon", "ebay", "bpost")
    }
}

@DisplayName("Given a MerknaamService backed by a Tranco csv")
class TrancoMerknaamServiceTest : MerknaamServiceTest {
    private val registreerbaarDomeinService = GuavaRegistreerbaarDomeinService()

    override fun service() = TrancoMerknaamService(
        registreerbaarDomeinService,
        TrancoConfigProperties(resource = "/tranco/contract.csv")
    )

    override fun serviceZonderMerken() = TrancoMerknaamService(
        registreerbaarDomeinService,
        TrancoConfigProperties(resource = "/tranco/leeg.csv")
    )
}

@DisplayName("Given a mock MerknaamService")
class MockMerknaamServiceTest : MerknaamServiceTest {
    override fun service() = MockMerknaamService(MerknaamServiceTest.BEKENDE_MERKEN)

    override fun serviceZonderMerken() = MockMerknaamService(emptySet())
}
