package io.pieterswillens.poc.inmemory.storage.service

import io.pieterswillens.poc.domain.dataset.DatasetRepository
import io.pieterswillens.poc.domain.email.EmailStatus
import io.pieterswillens.poc.domain.risicomodel.GeefTrainingsDatasetResponse
import io.pieterswillens.poc.domain.risicomodel.GeefTrainingsDatasetService
import io.pieterswillens.poc.domain.risicomodel.TrainingsData
import io.pieterswillens.poc.inmemory.storage.repository.InMemoryEmailRepository

class InMemoryGeefTrainingsDatasetService(
    private val datasetRepository: DatasetRepository,
    private val emailRepository: InMemoryEmailRepository
) : GeefTrainingsDatasetService {
    override fun geefTrainingsSet(): GeefTrainingsDatasetResponse {
        val dataset = datasetRepository.getLatest() ?: return GeefTrainingsDatasetResponse.DatasetNotFound

        val trainingsData = dataset.trainingSet.map { sample ->
            val status = emailRepository.get(sample.emailId)?.status
            if (status !is EmailStatus.DetectiekenmerkenBerekend) {
                return GeefTrainingsDatasetResponse.DetectiekenmerkenNogNietBerekend
            }

            TrainingsData(
                emailId = sample.emailId,
                emailAard = sample.aard,
                kenmerkenprofiel = status.kenmerkenprofiel
            )
        }.toSet()

        return GeefTrainingsDatasetResponse.Ok(trainingsData)
    }

}