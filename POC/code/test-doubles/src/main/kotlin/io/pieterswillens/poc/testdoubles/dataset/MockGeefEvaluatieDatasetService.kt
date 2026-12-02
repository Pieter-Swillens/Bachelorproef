package io.pieterswillens.poc.testdoubles.dataset

import io.pieterswillens.poc.domain.dataset.DatasetRepository
import io.pieterswillens.poc.domain.dataset.Sample
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.risicomodel.EvaluatieData
import io.pieterswillens.poc.domain.risicomodel.GeefEvaluatieDatasetResponse
import io.pieterswillens.poc.domain.risicomodel.GeefEvaluatieDatasetService

class MockGeefEvaluatieDatasetService(
    private val datasetRepository: DatasetRepository,
): GeefEvaluatieDatasetService {
    var detectiekenmerkenNogNietBerekend = false
    var kenmerkenprofiel: Map<DetectiekenmerkId, ExtractieResult> = DetectiekenmerkId.entries.associateWith { ExtractieResult.NietAfwijkend }

    override fun geefEvaluatieSet(): GeefEvaluatieDatasetResponse {
        val dataset = datasetRepository.getLatest()

        if (detectiekenmerkenNogNietBerekend) {
            return GeefEvaluatieDatasetResponse.DetectiekenmerkenNogNietBerekend
        }

        return if (dataset == null) {
            GeefEvaluatieDatasetResponse.DatasetNotFound
        } else {
            GeefEvaluatieDatasetResponse.Ok(dataset.evaluatieSet.map { it.toEvaluatieData() }.toSet())
        }
    }

    private fun Sample.toEvaluatieData() = EvaluatieData(
        emailId = emailId,
        bestandsnaam = bestandsnaam,
        emailAard = aard,
        kenmerkenprofiel = kenmerkenprofiel
    )
}
