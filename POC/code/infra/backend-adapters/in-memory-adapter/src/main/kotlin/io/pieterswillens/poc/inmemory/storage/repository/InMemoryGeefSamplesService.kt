package io.pieterswillens.poc.inmemory.storage.repository

import io.pieterswillens.poc.domain.dataset.GeefSamplesService
import io.pieterswillens.poc.domain.dataset.SampleRepository

class InMemoryGeefSamplesService(private val repository: SampleRepository) : GeefSamplesService {
    override fun geefSamples() = repository.list()
}
