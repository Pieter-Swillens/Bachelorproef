package io.pieterswillens.poc.suspicious.words.adapter

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given a loader that reads suspicious words from a reference list")
class SuspiciousWordsLoaderTest {

    private fun lijst(vararg lijnen: String) = lijnen.joinToString("\n").byteInputStream()

    private val loader = SuspiciousWordsLoader()

    @Test
    fun `then every word on its own line is returned`() {
        val woorden = loader.load(lijst("login", "secure", "update"))

        assertThat(woorden).containsExactly("login", "secure", "update")
    }

    @Test
    fun `then comments and blank lines are skipped`() {
        val woorden = loader.load(lijst("# titel", "", "login", "   ", "  # ingesprongen commentaar", "secure"))

        assertThat(woorden).containsExactly("login", "secure")
    }

    @Test
    fun `then surrounding whitespace is removed`() {
        val woorden = loader.load(lijst("  login  ", "\tsecure"))

        assertThat(woorden).containsExactly("login", "secure")
    }

    @Test
    fun `then words are lowercased`() {
        val woorden = loader.load(lijst("Login", "SECURE"))

        assertThat(woorden).containsExactly("login", "secure")
    }

    @Test
    fun `then a word that appears more than once is returned once`() {
        val woorden = loader.load(lijst("login", "Login", "secure", "login"))

        assertThat(woorden).containsExactly("login", "secure")
    }

    @Test
    fun `then Windows line endings are tolerated`() {
        val woorden = loader.load("login\r\nsecure\r\n".byteInputStream())

        assertThat(woorden).containsExactly("login", "secure")
    }

    @Test
    fun `then an empty list yields no words`() {
        assertThat(loader.load(lijst())).isEmpty()
    }
}
