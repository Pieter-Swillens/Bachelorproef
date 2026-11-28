package io.pieterswillens.poc.vocabulary.risicomodel

import java.util.*

data class RisicomodelId private constructor(val value: UUID) {
    companion object {
        fun createNew() = RisicomodelId(UUID.randomUUID())
    }
}