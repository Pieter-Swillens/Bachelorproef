package io.pieterswillens.poc.inmemory.storage.repository

import io.pieterswillens.poc.domain.risicomodel.Risicomodel
import io.pieterswillens.poc.domain.risicomodel.RisicomodelRepository
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

class InMemoryRisicomodelRepository: RisicomodelRepository {
    private val risicomodellen: MutableMap<RisicomodelId, Risicomodel> = mutableMapOf()

    override fun save(aggregate: Risicomodel) {
        this.risicomodellen[aggregate.risicomodelId] = aggregate
    }

    override fun get(id: RisicomodelId): Risicomodel? = this.risicomodellen[id]

}