package io.pieterswillens.poc.main

import io.pieterswillens.poc.acceptance.tests.ApplicationContext
import io.pieterswillens.poc.main.dependencies.Dependencies

class ProductionApplicationContext: ApplicationContext {
    override val emailRepository = Dependencies.emailRepository
    override val sampleRepository = Dependencies.sampleRepository
    override val datasetRepository = Dependencies.datasetRepository
    override val risicomodelRepository = Dependencies.risicomodelRepository

    override val registreerEmail = Dependencies.registreerEmail
    override val creeerDataset = Dependencies.creeerDataset
    override val trainRisicomodel = Dependencies.trainRisicomodel
    override val evalueerRisicomodel = Dependencies.evalueerRisicomodel
    override val beoordeelEmail = Dependencies.beoordeelEmail
}