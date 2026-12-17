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
import org.junit.jupiter.params.provider.CsvSource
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
            "https://b%c3%bccher.de:8080/pad",
            "https://xn--pple-43d.com",
            "https://login.XN--80AK6AA92E.com/pad",
            "http://0xCB007105/login",
            "http://0xCB.0x00.0x71.0x05",
            "http://3405803781",
            "http://0313.0.0161.05",
            "http://203.0.113"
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
            "https://100%.example.com",
            "http://203.0.113.5/login",
            "https://[2001:db8::1]/pad",
            "https://bücher.de",
            "https://12345.example.com",
            "https://1.2.3.4.example.com",
            "https://example.com:8080"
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
    fun `then an encoded host in an image map link is afwijkend`() {
        assertThat(evaluateAfbeeldingskaartLinks("https://example.com", "https://%70hishing.com"))
            .isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then an image map link with a plain host is niet afwijkend`() {
        assertThat(evaluateAfbeeldingskaartLinks("https://example.com")).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then an image map link is enough to determine the result`() {
        assertThat(evaluateAfbeeldingskaartLinks("https://example.com")).isNotEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @CsvSource(
        "https://xn--bcher-kva.de, xn--bcher-kva.de, bücher.de",
        "http://0xCB007105/login, 0xCB007105, 203.0.113.5",
        "http://3405803781, 3405803781, 203.0.113.5",
        "http://0313.0.0161.05, 0313.0.0161.05, 203.0.113.5",
        "http://203.0.113, 203.0.113, 203.0.0.113",
        "https://%70aypal.com, %70aypal.com, paypal.com",
        "https://%78n--bcher-kva.de, %78n--bcher-kva.de, bücher.de"
    )
    fun `then the bewijs shows the encoded and the readable host for every form of encoding`(
        bestemming: String,
        geencodeerdeHost: String,
        leesbareHost: String
    ) {
        assertThat(evaluate(bestemming)).isEqualTo(
            ExtractieResult.Afwijkend(
                "Een link in de email verbergt tekens in de naam van de website achter codes: " +
                    "$geencodeerdeHost staat voor $leesbareHost."
            )
        )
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

    private fun evaluateAfbeeldingskaartLinks(vararg bestemmingen: String): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(afbeeldingskaartLinks = bestemmingen.map { Url.from(it) })
            .build()

        return GeencodeerdeHostInHref.evaluate(Email.fromSnapshot(snapshot))
    }
}
