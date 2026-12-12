package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import java.net.IDN

object AantalCijfersInFromDomein : Detectiekenmerk {
    override val id = DetectiekenmerkId.A10_AANTAL_CIJFERS_IN_FROM_DOMEIN

    override fun evaluate(email: Email): ExtractieResult {
        val domeinnaam = IDN.toUnicode(email.fromEmail.domeinnaam.value)

        return ExtractieResult.Gemeten(domeinnaam.count { it.isDigit() })
    }
}