package io.pieterswillens.poc.tranco.adapter

import io.pieterswillens.poc.guava.adapter.GuavaRegistreerbaarDomeinService
import io.pieterswillens.poc.tranco.adapter.config.TrancoConfigProperties
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given a MerknaamService backed by a Tranco csv that is configured through TrancoConfigProperties")
class TrancoMerknaamServiceConfiguratieTest {

    private val registreerbaarDomeinService = GuavaRegistreerbaarDomeinService()

    private fun service(config: TrancoConfigProperties) = TrancoMerknaamService(registreerbaarDomeinService, config)

    @Test
    fun `then the default configuration skips short names, names with digits and generic words`() {
        val service = service(TrancoConfigProperties(resource = "/tranco/filters.csv"))

        assertThat(service.bekendeMerken()).containsExactly("ebay", "paypal", "support")
    }

    @Test
    fun `then the configured minimum length is applied`() {
        val service = service(TrancoConfigProperties(minimumLengte = 6, resource = "/tranco/filters.csv"))

        assertThat(service.bekendeMerken()).containsExactly("paypal", "support")
    }

    @Test
    fun `then the configured excluded brands replace the default ones`() {
        val service = service(TrancoConfigProperties(uitgeslotenMerken = setOf("Support"), resource = "/tranco/filters.csv"))

        assertThat(service.bekendeMerken()).containsExactly("mail", "ebay", "paypal")
    }

    @Test
    fun `then the csv is only read once`() {
        val service = service(TrancoConfigProperties(resource = "/tranco/contract.csv"))

        assertThat(service.bekendeMerken()).isSameAs(service.bekendeMerken())
    }

    @Test
    fun `then asking for brands fails clearly if the csv cannot be found`() {
        assertThatThrownBy { service(TrancoConfigProperties(resource = "/tranco/bestaat-niet.csv")).bekendeMerken() }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("/tranco/bestaat-niet.csv")
    }

    @Test
    fun `then the bundled Tranco list is used in full, not only its most popular domains`() {
        val merken = TrancoMerknaamService(registreerbaarDomeinService).bekendeMerken()

        assertThat(merken)
            .contains("google", "paypal") // top van de lijst
            .contains("sertomaicecreamfestival") // laatste domein van de lijst
            .hasSizeGreaterThan(100_000)
            .doesNotContain("mail")
    }
}
