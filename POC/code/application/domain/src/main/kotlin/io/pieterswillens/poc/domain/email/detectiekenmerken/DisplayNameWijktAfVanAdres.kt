package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailDisplayName
import java.text.Normalizer

object DisplayNameWijktAfVanAdres: Detectiekenmerk {
    override val id = DetectiekenmerkId.A5_DISPLAYNAME_WIJKT_AF_VAN_ADRES

    override fun evaluate(email: Email): ExtractieResult {
        if (email.displayName == null) return ExtractieResult.NietBepaalbaar

        return if (email.fromEmail.containsDisplayName(email.displayName)) {
            ExtractieResult.NietAfwijkend
        } else {
            ExtractieResult.Afwijkend("De naam van de afzender (${email.displayName.value}) komt niet voor in het gebruikte email adres: ${email.fromEmail.value}")
        }
    }

    private fun EmailAdres.containsDisplayName(
        displayName: EmailDisplayName
    ): Boolean {
        val emailLocalPart = value.substringBefore("@").normalize()

        val nameParts = displayName.value
            .zonderHoofdlettersEnAccenten()
            .split(WORD_SEPARATOR_REGEX)
            .filter { it.length >= MINIMALE_LENGTE_NAAMDEEL }

        return nameParts.any { emailLocalPart.contains(it) }
    }

    private fun String.normalize(): String = zonderHoofdlettersEnAccenten().replace(NON_ALPHANUMERIC_REGEX, "")

    private fun String.zonderHoofdlettersEnAccenten(): String =
        Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(DIACRITISCHE_TEKENS_REGEX, "")
            .lowercase()

    private const val MINIMALE_LENGTE_NAAMDEEL = 2
    private val DIACRITISCHE_TEKENS_REGEX = Regex("\\p{M}+")

    private val WORD_SEPARATOR_REGEX = Regex("[^a-z0-9]+")  // Splits de display name op basis van één of meerdere niet-alfanumerieke tekens.
    private val NON_ALPHANUMERIC_REGEX = Regex("[^a-z0-9]") // Verwijdert alle tekens die geen kleine letter of cijfer zijn.
}
