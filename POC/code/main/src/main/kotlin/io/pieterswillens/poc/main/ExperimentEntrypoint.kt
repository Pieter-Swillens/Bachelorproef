package io.pieterswillens.poc.main

import io.pieterswillens.poc.api.*
import io.pieterswillens.poc.domain.dataset.Dataset
import io.pieterswillens.poc.domain.email.EmailStatus
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.risicomodel.Beslissingsdrempel
import io.pieterswillens.poc.domain.risicomodel.Risicobeoordeling
import io.pieterswillens.poc.domain.risicomodel.Risicomodel
import io.pieterswillens.poc.domain.risicomodel.evaluatie.UitlegControle
import io.pieterswillens.poc.main.dependencies.Dependencies
import io.pieterswillens.poc.tribuo.adapter.TribuoRisicoscoreCalculator
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfigProperties
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.EmailId
import io.pieterswillens.poc.vocabulary.dataset.DatasetId
import io.pieterswillens.poc.vocabulary.dataset.Seed
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.walk
import kotlin.random.Random
import kotlin.system.exitProcess

/**
 * Voert het volledige experiment uit binnen één JVM-proces, met exact dezelfde use cases als de CLI:
 *
 *   registreer (bulk) -> mkdataset -> train -> evalueer
 *
 * Het verschil met de CLI is dat dit programma
 *  - de labels expliciet uit de opgegeven mappen haalt (de CLI leidt ze af uit "legit"/"phishing" in het pad),
 *  - meer meetgegevens verzamelt (gewichten, cross-validatieresultaten, scores per e-mail, ...),
 *  - alles als JSON wegschrijft, zodat het rapport automatisch kan worden opgesteld.
 *
 * Het wijzigt geen enkele domeinlogica.
 */
fun main(args: Array<String>) {
    val options = ExperimentOptions.parse(args)
    val exitCode = ExperimentRunner(options).run()
    exitProcess(exitCode)
}

private data class ExperimentOptions(
    val legitDir: Path,
    val phishingDir: Path,
    val outputDir: Path,
    val seed: Int,
    val sweepSeeds: List<Int>,
) {
    companion object {
        fun parse(args: Array<String>): ExperimentOptions {
            val values = mutableMapOf<String, String>()
            var i = 0
            while (i < args.size) {
                val key = args[i]
                require(key.startsWith("--") && i + 1 < args.size) { "Ongeldig argument: $key" }
                values[key] = args[i + 1]
                i += 2
            }

            fun required(name: String) = requireNotNull(values[name]) { "Argument $name is verplicht" }

            return ExperimentOptions(
                legitDir = Paths.get(required("--legit-dir")),
                phishingDir = Paths.get(required("--phishing-dir")),
                outputDir = Paths.get(required("--output-dir")),
                seed = values["--seed"]?.toInt() ?: Seed.DEFAULT.value,
                sweepSeeds = values["--sweep-seeds"]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?.map { it.toInt() }
                    ?: emptyList()
            )
        }
    }
}

private class ExperimentRunner(private val options: ExperimentOptions) {

    private val fouten = mutableListOf<Map<String, Any?>>()
    private val resultaat = linkedMapOf<String, Any?>()

    fun run(): Int {
        Files.createDirectories(options.outputDir)
        val start = System.nanoTime()

        resultaat["schemaVersie"] = 1
        resultaat["runner"] = runnerInfo()
        resultaat["configuratie"] = configuratie()

        val geregistreerd = stage("registratie") { registreerAlleEmails() }
        if (geregistreerd != null) {
            resultaat["registratie"] = geregistreerd.samenvatting
            resultaat["kenmerkverdeling"] = kenmerkverdeling()
            hoofdexperiment()
            seedSweep()
        }

        resultaat["fouten"] = fouten
        resultaat["totaleDuurSeconden"] = secondsSince(start)
        Files.writeString(options.outputDir.resolve("resultaat.json"), Json.write(resultaat))

        println("Resultaten weggeschreven naar ${options.outputDir.resolve("resultaat.json")}")
        return if (fouten.isEmpty()) 0 else 3
    }

