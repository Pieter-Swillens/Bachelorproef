package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.detectiekenmerken.metEenheid

object MaximaleUrlLengte : Detectiekenmerk {
    override val id = DetectiekenmerkId.C2_MAXIMALE_URL_LENGTE

    override fun evaluate(email: Email): ExtractieResult {
        val maximaleLengte = email.urls.maxOfOrNull { it.value.length } ?: return ExtractieResult.NietBepaalbaar

        return ExtractieResult.Gemeten(
            waarde = maximaleLengte,
            bewijs = "De langste link in de email telt ${maximaleLengte.metEenheid("teken", "tekens")}."
        )
    }
}
