package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.detectiekenmerken.metEenheid
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.DurationUnit

object VerschilTussenDateEnOudsteReceivedTijdstempel : Detectiekenmerk {
    override val id = DetectiekenmerkId.B5_VERSCHIL_TUSSEN_DATE_EN_OUDSTE_RECEIVED_TIJDSTEMPEL

    override fun evaluate(email: Email): ExtractieResult {
        val verzendDatum = email.verzendDatum ?: return ExtractieResult.NietBepaalbaar
        val eersteRegistratie = email.receivedHeaders.mapNotNull { it.tijdstip }.minOrNull() ?: return ExtractieResult.NietBepaalbaar

        val verschil = eersteRegistratie - verzendDatum

        return ExtractieResult.Gemeten(
            waarde = verschil.toDouble(DurationUnit.HOURS),
            bewijs = "De verzenddatum die de afzender opgaf, ${verschil.alsVergelijking()} het moment waarop de email voor het eerst onderweg werd geregistreerd."
        )
    }

    private fun Duration.alsVergelijking(): String {
        if (absoluteValue < 1.minutes) return "komt overeen met"

        val richting = if (isPositive()) "vóór" else "ná"

        return "ligt ${absoluteValue.alsLeesbareDuur()} $richting"
    }

    private fun Duration.alsLeesbareDuur(): String = when {
        this < 1.hours -> inWholeMinutes.toInt().metEenheid("minuut", "minuten")
        this < 2.days -> "$inWholeHours uur"
        else -> "$inWholeDays dagen"
    }
}
