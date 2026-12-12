package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import java.net.IDN

object LengteVanFromDomein : Detectiekenmerk {
    override val id = DetectiekenmerkId.A9_LENGTE_VAN_FROM_DOMEIN

    override fun evaluate(email: Email): ExtractieResult {
        val domeinnaam = IDN.toUnicode(email.fromEmail.domeinnaam.value)

        val lengte = domeinnaam.codePointCount(0, domeinnaam.length)

        return ExtractieResult.Gemeten(
            waarde = lengte,
            bewijs = "Het domein van de afzender ($domeinnaam) is ${lengte.metEenheid("teken", "tekens")} lang."
        )
    }
}
