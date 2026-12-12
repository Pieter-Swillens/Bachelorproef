package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.*
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.GestandardiseerdeTrainingsData
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfigProperties
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.dataset.Seed
import org.tribuo.Model
import org.tribuo.MutableDataset
import org.tribuo.classification.Label
import org.tribuo.classification.LabelFactory
import org.tribuo.classification.evaluation.LabelEvaluation
import org.tribuo.classification.evaluation.LabelEvaluator
import org.tribuo.evaluation.CrossValidation
import org.tribuo.impl.ArrayExample
import org.tribuo.provenance.SimpleDataSourceProvenance
import java.io.ByteArrayOutputStream

class TribuoRisicomodelTrainer(
    private val tribuoConfigProperties: TribuoConfigProperties,
    private val trainerFactory: TribuoLogisticRegressionTrainerFactory
) : RisicomodelTrainer {
    override fun train(trainingsData: Set<GestandardiseerdeTrainingsData>): RisicomodelTrainingResponse {
        val dataset = trainingsData.toTribuoDataset()

        val crossValidationResults = tribuoConfigProperties.costs.map { dataset.crossValidate(it) }
        val costForBestFpr = crossValidationResults.findBestFpr()

        val model = trainerFactory.createForCost(costForBestFpr).train(dataset)

        return RisicomodelTrainingResponse.Ok(
            gewichten = model.phishingGewichten(),
            artefact = model.toArtefact(),
            hyperParameters = HyperParameters(costForBestFpr, crossValidationResults),
        )
    }

    private fun MutableDataset<Label?>.crossValidate(cost: Double): CrossValidatieResult {
        val phishingLabel = Label(PHISHING_LABEL)
        val trainer = trainerFactory.createForCost(cost)

        val crossValidation = CrossValidation(trainer, this, LabelEvaluator(), tribuoConfigProperties.numberOfFolds, Seed.DEFAULT.value.toLong())
        val result = crossValidation.evaluate().map { it.a }

        return CrossValidatieResult(
            cost = cost,
            fprPerFold = result.map { calculateFpr(it, phishingLabel) },
            recallPerFold = result.map { it.recall(phishingLabel) }
        )
    }

    fun calculateFpr(evaluationResult: LabelEvaluation, label: Label): Double {
        val falsePositives = evaluationResult.fp(label)
        val trueNegatives = evaluationResult.tn(label)

        return falsePositives / (falsePositives + trueNegatives)
    }

    private fun List<CrossValidatieResult>.findBestFpr(): Double {
        return this.filter { it.recallPerFold.average() >= tribuoConfigProperties.minimumRecall }
            .minByOrNull { it.fprPerFold.average() }!!
            .cost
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
        "A5_DISPLAYNAME_WIJKT_AF_VAN_ADRES" -> DetectiekenmerkId.A5_DISPLAYNAME_WIJKT_AF_VAN_ADRES
        "A6_MERKNAAM_IN_DISPLAYNAME_NIET_IN_DOMEIN" -> DetectiekenmerkId.A6_MERKNAAM_IN_DISPLAYNAME_NIET_IN_DOMEIN
        "A7_TEKENS_UIT_MEERDERE_ALFABETTEN_IN_FROM_DOMEIN" -> DetectiekenmerkId.A7_TEKENS_UIT_MEERDERE_ALFABETTEN_IN_FROM_DOMEIN
        "A8_FROM_DOMEIN_GEEN_GELDIG_REGISTREERBAAR_DOMEIN" -> DetectiekenmerkId.A8_FROM_DOMEIN_GEEN_GELDIG_REGISTREERBAAR_DOMEIN
        "A9_LENGTE_VAN_FROM_DOMEIN" -> DetectiekenmerkId.A9_LENGTE_VAN_FROM_DOMEIN
        "A10_AANTAL_CIJFERS_IN_FROM_DOMEIN" -> DetectiekenmerkId.A10_AANTAL_CIJFERS_IN_FROM_DOMEIN
        "A11_AANTAL_KOPPELTEKENS_IN_FROM_DOMEIN" -> DetectiekenmerkId.A11_AANTAL_KOPPELTEKENS_IN_FROM_DOMEIN
        "A12_AANTAL_LABELS_IN_FROM_DOMEIN" -> DetectiekenmerkId.A12_AANTAL_LABELS_IN_FROM_DOMEIN
        "B1_MESSAGE_ID_DOMEIN_WIJKT_AF_VAN_FROM_DOMEIN" -> DetectiekenmerkId.B1_MESSAGE_ID_DOMEIN_WIJKT_AF_VAN_FROM_DOMEIN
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
