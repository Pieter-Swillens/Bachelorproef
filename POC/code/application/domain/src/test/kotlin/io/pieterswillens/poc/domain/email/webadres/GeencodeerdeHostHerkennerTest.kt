package io.pieterswillens.poc.domain.email.webadres

import io.pieterswillens.poc.vocabulary.Url
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("Given a recognizer of hosts that are written in an unreadable encoding")
class GeencodeerdeHostHerkennerTest {

    @ParameterizedTest
    @CsvSource(
        "%70aypal.com, paypal.com",
        "pay%70al%2Ecom, paypal.com",
        "b%c3%bccher.de, bücher.de",
        "xn--bcher-kva.de, bücher.de",
        "XN--bcher-kva.de, bücher.de",
        "login.xn--mnchen-3ya.de, login.münchen.de",
        "0xCB007105, 203.0.113.5",
        "0xcb.0x0.0x71.0x5, 203.0.113.5",
        "3405803781, 203.0.113.5",
        "0313.0.0161.05, 203.0.113.5",
        "203.0.113, 203.0.0.113",
        "203.1, 203.0.0.1",
        "%32%30%33.0.113.5, 203.0.113.5"
    )
    fun `then an encoded host is translated to its readable form`(host: String, leesbareVorm: String) {
        assertThat(GeencodeerdeHostHerkenner.leesbareVormVan(domeinnaam(host))).isEqualTo(leesbareVorm)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "paypal.com",
            "www.PayPal.com",
            "203.0.113.5",
            "bücher.de",
            "100%.example.com",
            "1.2.3.4.example.com",
            "12345.example.com",
            "[2001:db8::1]",
            "xn.example.com"
        ]
    )
    fun `then a readable host has no encoded form`(host: String) {
        assertThat(GeencodeerdeHostHerkenner.leesbareVormVan(domeinnaam(host))).isNull()
    }

    private fun domeinnaam(host: String) = Url.from("https://$host").domeinnaam!!
}
