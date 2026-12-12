package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import java.net.IDN

object AantalKoppeltekensInFromDomein : Detectiekenmerk {
    override val id = DetectiekenmerkId.A11_AANTAL_KOPPELTEKENS_IN_FROM_DOMEIN

    override fun evaluate(email: Email): ExtractieResult {
        val domeinnaam = IDN.toUnicode(email.fromEmail.domeinnaam.value)

        val aantalKoppeltekens = domeinnaam.count { it == '-' }

        return ExtractieResult.Gemeten(
            waarde = aantalKoppeltekens,
            bewijs = "Het domein van de afzender ($domeinnaam) bevat ${aantalKoppeltekens.metEenheid("koppelteken", "koppeltekens")}."
        )
    }
}
