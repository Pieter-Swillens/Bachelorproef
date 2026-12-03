package io.pieterswillens.poc.acceptance.tests

import io.pieterswillens.poc.api.*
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
    val beoordeelEmail: BeoordeelEmail
}