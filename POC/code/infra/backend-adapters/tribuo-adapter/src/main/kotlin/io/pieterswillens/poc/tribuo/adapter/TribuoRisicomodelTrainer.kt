package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.ModelArtefact
import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainer
import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainingResponse
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.GestandardiseerdeTrainingsData
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfigProperties
import io.pieterswillens.poc.vocabulary.EmailAard
import org.tribuo.Model
import org.tribuo.MutableDataset
import org.tribuo.classification.Label
import org.tribuo.classification.LabelFactory
import org.tribuo.classification.liblinear.LibLinearClassificationTrainer
import org.tribuo.classification.liblinear.LinearClassificationType
import org.tribuo.impl.ArrayExample
import org.tribuo.provenance.SimpleDataSourceProvenance
import java.io.ByteArrayOutputStream

class TribuoRisicomodelTrainer(tribuoConfigProperties: TribuoConfigProperties) : RisicomodelTrainer {
    val trainer = LibLinearClassificationTrainer(
        LinearClassificationType(LinearClassificationType.LinearType.L1R_LR),
        tribuoConfigProperties.cost,
        tribuoConfigProperties.maxIterations,
        tribuoConfigProperties.terminationCriterion
    )

    override fun train(trainingsData: Set<GestandardiseerdeTrainingsData>): RisicomodelTrainingResponse {
        val dataset = trainingsData.toTribuoDataset()
        val model = trainer.train(dataset)

        return RisicomodelTrainingResponse.Ok(model.phishingGewichten(), model.toArtefact())
    }

    private fun Set<GestandardiseerdeTrainingsData>.toTribuoDataset(): MutableDataset<Label?> {
        val dataset = MutableDataset(SimpleDataSourceProvenance("Trainingsdata", labelFactory), labelFactory)
        this.forEach { item ->
            val example = ArrayExample(Label(item.emailAard.toLabel()))
            item.gestandardiseerdKenmerkenprofiel.forEach { example.add(it.key.name, it.value) }
            dataset.add(example)
        }
        return dataset
    }

    private fun EmailAard.toLabel(): String {
        return when (this) {
            EmailAard.LEGITIEM -> LEGITIEM_LABEL
            EmailAard.PHISHING -> PHISHING_LABEL
        }
    }

    private fun Model<Label>.phishingGewichten(): Map<DetectiekenmerkId, Double> {
        return this.getTopFeatures(-1)[PHISHING_LABEL]!!
            .associate { it.a.toDetectieKenmerkId() to it.b }
    }

    private fun String.toDetectieKenmerkId() = when (this) {
        "A1_FROM_WIJKT_AF_VAN_REPLY_TO" -> DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO
        "A2_FROM_WIJKT_AF_VAN_RETURN_PATH" -> DetectiekenmerkId.A2_FROM_WIJKT_AF_VAN_RETURN_PATH
        "A3_REPLY_TO_AF_VAN_RETURN_PATH" -> DetectiekenmerkId.A3_REPLY_TO_AF_VAN_RETURN_PATH
        "A4_AANTAL_VERSCHILLENDE_DOMEINEN" -> DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN
        else -> error("Could not map $this to DetectiekenmerkId")
    }

    private fun Model<Label>.toArtefact(): ModelArtefact {
        val serializationStream = ByteArrayOutputStream()
        this.serializeToStream(serializationStream)
        return ModelArtefact(serializationStream.toByteArray())
    }

    private companion object {
        private const val PHISHING_LABEL = "PHISHING"
        private const val LEGITIEM_LABEL = "LEGITIEM"

        private val labelFactory = LabelFactory()
    }
}
