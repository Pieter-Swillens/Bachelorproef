package io.pieterswillens.poc.tribuo.adapter.config

import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainer
import io.pieterswillens.poc.domain.risicomodel.RisicoscoreCalculator
import io.pieterswillens.poc.tribuo.adapter.TribuoLogisticRegressionTrainerFactory
import io.pieterswillens.poc.tribuo.adapter.TribuoRisicomodelTrainer
import io.pieterswillens.poc.tribuo.adapter.TribuoRisicoscoreCalculator

class TribuoConfig(private val tribuoConfigProperties: TribuoConfigProperties) {

    fun tribuoRisicomodelTrainer(): RisicomodelTrainer {
        return TribuoRisicomodelTrainer(
            tribuoConfigProperties,
            TribuoLogisticRegressionTrainerFactory(tribuoConfigProperties)
        )
    }

    fun tribuoRisicoscoreCalculator(): RisicoscoreCalculator = TribuoRisicoscoreCalculator()
}

data class TribuoConfigProperties(
    val costs: List<Double> = listOf(0.01, 0.1, 1.0, 10.0, 100.0),
    val numberOfFolds: Int = 5,
    val minimumRecall: Double = 0.8,
    val maxIterations: Int = 1000,
    val terminationCriterion: Double = 0.01
)
