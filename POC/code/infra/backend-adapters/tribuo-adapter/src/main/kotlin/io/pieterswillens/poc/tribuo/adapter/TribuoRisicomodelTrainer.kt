package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.*
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.GestandardiseerdeTrainingsData
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfigProperties
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.dataset.Seed
import org.slf4j.LoggerFactory
import org.tribuo.Model
import org.tribuo.MutableDataset
import org.tribuo.Prediction
import org.tribuo.classification.Label
import org.tribuo.classification.LabelFactory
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
        val (cost, drempelkeuze) = crossValidationResults.findBestKandidaat()
            ?: return geenModelVoldoet(crossValidationResults)

        val model = trainerFactory.createForCost(cost).train(dataset)

        return RisicomodelTrainingResponse.Ok(
            gewichten = model.phishingGewichten(),
            artefact = model.toArtefact(),
            hyperParameters = HyperParameters(cost, crossValidationResults),
            beslissingsdrempel = drempelkeuze.beslissingsdrempel
        )
    }

    private fun MutableDataset<Label?>.crossValidate(cost: Double): CrossValidatieResult {
        val trainer = trainerFactory.createForCost(cost)
        val crossValidation = CrossValidation(trainer, this, LabelEvaluator(), tribuoConfigProperties.numberOfFolds, Seed.DEFAULT.value.toLong())

        val validatiescores = crossValidation.evaluate()
            .flatMap { fold -> fold.a.predictions }
            .map { it.toValidatiescore() }

        return CrossValidatieResult(cost, Beslissingsdrempel.bepaal(validatiescores))
    }

    private fun Prediction<Label>.toValidatiescore() = Validatiescore(
        werkelijkeAard = example.output.label.toEmailAard(),
        risicoscore = phishingRisicoscore()
    )

    private fun List<CrossValidatieResult>.findBestKandidaat(): Kandidaat? =
        mapNotNull { resultaat -> resultaat.drempelkeuze?.let { Kandidaat(resultaat.cost, it) } }
            .filter { it.drempelkeuze.recall >= tribuoConfigProperties.minimumRecall }
            .maxWithOrNull(compareBy<Kandidaat> { it.drempelkeuze.recall }.thenByDescending { it.drempelkeuze.fpr })

    private fun geenModelVoldoet(crossValidationResults: List<CrossValidatieResult>): RisicomodelTrainingResponse {
        LOGGER.warn(
            "Geen enkele cost haalt een recall van minstens ${tribuoConfigProperties.minimumRecall} bij een FPR van hoogstens ${Beslissingsdrempel.MAXIMALE_FPR}: $crossValidationResults"
        )
        return RisicomodelTrainingResponse.GeenModelVoldoetAanPrestatieEisen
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

    private fun String.toEmailAard(): EmailAard {
        return when (this) {
            LEGITIEM_LABEL -> EmailAard.LEGITIEM
            PHISHING_LABEL -> EmailAard.PHISHING
            else -> error("Could not map $this to EmailAard")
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
        "B2_MESSAGE_ID_IS_ONGELDIG_OPGEBOUWD" -> DetectiekenmerkId.B2_MESSAGE_ID_IS_ONGELDIG_OPGEBOUWD
        "B3_MESSAGE_ID_DOMEIN_IS_ONGELDIG" -> DetectiekenmerkId.B3_MESSAGE_ID_DOMEIN_IS_ONGELDIG
        "B4_AANTAL_RECEIVED_HEADERS_NA_OPSCHONING" -> DetectiekenmerkId.B4_AANTAL_RECEIVED_HEADERS_NA_OPSCHONING
        "B5_VERSCHIL_TUSSEN_DATE_EN_OUDSTE_RECEIVED_TIJDSTEMPEL" -> DetectiekenmerkId.B5_VERSCHIL_TUSSEN_DATE_EN_OUDSTE_RECEIVED_TIJDSTEMPEL
        "B6_RECEIVED_TIJDSTEMPELS_ZIJN_NIET_MONOTOON" -> DetectiekenmerkId.B6_RECEIVED_TIJDSTEMPELS_ZIJN_NIET_MONOTOON
        "C1_AANTAL_UNIEKE_URLS" -> DetectiekenmerkId.C1_AANTAL_UNIEKE_URLS
        "C2_MAXIMALE_URL_LENGTE" -> DetectiekenmerkId.C2_MAXIMALE_URL_LENGTE
        "C3_MAXIMAAL_AANTAL_SUBDOMEINEN" -> DetectiekenmerkId.C3_MAXIMAAL_AANTAL_SUBDOMEINEN
        "C4_MAXIMAAL_AANTAL_PUNTEN_IN_HOST" -> DetectiekenmerkId.C4_MAXIMAAL_AANTAL_PUNTEN_IN_HOST
        "C5_MAXIMAAL_AANTAL_KOPPELTEKENS_IN_HOST" -> DetectiekenmerkId.C5_MAXIMAAL_AANTAL_KOPPELTEKENS_IN_HOST
        "C6_APENSTAART_IN_URL" -> DetectiekenmerkId.C6_APENSTAART_IN_URL
        "C7_MAXIMAAL_AANTAL_VERDACHTE_WOORDEN_IN_URL" -> DetectiekenmerkId.C7_MAXIMAAL_AANTAL_VERDACHTE_WOORDEN_IN_URL
        "C8_MERKNAAM_IN_URL_BUITEN_REGISTREERBAAR_DOMEIN" -> DetectiekenmerkId.C8_MERKNAAM_IN_URL_BUITEN_REGISTREERBAAR_DOMEIN
        "C9_REGISTREERBAAR_DOMEIN_ONDER_PRIVATE_SECTIE_VAN_PUBLIC_SUFFIX_LIST" -> DetectiekenmerkId.C9_REGISTREERBAAR_DOMEIN_ONDER_PRIVATE_SECTIE_VAN_PUBLIC_SUFFIX_LIST
        "C10_HOST_IS_EEN_IP_ADRES" -> DetectiekenmerkId.C10_HOST_IS_EEN_IP_ADRES
        "C11_MEERDERE_ALFABETTEN_IN_HOST" -> DetectiekenmerkId.C11_MEERDERE_ALFABETTEN_IN_HOST
        "D1_LINKTEKST_WIJKT_AF_VAN_BESTEMMING" -> DetectiekenmerkId.D1_LINKTEKST_WIJKT_AF_VAN_BESTEMMING
        "D2_GEENCODEERDE_HOST_IN_HREF" -> DetectiekenmerkId.D2_GEENCODEERDE_HOST_IN_HREF
        "D3_TITLE_VERWIJST_NAAR_ANDER_DOMEIN_DAN_HREF" -> DetectiekenmerkId.D3_TITLE_VERWIJST_NAAR_ANDER_DOMEIN_DAN_HREF
        else -> error("Could not map $this to DetectiekenmerkId")
    }

    private fun Model<Label>.toArtefact(): ModelArtefact {
        val serializationStream = ByteArrayOutputStream()
        this.serializeToStream(serializationStream)
        return ModelArtefact(serializationStream.toByteArray())
    }

    private companion object {
        private val LOGGER = LoggerFactory.getLogger(TribuoRisicomodelTrainer::class.java)

        private val labelFactory = LabelFactory()
    }
}

private data class Kandidaat(val cost: Double, val drempelkeuze: Drempelkeuze)
