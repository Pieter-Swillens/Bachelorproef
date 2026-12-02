package io.pieterswillens.poc.testdoubles.risicomodel

import io.pieterswillens.poc.domain.risicomodel.Risicomodel
import io.pieterswillens.poc.domain.risicomodel.RisicomodelRepository
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

class MockRisicomodelRepository: RisicomodelRepository {
    val storedItems = mutableMapOf<RisicomodelId, Risicomodel>()

    override fun save(aggregate: Risicomodel) {
        storedItems[aggregate.risicomodelId] = aggregate
    }

    override fun get(id: RisicomodelId): Risicomodel? {
        return storedItems[id]
    }

    override fun getLatest(): Risicomodel? {
        return storedItems.values.lastOrNull()
    }

    fun clear() {
        this.storedItems.clear()
    }

}