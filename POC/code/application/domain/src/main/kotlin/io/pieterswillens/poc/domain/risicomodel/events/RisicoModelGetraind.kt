package io.pieterswillens.poc.domain.risicomodel.events

import io.pieterswillens.poc.domain.Event
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

data class RisicoModelGetraind(val risicoModelId: RisicomodelId): Event