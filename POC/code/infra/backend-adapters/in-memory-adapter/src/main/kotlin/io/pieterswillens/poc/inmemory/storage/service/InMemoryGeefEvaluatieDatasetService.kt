package io.pieterswillens.poc.inmemory.storage.service

import io.pieterswillens.poc.domain.dataset.DatasetRepository
import io.pieterswillens.poc.domain.email.EmailRepository
import io.pieterswillens.poc.domain.email.EmailStatus
import io.pieterswillens.poc.domain.risicomodel.EvaluatieData
import io.pieterswillens.poc.domain.risicomodel.GeefEvaluatieDatasetResponse
import io.pieterswillens.poc.domain.risicomodel.GeefEvaluatieDatasetService

class InMemoryGeefEvaluatieDatasetService(
    private val datasetRepository: DatasetRepository,
    private val emailRepository: EmailRepository
) : GeefEvaluatieDatasetService {
    override fun geefEvaluatieSet(): GeefEvaluatieDatasetResponse {
        val dataset = datasetRepository.getLatest() ?: return GeefEvaluatieDatasetResponse.DatasetNotFound

        val evaluatieData = dataset.evaluatieSet.map { sample ->
            val status = emailRepository.get(sample.emailId)?.status
            if (status !is EmailStatus.DetectiekenmerkenBerekend) {
                return GeefEvaluatieDatasetResponse.DetectiekenmerkenNogNietBerekend
            }

            EvaluatieData(
                emailId = sample.emailId,
                bestandsnaam = sample.bestandsnaam,
                emailAard = sample.aard,
                kenmerkenprofiel = status.kenmerkenprofiel
            )
        }.toSet()

        return GeefEvaluatieDatasetResponse.Ok(evaluatieData)
    }
}
