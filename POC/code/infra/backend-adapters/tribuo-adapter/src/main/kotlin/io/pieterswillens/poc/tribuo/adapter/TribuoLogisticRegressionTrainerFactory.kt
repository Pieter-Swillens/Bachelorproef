package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfigProperties
import org.tribuo.classification.liblinear.LibLinearClassificationTrainer
import org.tribuo.classification.liblinear.LinearClassificationType

class TribuoLogisticRegressionTrainerFactory(val tribuoConfigProperties: TribuoConfigProperties) {
    fun createForCost(cost: Double) = LibLinearClassificationTrainer(
        LinearClassificationType(LinearClassificationType.LinearType.L1R_LR),
        cost,
        tribuoConfigProperties.maxIterations,
        tribuoConfigProperties.terminationCriterion
    )
}