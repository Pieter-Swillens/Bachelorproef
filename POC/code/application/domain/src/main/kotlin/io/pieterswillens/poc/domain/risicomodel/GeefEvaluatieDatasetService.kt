package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.EmailId

fun interface GeefEvaluatieDatasetService {
    fun geefEvaluatieSet(): GeefEvaluatieDatasetResponse
}

sealed interface GeefEvaluatieDatasetResponse {
    data class Ok(val evaluatieData: Set<EvaluatieData>): GeefEvaluatieDatasetResponse
    data object DatasetNotFound : GeefEvaluatieDatasetResponse
    data object DetectiekenmerkenNogNietBerekend : GeefEvaluatieDatasetResponse
}

data class EvaluatieData(
    val emailId: EmailId,
    val bestandsnaam: String,
    val emailAard: EmailAard,
    val kenmerkenprofiel: Map<DetectiekenmerkId, ExtractieResult>
)
