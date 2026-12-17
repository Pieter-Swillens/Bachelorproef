package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.webadres.isIpv4Adres
import io.pieterswillens.poc.vocabulary.Url

object HostIsEenIpAdres : Detectiekenmerk {
    override val id = DetectiekenmerkId.C10_HOST_IS_EEN_IP_ADRES

    private val IPV6_REGEX = Regex("""^\[[0-9a-f:.]*:[0-9a-f:.]*:[0-9a-f:.]*]$""", RegexOption.IGNORE_CASE)

    override fun evaluate(email: Email): ExtractieResult {
        val hosts = email.urls.mapNotNull { it.domeinnaam }
        if (hosts.isEmpty()) return ExtractieResult.NietBepaalbaar

        val ipAdres = hosts.firstOrNull { it.isIpAdres() }
            ?: return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(bewijsVoor(ipAdres))
    }

    private fun Url.Domeinnaam.isIpAdres(): Boolean = value.isIpv6() || isIpv4Adres()

    private fun String.isIpv6(): Boolean = IPV6_REGEX.matches(this)

    private fun bewijsVoor(ipAdres: Url.Domeinnaam): String =
        "Een link in de email verwijst naar een IP-adres (${ipAdres.value}) in plaats van naar de naam van een website."
}
