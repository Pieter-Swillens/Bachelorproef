package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.Repository
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

interface RisicomodelRepository: Repository<RisicomodelId, Risicomodel> {
    fun getLatest(): Risicomodel?
}
