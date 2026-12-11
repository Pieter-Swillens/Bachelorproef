package io.pieterswillens.poc.tranco.adapter

import io.pieterswillens.poc.guava.adapter.GuavaRegistreerbaarDomeinService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given a loader that derives brand names from a Tranco csv")
class TrancoMerkenLoaderTest {

    private val registreerbaarDomeinService = GuavaRegistreerbaarDomeinService()

    private fun csv(vararg lijnen: String) = lijnen.joinToString("\n").byteInputStream()

    private fun lader(minimumLengte: Int = 4, uitgeslotenMerken: Set<String> = setOf("mail")) =
        TrancoMerkenLoader(registreerbaarDomeinService, minimumLengte, uitgeslotenMerken)

    private fun merknaam(index: Int) = "merk" + index.toString(26).map { 'a' + it.digitToInt(26) }.joinToString("")

    @Test
    fun `then the brand part of the registreerbaar domein is returned once per brand`() {
        val merken = lader().load(
            csv("1,google.com", "2,facebook.com", "3,google.de", "4,amazon.co.uk", "5,mail.microsoft.com")
        )

        assertThat(merken).containsExactly("google", "facebook", "amazon", "microsoft")
    }

    @Test
    fun `then a header, blank lines, quotes and lines with only a domain are tolerated`() {
        val merken = lader().load(csv("rank,domain", "", "\"1\",\"paypal.com\"", "ebay.com"))

        assertThat(merken).containsExactly("paypal", "ebay")
    }

    @Test
    fun `then names that are too short, contain digits, are excluded or have no valid domain are skipped`() {
        val merken = lader().load(csv("1,x.com", "2,365scores.com", "3,mail.com", "4,localhost", "5,netflix.com"))

        assertThat(merken).containsExactly("netflix")
    }

    @Test
    fun `then the minimum length can be lowered to keep short brands`() {
        val merken = lader(minimumLengte = 3).load(csv("1,bbc.co.uk", "2,x.com"))

        assertThat(merken).containsExactly("bbc")
    }

    @Test
    fun `then hyphenated brands are kept`() {
        val merken = lader().load(csv("1,t-online.de"))

        assertThat(merken).containsExactly("t-online")
    }

    @Test
    fun `then every domain in the list is considered, regardless of its rank`() {
        val aantal = 5_000
        val lijnen = (1..aantal).map { "$it,${merknaam(it)}.com" }.toTypedArray()

        val merken = lader().load(csv(*lijnen))

        assertThat(merken)
            .hasSize(aantal)
            .contains(merknaam(1), merknaam(1_000), merknaam(1_001), merknaam(aantal))
    }

    @Test
    fun `then the order of the list is preserved`() {
        val merken = lader().load(csv("1,netflix.com", "2,paypal.com", "3,google.com"))

        assertThat(merken).containsExactly("netflix", "paypal", "google")
    }

    @Test
    fun `then an empty list yields no brands`() {
        val merken = lader().load(csv())

        assertThat(merken).isEmpty()
    }
}
