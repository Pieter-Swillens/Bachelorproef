package io.pieterswillens.poc.acceptance.tests

import io.pieterswillens.poc.api.CreeerDataset
import io.pieterswillens.poc.api.EvalueerRisicomodel
import io.pieterswillens.poc.api.RegistreerEmail
import io.pieterswillens.poc.api.TrainRisicomodel
import io.pieterswillens.poc.domain.dataset.DatasetRepository
import io.pieterswillens.poc.domain.dataset.SampleRepository
import io.pieterswillens.poc.domain.email.EmailRepository
import io.pieterswillens.poc.domain.risicomodel.RisicomodelRepository

interface ApplicationContext {
    val emailRepository: EmailRepository
    val sampleRepository: SampleRepository
    val datasetRepository: DatasetRepository
    val risicomodelRepository: RisicomodelRepository

    val registreerEmail: RegistreerEmail
    val creeerDataset: CreeerDataset
    val trainRisicomodel: TrainRisicomodel
    val evalueerRisicomodel: EvalueerRisicomodel
}