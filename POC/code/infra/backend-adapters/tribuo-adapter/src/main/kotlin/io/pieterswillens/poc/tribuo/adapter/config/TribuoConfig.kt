package io.pieterswillens.poc.tribuo.adapter.config

import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainer
import io.pieterswillens.poc.tribuo.adapter.TribuoRisicomodelTrainer

class TribuoConfig(private val tribuoConfigProperties: TribuoConfigProperties) {

    fun tribuoRisicomodelTrainer(): RisicomodelTrainer {
        return TribuoRisicomodelTrainer(tribuoConfigProperties)
    }
}

data class TribuoConfigProperties(
    val cost: Double = 1.0,
    val maxIterations: Int = 1000,
    val terminationCriterion: Double = 0.01
)
