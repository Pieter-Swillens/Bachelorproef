package io.pieterswillens.poc.jakarta.mail.adapter

import io.pieterswillens.poc.vocabulary.Hyperlink
import io.pieterswillens.poc.vocabulary.Url
import jakarta.mail.MessagingException
import jakarta.mail.Multipart
import jakarta.mail.Part
import jakarta.mail.internet.MimeBodyPart
import jakarta.mail.internet.MimeMessage
import org.jsoup.Jsoup
import org.slf4j.LoggerFactory
import java.io.IOException
import java.io.InputStream

object UrlExtractor {

    private val LOGGER = LoggerFactory.getLogger(UrlExtractor::class.java)

    private val WEB_URL_REGEX = Regex("""^https?://[^/?#\s].*""", RegexOption.IGNORE_CASE)
    private val URL_IN_TEKST_REGEX = Regex("""\bhttps?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val REGELEINDE_REGEX = Regex("[\t\r\n]")
    private const val LEESTEKENS = ".,;:!?"
    private val HAAKJES = mapOf(')' to '(', ']' to '[', '}' to '{')

    fun Part.extractUrls(): List<Url> =
        verzamel(uitHtml = { it.urlsUitHtml() }, uitPlatteTekst = { it.urlsUitPlatteTekst() })

    fun Part.extractHyperlinks(): List<Hyperlink> =
        verzamel(uitHtml = { it.hyperlinksUitHtml() }, uitPlatteTekst = { emptyList() })

    fun Part.extractAfbeeldingskaartLinks(): List<Url> =
        verzamel(uitHtml = { it.afbeeldingskaartLinksUitHtml() }, uitPlatteTekst = { emptyList() })

    private fun <T> Part.verzamel(uitHtml: (String) -> List<T>, uitPlatteTekst: (String) -> List<T>): List<T> =
        try {
            when {
                Part.ATTACHMENT.equals(disposition, ignoreCase = true) -> emptyList()
                isMimeType("multipart/*") -> (content as Multipart).delen().flatMap { it.verzamel(uitHtml, uitPlatteTekst) }
                isMimeType("text/html") -> uitHtml(tekst())
                isMimeType("text/plain") -> uitPlatteTekst(tekst())
                else -> emptyList()
            }
        } catch (e: MessagingException) {
            onleesbaarDeel(e)
        } catch (e: IOException) {
            onleesbaarDeel(e)
        }

    private fun <T> onleesbaarDeel(e: Exception): List<T> {
        LOGGER.warn("Failed to read a part of the email: $e")
        return emptyList()
    }

    private fun Multipart.delen(): List<Part> = (0 until count).map { getBodyPart(it) }

    private fun Part.tekst(): String =
        leesOfNull { content as? String }
            ?: leesOfNull { inputStream.alsLatin1() }
            ?: ongedecodeerdeInhoud().alsLatin1()

    private fun <T> leesOfNull(lees: () -> T): T? =
        try {
            lees()
        } catch (_: IOException) {
            null
        } catch (_: MessagingException) {
            null
        }

    private fun Part.ongedecodeerdeInhoud(): InputStream = when (this) {
        is MimeMessage -> rawInputStream
        is MimeBodyPart -> rawInputStream
        else -> inputStream
    }

    private fun InputStream.alsLatin1(): String = use { it.readBytes().toString(Charsets.ISO_8859_1) }

    private fun String.urlsUitHtml(): List<Url> =
        Jsoup.parse(this)
            .select("a[href], area[href], form[action]")
            .map { element -> element.attr(if (element.normalName() == "form") "action" else "href") }
            .map { it.zonderRegeleindeEnSpaties() }
            .alsWebUrls()

    private fun String.hyperlinksUitHtml(): List<Hyperlink> =
        Jsoup.parse(this)
            .select("a[href]")
            .mapNotNull { link ->
                link.attr("href").zonderRegeleindeEnSpaties().alsWebUrl()?.let {
                    Hyperlink(it, link.text(), link.attr("title").takeIf { titel -> titel.isNotBlank() })
                }
            }

    private fun String.afbeeldingskaartLinksUitHtml(): List<Url> =
        Jsoup.parse(this)
            .select("area[href]")
            .map { it.attr("href").zonderRegeleindeEnSpaties() }
            .alsWebUrls()

    private fun String.zonderRegeleindeEnSpaties(): String = replace(REGELEINDE_REGEX, "").trim()

    private fun String.urlsUitPlatteTekst(): List<Url> =
        URL_IN_TEKST_REGEX.findAll(this)
            .map { it.value.zonderOmringendeLeestekens() }
            .toList()
            .alsWebUrls()

    private fun List<String>.alsWebUrls(): List<Url> = mapNotNull { it.alsWebUrl() }

    private fun String.alsWebUrl(): Url? = takeIf { WEB_URL_REGEX.matches(it) }?.let { Url.from(it) }

    private fun String.zonderOmringendeLeestekens(): String {
        var url = this
        while (url.isNotEmpty() && (url.last() in LEESTEKENS || url.eindigtOpOngeopendHaakje())) {
            url = url.dropLast(1)
        }
        return url
    }

    private fun String.eindigtOpOngeopendHaakje(): Boolean {
        val openingshaakje = HAAKJES[last()] ?: return false

        return count { it == last() } > count { it == openingshaakje }
    }
}