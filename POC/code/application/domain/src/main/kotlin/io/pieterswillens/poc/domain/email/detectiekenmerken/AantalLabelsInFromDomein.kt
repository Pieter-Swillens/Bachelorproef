package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import java.net.IDN

object AantalLabelsInFromDomein : Detectiekenmerk {
    override val id = DetectiekenmerkId.A12_AANTAL_LABELS_IN_FROM_DOMEIN

    override fun evaluate(email: Email): ExtractieResult {
        val domeinnaam = IDN.toUnicode(email.fromEmail.domeinnaam.value)

        val aantalLabels = domeinnaam.split(".").size

        return ExtractieResult.Gemeten(
            waarde = aantalLabels,
            bewijs = "Het domein van de afzender ($domeinnaam) bestaat uit ${aantalLabels.metEenheid("deel", "delen")}."
        )
    }
}