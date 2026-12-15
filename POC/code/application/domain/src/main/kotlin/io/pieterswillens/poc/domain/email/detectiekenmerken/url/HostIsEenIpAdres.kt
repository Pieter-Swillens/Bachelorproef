package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.vocabulary.Url

object HostIsEenIpAdres : Detectiekenmerk {
    override val id = DetectiekenmerkId.C10_HOST_IS_EEN_IP_ADRES

    private val IPV6_REGEX = Regex("""^\[[0-9a-f:.]*:[0-9a-f:.]*:[0-9a-f:.]*]$""", RegexOption.IGNORE_CASE)
    private val HEXADECIMAAL_DEEL_REGEX = Regex("""^0x[0-9a-f]*$""", RegexOption.IGNORE_CASE)
    private val OCTAAL_DEEL_REGEX = Regex("""^0[0-7]+$""")
    private val DECIMAAL_DEEL_REGEX = Regex("""^(0|[1-9][0-9]*)$""")
    private const val MAX_DELEN_IPV4 = 4
    private const val BYTES_IPV4 = 4
    private const val WAARDEN_PER_BYTE = 256L

    override fun evaluate(email: Email): ExtractieResult {
        val hosts = email.urls.mapNotNull { it.domeinnaam }
        if (hosts.isEmpty()) return ExtractieResult.NietBepaalbaar

        val ipAdres = hosts.firstOrNull { it.isIpAdres() }
            ?: return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(bewijsVoor(ipAdres))
    }

    private fun Url.Domeinnaam.isIpAdres(): Boolean = value.isIpv6() || value.isIpv4()

    private fun String.isIpv6(): Boolean = IPV6_REGEX.matches(this)

    private fun String.isIpv4(): Boolean {
        val delen = split('.')
        if (delen.size > MAX_DELEN_IPV4) return false

        val getallen = delen.map { it.alsGetal() ?: return false }
        val bytesInLaatsteDeel = BYTES_IPV4 - (getallen.size - 1)

        return getallen.dropLast(1).all { it < WAARDEN_PER_BYTE } &&
            getallen.last() < WAARDEN_PER_BYTE.pow(bytesInLaatsteDeel)
    }

    private fun String.alsGetal(): Long? = when {
        HEXADECIMAAL_DEEL_REGEX.matches(this) -> substring(2).ifEmpty { "0" }.toLongOrNull(16)
        OCTAAL_DEEL_REGEX.matches(this) -> substring(1).toLongOrNull(8)
        DECIMAAL_DEEL_REGEX.matches(this) -> toLongOrNull()
        else -> null
    }

    private fun Long.pow(exponent: Int): Long = (1..exponent).fold(1L) { resultaat, _ -> resultaat * this }

    private fun bewijsVoor(ipAdres: Url.Domeinnaam): String =
        "Een link in de email verwijst naar een IP-adres (${ipAdres.value}) in plaats van naar de naam van een website."
}
