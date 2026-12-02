package io.pieterswillens.poc.inmemory.storage.repository

import io.pieterswillens.poc.domain.risicomodel.Risicomodel
import io.pieterswillens.poc.domain.risicomodel.RisicomodelRepository
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId
import kotlin.time.Clock
import kotlin.time.Instant

class InMemoryRisicomodelRepository: RisicomodelRepository {
    private val risicomodellen: MutableMap<RisicomodelId, StorageRisicomodel> = mutableMapOf()

    override fun save(aggregate: Risicomodel) {
        this.risicomodellen[aggregate.risicomodelId] = StorageRisicomodel(aggregate)
    }

    override fun get(id: RisicomodelId): Risicomodel? = this.risicomodellen[id]?.risicomodel

    override fun getLatest(): Risicomodel? = risicomodellen.values
        .maxByOrNull { it.storageTime }
        ?.risicomodel

    private data class StorageRisicomodel(
        val risicomodel: Risicomodel,
        val storageTime: Instant = Clock.System.now()
    )
}
