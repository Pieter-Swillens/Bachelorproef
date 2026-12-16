package io.pieterswillens.poc.domain.email.detectiekenmerken.html

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.Hyperlink
import io.pieterswillens.poc.vocabulary.Url
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("Given an extractor to determine whether the host in a href is encoded")
class GeencodeerdeHostInHrefTest {

    @Test
    fun `then the extractor identifies itself as D2`() {
        assertThat(GeencodeerdeHostInHref.id).isEqualTo(DetectiekenmerkId.D2_GEENCODEERDE_HOST_IN_HREF)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "https://%70aypal.com",
            "https://paypal%2Ecom/login",
            "https://%70%61%79%70%61%6C.com",
            "https://paypal.com@%70hishing.com",
            "https://b%c3%bccher.de:8080/pad"
        ]
    )
    fun `then an encoded host is afwijkend`(bestemming: String) {
        assertThat(evaluate(bestemming)).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "https://paypal.com",
            "https://paypal.com/a%20b",
            "https://paypal.com?doel=%70",
            "https://paypal.com#%70",
            "https://%70aypal@paypal.com",
            "https://xn--bcher-kva.de",
            "https://100%.example.com"
        ]
    )
    fun `then a host without encoded characters is niet afwijkend`(bestemming: String) {
        assertThat(evaluate(bestemming)).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then one encoded host is enough to be afwijkend`() {
        assertThat(evaluate("https://example.com", "https://%70hishing.com"))
            .isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then the result cannot be determined without links`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined when no link has a host`() {
        assertThat(evaluate("http://@/pad")).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the bewijs shows the encoded and the decoded host`() {
        assertThat(evaluate("https://b%c3%bccher%2Ede/pad")).isEqualTo(
            ExtractieResult.Afwijkend(
                "Een link in de email verbergt tekens in de naam van de website achter codes: " +
                    "b%c3%bccher%2Ede staat voor bücher.de."
            )
        )
    }

    private fun evaluate(vararg bestemmingen: String): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(hyperlinks = bestemmingen.map { Hyperlink(Url.from(it), "Klik hier", titel = null) })
            .build()

        return GeencodeerdeHostInHref.evaluate(Email.fromSnapshot(snapshot))
    }
}