    // ---------------------------------------------------------------------------------------------
    // Fase 1: inlezen en registreren (hoofdstuk 'Voorbereiding van de data')
    // ---------------------------------------------------------------------------------------------

    private class RegistratieOutput(val samenvatting: Map<String, Any?>)

    @OptIn(ExperimentalPathApi::class)
    private fun bestandenIn(dir: Path): List<Path> {
        require(dir.isDirectory()) { "Map bestaat niet: $dir" }
        // Identiek aan de bulk-import van de CLI: .eml en .txt, gesorteerd op pad.
        return dir.walk().filter { it.extension in ONDERSTEUNDE_EXTENSIES }.sorted().toList()
    }

    private fun registreerAlleEmails(): RegistratieOutput {
        val start = System.nanoTime()
        val perAard = linkedMapOf<String, Map<String, Any?>>()
        val registratieLog = StringBuilder("aard;bestandsnaam;resultaat\n")

        // Vaste volgorde: eerst alle legitieme, dan alle phishingmails. Bij een Message-ID die al
        // geregistreerd is, wint de eerst geregistreerde e-mail.
        for ((aard, dir) in listOf(EmailAard.LEGITIEM to options.legitDir, EmailAard.PHISHING to options.phishingDir)) {
            val bestanden = bestandenIn(dir)
            var nieuw = 0
            var alGeregistreerd = 0
            var mislukt = 0

            bestanden.forEachIndexed { index, bestand ->
                val presenter = RegistreerPresenter()
                Dependencies.registreerEmail.registreerEmail(
                    input = RegistreerEmailInput(
                        bestandsnaam = bestand.fileName.toString(),
                        emailAard = aard,
                        content = Files.readAllBytes(bestand)
                    ),
                    presenter = presenter
                )
                when (presenter.uitkomst) {
                    Uitkomst.NIEUW -> nieuw++
                    Uitkomst.AL_GEREGISTREERD -> alGeregistreerd++
                    Uitkomst.MISLUKT -> mislukt++
                    null -> error("Geen uitkomst voor ${bestand.fileName}")
                }
                registratieLog.append("${aard.name};${bestand.fileName};${presenter.uitkomst!!.name}\n")

                if ((index + 1) % 1000 == 0) {
                    println("  [${aard.name}] ${index + 1}/${bestanden.size} verwerkt")
                }
            }

            perAard[aard.name] = linkedMapOf(
                "gevonden" to bestanden.size,
                "geregistreerd" to nieuw,
                "alGeregistreerd" to alGeregistreerd,
                "mislukt" to mislukt
            )
            println("Registratie ${aard.name}: ${bestanden.size} gevonden, $nieuw geregistreerd, $alGeregistreerd dubbel, $mislukt mislukt")
        }

        Files.writeString(options.outputDir.resolve("registratie.csv"), registratieLog.toString())

        val aantalSamples = Dependencies.sampleRepository.list().size
        val aantalEmails = Dependencies.emailRepository.list().size
        val aantalMetKenmerken = Dependencies.emailRepository.list()
            .count { it.status is EmailStatus.DetectiekenmerkenBerekend }

        return RegistratieOutput(
            linkedMapOf(
                "volgorde" to "legitiem eerst, dan phishing; binnen elke map gesorteerd op pad",
                "perAard" to perAard,
                "emailsInRepository" to aantalEmails,
                "emailsMetBerekendeKenmerken" to aantalMetKenmerken,
                "samples" to aantalSamples,
                "duurSeconden" to secondsSince(start)
            )
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Beschrijvende statistiek van de kenmerken (aanvullend, geen onderdeel van het protocol)
    // ---------------------------------------------------------------------------------------------

    private fun kenmerkverdeling(): Map<String, Any?> {
        val samplesPerId = Dependencies.sampleRepository.list().associateBy { it.emailId }
        val profielen = profielenPerAard(samplesPerId.values.map { it.emailId to it.aard })

        return linkedMapOf(
            "alleEmails" to verdeling(profielen)
        )
    }

    private fun profielenPerAard(emails: List<Pair<EmailId, EmailAard>>): Map<EmailAard, List<Map<DetectiekenmerkId, ExtractieResult>>> =
        emails.groupBy({ it.second }, { Dependencies.emailRepository.get(it.first)!!.profiel() })
            .let { grouped -> EmailAard.entries.associateWith { grouped[it].orEmpty() } }

    private fun verdeling(profielen: Map<EmailAard, List<Map<DetectiekenmerkId, ExtractieResult>>>): Map<String, Any?> =
        DetectiekenmerkId.entries.associate { id ->
            id.name to EmailAard.entries.associate { aard ->
                val resultaten = profielen.getValue(aard).mapNotNull { it[id] }
                val gemeten = resultaten.filterIsInstance<ExtractieResult.Gemeten>()
                aard.name to linkedMapOf(
                    "aantal" to resultaten.size,
                    "afwijkend" to resultaten.count { it is ExtractieResult.Afwijkend },
                    "nietAfwijkend" to resultaten.count { it === ExtractieResult.NietAfwijkend },
                    "gemeten" to gemeten.size,
                    "gemetenGemiddelde" to if (gemeten.isEmpty()) null else gemeten.map { it.waarde.toDouble() }.average(),
                    "nietBepaalbaar" to resultaten.count { it === ExtractieResult.NietBepaalbaar }
                )
            }
        }

    // ---------------------------------------------------------------------------------------------
    // Fase 2-4: dataset, training, evaluatie (hoofdstukken 'Training' en 'Evaluatie')
    // ---------------------------------------------------------------------------------------------

    private fun hoofdexperiment() {
        val seed = Seed(options.seed)
        val uitkomst = voerPipelineUit(seed, volledig = true)
        resultaat["hoofdexperiment"] = uitkomst
    }

    private fun seedSweep() {
        if (options.sweepSeeds.isEmpty()) return
        val rijen = options.sweepSeeds.map { seedWaarde ->
            println("Seed-sweep: seed $seedWaarde")
            voerPipelineUit(Seed(seedWaarde), volledig = false)
        }
        resultaat["seedSweep"] = rijen
    }

    private fun voerPipelineUit(seed: Seed, volledig: Boolean): Map<String, Any?> {
        val uit = linkedMapOf<String, Any?>("seed" to seed.value)

        val datasetId = stage("dataset (seed ${seed.value})") { creeerDataset(seed) }
        if (datasetId == null) {
            uit["status"] = "mislukt"
            return uit
        }
        pauze()
        val dataset = Dependencies.datasetRepository.get(datasetId)!!
        uit["dataset"] = datasetSamenvatting(dataset)

        val modelId = stage("training (seed ${seed.value})") { train() }
        if (modelId == null) {
            uit["status"] = "mislukt"
            return uit
        }
        pauze()
        val model = Dependencies.risicomodelRepository.get(modelId)!!
        uit["model"] = modelSamenvatting(model)

        val evaluatie = stage("evaluatie (seed ${seed.value})") { evalueer(seed) }
        if (evaluatie == null) {
            uit["status"] = "mislukt"
            return uit
        }
        uit["evaluatie"] = evaluatieSamenvatting(evaluatie)

        if (volledig) {
            stage("aanvullende analyse") { aanvullendeAnalyse(dataset, model, seed, uit) }
        }
        uit["status"] = "ok"
        return uit
    }

    private fun creeerDataset(seed: Seed): DatasetId {
        val presenter = object : CreeerDatasetPresenter {
            var id: DatasetId? = null
            var reden: String? = null
            override fun datasetGecreeerd(datasetId: DatasetId, seed: Seed) { id = datasetId }
            override fun datasetCreatieMisluktDoorTeKleineSampleset() { reden = "te kleine sampleset" }
            override fun datasetCreatieMisluktDoorTeWeinigVoorbeeldenVanBepaaldeEmailAard() { reden = "te weinig voorbeelden van een klasse" }
        }
        Dependencies.creeerDataset.creeerDataset(seed, presenter)
        return presenter.id ?: error("Dataset niet gecreëerd: ${presenter.reden}")
    }

    private fun train(): RisicomodelId {
        val presenter = object : TrainRisicomodelPresenter {
            var id: RisicomodelId? = null
            var reden: String? = null
            override fun risicoModelGetraind(risicoModelId: RisicomodelId) { id = risicoModelId }
            override fun nogGeenDatasetAangemaakt() { reden = "geen dataset" }
            override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() { reden = "kenmerken nog niet berekend" }
            override fun geenModelVoldoetAanPrestatieEisen() { reden = "geen enkel model voldoet aan de prestatie-eisen" }
        }
        Dependencies.trainRisicomodel.trainRisicomodel(presenter)
        return presenter.id ?: error("Model niet getraind: ${presenter.reden}")
    }

    private fun evalueer(seed: Seed): EvaluatieResultaat {
        val presenter = object : EvalueerRisicomodelPresenter {
            var resultaat: EvaluatieResultaat? = null
            var reden: String? = null
            override fun risicomodelGeevalueerd(evaluatieResultaat: EvaluatieResultaat) { resultaat = evaluatieResultaat }
            override fun nogGeenRisicomodelGetraind() { reden = "geen model" }
            override fun nogGeenDatasetAangemaakt() { reden = "geen dataset" }
            override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() { reden = "kenmerken nog niet berekend" }
        }
        Dependencies.evalueerRisicomodel.evalueerRisicomodel(seed, presenter)
        return presenter.resultaat ?: error("Model niet geëvalueerd: ${presenter.reden}")
    }

    private fun datasetSamenvatting(dataset: Dataset): Map<String, Any?> {
        fun tel(samples: Set<io.pieterswillens.poc.domain.dataset.Sample>) = EmailAard.entries.associate { aard ->
            aard.name to samples.count { it.aard == aard }
        }
        return linkedMapOf(
            "seed" to dataset.seed.value,
            "trainingSet" to tel(dataset.trainingSet),
            "evaluatieSet" to tel(dataset.evaluatieSet)
        )
    }

    private fun modelSamenvatting(model: Risicomodel): Map<String, Any?> {
        // L1-regularisatie geeft kenmerken met gewicht 0 een afwezige entry; die vullen we expliciet aan.
        val gewichten = DetectiekenmerkId.entries.associate { id -> id.name to (model.detectiekenmerkGewichten[id] ?: 0.0) }
        return linkedMapOf(
            "gebruikteCost" to model.hyperParameters.gebruikteCost,
            "beslissingsdrempel" to model.beslissingsdrempel.value,
            "gewichten" to gewichten,
            "kenmerkenInModel" to model.detectiekenmerkGewichten.filterValues { it != 0.0 }.keys.map { it.name },
            "standaardisatie" to DetectiekenmerkId.entries.associate { id ->
                val parameter = model.standardisatieParameters[id]
                id.name to linkedMapOf("gemiddelde" to parameter?.gemiddelde, "standaardafwijking" to parameter?.standaardafwijking)
            },
            "crossValidatie" to model.hyperParameters.crossValidatieResultaten.map {
                linkedMapOf(
                    "cost" to it.cost,
                    "drempel" to it.drempelkeuze?.beslissingsdrempel?.value,
                    "fpr" to it.drempelkeuze?.fpr,
                    "recall" to it.drempelkeuze?.recall
                )
            }
        )
    }

    private fun evaluatieSamenvatting(evaluatie: EvaluatieResultaat): Map<String, Any?> = linkedMapOf(
        "classificatie" to with(evaluatie.classificatie) {
            linkedMapOf(
                "truePositives" to truePositives,
                "falsePositives" to falsePositives,
                "trueNegatives" to trueNegatives,
                "falseNegatives" to falseNegatives,
                "fpr" to fpr,
                "recall" to recall,
                "precision" to precision,
                "accuracy" to accuracy,
                "f1" to f1
            )
        },
        "uitleg" to with(evaluatie.uitleg) {
            linkedMapOf(
                "steekproefGrootte" to steekproefGrootte,
                "gecontroleerdeBijdragen" to gecontroleerdeBijdragen,
                "voldoetAanUitgangspunten" to voldoetAanUitgangspunten,
                "tekortkomingen" to tekortkomingen.map {
                    linkedMapOf("bestandsnaam" to it.bestandsnaam, "kenmerk" to it.kenmerk, "reden" to it.reden.name)
                }
            )
        }
    )

    // ---------------------------------------------------------------------------------------------
    // Aanvullende analyse op de testset (scores per e-mail, foutenanalyse, voorbeelden van uitleg)
    // ---------------------------------------------------------------------------------------------

    private class Beoordeeld(
        val bestandsnaam: String,
        val aard: EmailAard,
        val beoordeling: Risicobeoordeling,
        val voorspeld: EmailAard,
    )

    private fun aanvullendeAnalyse(dataset: Dataset, model: Risicomodel, seed: Seed, uit: MutableMap<String, Any?>) {
        val calculator = TribuoRisicoscoreCalculator()

        val beoordeeld = dataset.evaluatieSet
            .sortedBy { it.bestandsnaam }
            .map { sample ->
                val profiel = Dependencies.emailRepository.get(sample.emailId)!!.profiel()
                val beoordeling = model.beoordeel(profiel, calculator)
                Beoordeeld(sample.bestandsnaam, sample.aard, beoordeling, model.beslissingsdrempel.voorspelEmailAard(beoordeling.score))
            }

        // 1. scores per e-mail, voor ROC, histogrammen en audit.
        val csv = StringBuilder("bestandsnaam;aard;score;voorspeld\n")
        beoordeeld.forEach {
            csv.append("${it.bestandsnaam};${it.aard.name};${it.beoordeling.score.value};${it.voorspeld.name}\n")
        }
        Files.writeString(options.outputDir.resolve("scores_testset.csv"), csv.toString())

        // 2. onafhankelijke herberekening van de confusionmatrix, ter controle van de officiële evaluatie.
        fun tel(werkelijk: EmailAard, voorspeld: EmailAard) =
            beoordeeld.count { it.aard == werkelijk && it.voorspeld == voorspeld }
        uit["herberekendeConfusionmatrix"] = linkedMapOf(
            "truePositives" to tel(EmailAard.PHISHING, EmailAard.PHISHING),
            "falsePositives" to tel(EmailAard.LEGITIEM, EmailAard.PHISHING),
            "trueNegatives" to tel(EmailAard.LEGITIEM, EmailAard.LEGITIEM),
            "falseNegatives" to tel(EmailAard.PHISHING, EmailAard.LEGITIEM)
        )

        // 3. foutenanalyse: de false positives met hun bijdragende kenmerken.
        val falsePositives = beoordeeld
            .filter { it.aard == EmailAard.LEGITIEM && it.voorspeld == EmailAard.PHISHING }
            .sortedByDescending { it.beoordeling.score.value }
        uit["falsePositives"] = falsePositives.take(MAX_FOUTEN_IN_RAPPORT).map { it.toMap() }

        val falseNegatives = beoordeeld
            .filter { it.aard == EmailAard.PHISHING && it.voorspeld == EmailAard.LEGITIEM }
        uit["falseNegativesAantal"] = falseNegatives.size
        uit["falseNegativesVoorbeelden"] = falseNegatives
            .sortedBy { it.beoordeling.score.value }
            .take(MAX_FOUTEN_IN_RAPPORT)
            .map { it.toMap() }

        // 4. de steekproef voor de uitlegcontrole; zelfde trekking als UitlegControle.trekSteekproef.
        val steekproef = beoordeeld
            .sortedBy { it.bestandsnaam }
            .shuffled(Random(seed.value))
            .take(UitlegControle.MAXIMALE_STEEKPROEF)
        uit["uitlegSteekproef"] = steekproef.map { it.toMap() }
    }

    private fun Beoordeeld.toMap(): Map<String, Any?> = linkedMapOf(
        "bestandsnaam" to bestandsnaam,
        "aard" to aard.name,
        "score" to beoordeling.score.value,
        "bijdragendeKenmerken" to beoordeling.bijdragendeKenmerken.map {
            linkedMapOf(
                "kenmerk" to it.kenmerk.name,
                "bijdrage" to it.bijdrage,
                "resultaat" to it.resultaat.toMap()
            )
        }
    )

    private fun ExtractieResult.toMap(): Map<String, Any?> = when (this) {
        is ExtractieResult.Afwijkend -> linkedMapOf("soort" to "afwijkend", "bewijs" to bewijs)
        is ExtractieResult.Gemeten -> linkedMapOf("soort" to "gemeten", "waarde" to waarde, "bewijs" to bewijs)
        ExtractieResult.NietAfwijkend -> linkedMapOf("soort" to "nietAfwijkend")
        ExtractieResult.NietBepaalbaar -> linkedMapOf("soort" to "nietBepaalbaar")
    }

    // ---------------------------------------------------------------------------------------------
    // Configuratie en omgeving, zoals de JVM ze ziet
    // ---------------------------------------------------------------------------------------------

    /**
     * De trainingsconfiguratie die de applicatie effectief gebruikt, staat in een private veld van [Dependencies].
     * Die lezen we uit via reflectie, zodat het rapport nooit andere waarden vermeldt dan die van de run zelf.
     */
    private fun tribuoConfig(): Pair<TribuoConfigProperties, String> =
        try {
            val veld = Dependencies::class.java.getDeclaredField("tribuoConfigProperties")
            veld.isAccessible = true
            (veld.get(Dependencies) as TribuoConfigProperties) to "Dependencies"
        } catch (e: Exception) {
            TribuoConfigProperties() to "standaardwaarden (uitlezen mislukt: ${e::class.java.simpleName})"
        }

    private fun configuratie(): Map<String, Any?> {
        val (tribuo, tribuoBron) = tribuoConfig()
        return linkedMapOf(
            "seed" to options.seed,
            "defaultSeed" to Seed.DEFAULT.value,
            "sweepSeeds" to options.sweepSeeds,
            "cvSeed" to Seed.DEFAULT.value,
            "trainingsconfiguratieBron" to tribuoBron,
            "kandidaatCosts" to tribuo.costs,
            "aantalFolds" to tribuo.numberOfFolds,
            "minimumRecall" to tribuo.minimumRecall,
            "maximaleIteraties" to tribuo.maxIterations,
            "stopcriterium" to tribuo.terminationCriterion,
            "maximaleFprBijDrempelbepaling" to Beslissingsdrempel.MAXIMALE_FPR,
            "uitlegSteekproef" to UitlegControle.MAXIMALE_STEEKPROEF,
            "geimplementeerdeKenmerken" to DetectiekenmerkId.entries.map { it.name },
            "legitDir" to options.legitDir.toString(),
            "phishingDir" to options.phishingDir.toString()
        )
    }

    private fun runnerInfo(): Map<String, Any?> {
        fun prop(naam: String) = System.getProperty(naam)
        val runtime = Runtime.getRuntime()
        return linkedMapOf(
            "javaVersion" to prop("java.version"),
            "javaVendor" to prop("java.vendor"),
            "javaRuntimeName" to prop("java.runtime.name"),
            "javaRuntimeVersion" to prop("java.runtime.version"),
            "javaVmName" to prop("java.vm.name"),
            "javaVmVersion" to prop("java.vm.version"),
            "javaVmVendor" to prop("java.vm.vendor"),
            "javaSpecificationVersion" to prop("java.specification.version"),
            "javaHome" to prop("java.home"),
            "kotlinVersie" to KotlinVersion.CURRENT.toString(),
            "osNaam" to prop("os.name"),
            "osVersie" to prop("os.version"),
            "osArchitectuur" to prop("os.arch"),
            "fileEncoding" to prop("file.encoding"),
            "nativeEncoding" to prop("native.encoding"),
            "taal" to prop("user.language"),
            "land" to prop("user.country"),
            "tijdzone" to java.util.TimeZone.getDefault().id,
            "beschikbareProcessors" to runtime.availableProcessors(),
            "maximaalGeheugenMiB" to runtime.maxMemory() / (1024 * 1024),
            "starttijdUtc" to java.time.Instant.now().toString()
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Hulpfuncties
    // ---------------------------------------------------------------------------------------------

    private fun io.pieterswillens.poc.domain.email.Email.profiel(): Map<DetectiekenmerkId, ExtractieResult> {
        val status = this.status
        check(status is EmailStatus.DetectiekenmerkenBerekend) { "Kenmerken niet berekend voor $emailId" }
        return status.kenmerkenprofiel
    }

    private fun <T> stage(naam: String, blok: () -> T): T? =
        try {
            blok()
        } catch (e: Throwable) {
            System.err.println("FOUT in stap '$naam': ${e::class.java.simpleName}: ${e.message}")
            e.printStackTrace()
            fouten += linkedMapOf<String, Any?>(
                "stap" to naam,
                "type" to e::class.java.name,
                "bericht" to e.message
            )
            null
        }

    /** De in-memory repositories bepalen 'de laatste' op basis van een tijdstempel; zo vermijden we gelijke tijdstempels. */
    private fun pauze() = Thread.sleep(5)

    private fun secondsSince(startNanos: Long) = (System.nanoTime() - startNanos) / 1_000_000_000.0

    private enum class Uitkomst { NIEUW, AL_GEREGISTREERD, MISLUKT }

    private class RegistreerPresenter : RegistreerEmailPresenter {
        var uitkomst: Uitkomst? = null
        override fun emailRegistered(emailId: EmailId) { uitkomst = Uitkomst.NIEUW }
        override fun emailRegistrationFailed() { uitkomst = Uitkomst.MISLUKT }
        override fun emailAlreadyRegistered(emailId: EmailId) { uitkomst = Uitkomst.AL_GEREGISTREERD }
    }

    private companion object {
        val ONDERSTEUNDE_EXTENSIES = listOf("eml", "txt")
        const val MAX_FOUTEN_IN_RAPPORT = 25
    }
}

/** Minimale JSON-schrijver, zodat de runner geen extra dependency nodig heeft. */
private object Json {
    fun write(value: Any?): String = StringBuilder().also { append(it, value) }.toString()

    private fun append(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is String -> appendString(sb, value)
            is Boolean -> sb.append(value.toString())
            is Int, is Long -> sb.append(value.toString())
            is Double -> sb.append(if (value.isNaN() || value.isInfinite()) "null" else value.toString())
            is Float -> sb.append(if (value.isNaN() || value.isInfinite()) "null" else value.toString())
            is Map<*, *> -> {
                sb.append('{')
                value.entries.forEachIndexed { index, (key, v) ->
                    if (index > 0) sb.append(',')
                    appendString(sb, key.toString())
                    sb.append(':')
                    append(sb, v)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                value.forEachIndexed { index, v ->
                    if (index > 0) sb.append(',')
                    append(sb, v)
                }
                sb.append(']')
            }
            else -> appendString(sb, value.toString())
        }
    }

    private fun appendString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (c in s) {
            when {
                c == '"' -> sb.append("\\\"")
                c == '\\' -> sb.append("\\\\")
                c == '\n' -> sb.append("\\n")
                c == '\r' -> sb.append("\\r")
                c == '\t' -> sb.append("\\t")
                c < ' ' -> sb.append(String.format("\\u%04x", c.code))
                else -> sb.append(c)
            }
        }
        sb.append('"')
    }
}
