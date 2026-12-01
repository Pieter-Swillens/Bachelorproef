package io.pieterswillens.poc.inmemory.storage.repository

import io.pieterswillens.poc.domain.dataset.Sample
import io.pieterswillens.poc.domain.dataset.SampleRepository
import io.pieterswillens.poc.vocabulary.EmailId

class InMemorySampleRepository: SampleRepository {
    private val samples: MutableMap<EmailId, Sample> = mutableMapOf()

    override fun save(aggregate: Sample) {
        this.samples[aggregate.emailId] = aggregate
    }

    override fun get(id: EmailId) = this.samples[id]
    override fun list() = samples.values.toSet()
}