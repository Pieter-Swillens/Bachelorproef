package io.pieterswillens.poc.main.dependencies

import io.pieterswillens.poc.domain.EventHandler
import io.pieterswillens.poc.domain.email.detectiekenmerken.*
import io.pieterswillens.poc.domain.email.detectiekenmerken.html.GeencodeerdeHostInHref
import io.pieterswillens.poc.domain.email.detectiekenmerken.html.LinkTekstWijktAfVanBestemming
import io.pieterswillens.poc.domain.email.detectiekenmerken.html.TitleVerwijstNaarAnderDomeinDanHref
import io.pieterswillens.poc.domain.email.detectiekenmerken.transport.*
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.AantalUniekeUrls
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.ApenstaartInUrl
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.HostIsEenIpAdres
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.MaximaalAantalKoppeltekensInHost
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.MaximaalAantalPuntenInHost
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.MaximaalAantalSubdomeinen
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.MaximaalAantalVerdachteWoordenInUrl
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.MaximaleUrlLengte
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.MeerdereAlfabettenInHost
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.MerknaamInUrlBuitenRegistreerbaarDomein
import io.pieterswillens.poc.domain.email.detectiekenmerken.url.RegistreerbaarDomeinOnderPrivateSectieVanPublicSuffixList
import io.pieterswillens.poc.guava.adapter.GuavaRegistreerbaarDomeinService
import io.pieterswillens.poc.inmemory.storage.InMemoryDatasetRepository
import io.pieterswillens.poc.inmemory.storage.InMemoryEmailUniquenessValidator
import io.pieterswillens.poc.inmemory.storage.InMemoryEventPublisher
import io.pieterswillens.poc.inmemory.storage.repository.InMemoryEmailRepository
import io.pieterswillens.poc.inmemory.storage.repository.InMemoryGeefSamplesService
import io.pieterswillens.poc.inmemory.storage.repository.InMemoryRisicomodelRepository
import io.pieterswillens.poc.inmemory.storage.repository.InMemorySampleRepository
import io.pieterswillens.poc.inmemory.storage.service.InMemoryGeefEvaluatieDatasetService
import io.pieterswillens.poc.inmemory.storage.service.InMemoryGeefTrainingsDatasetService
import io.pieterswillens.poc.jakarta.mail.adapter.JakartaMailParser
import io.pieterswillens.poc.jakarta.mail.adapter.config.JakartaMailParserConfig
import io.pieterswillens.poc.tranco.adapter.TrancoMerknaamService
import io.pieterswillens.poc.tribuo.adapter.TribuoLogisticRegressionTrainerFactory
import io.pieterswillens.poc.tribuo.adapter.TribuoRisicomodelTrainer
import io.pieterswillens.poc.tribuo.adapter.TribuoRisicoscoreCalculator
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfigProperties
import io.pieterswillens.poc.use.cases.dataset.CreeerDatasetUseCase
import io.pieterswillens.poc.use.cases.dataset.SlaSampleOpUseCase
import io.pieterswillens.poc.use.cases.email.BeoordeelEmailUseCase
import io.pieterswillens.poc.use.cases.email.BerekenDetectiekenmerkenUseCase
import io.pieterswillens.poc.use.cases.email.RegistreerEmailUseCase
import io.pieterswillens.poc.use.cases.event.handlers.DatasetEventHandler
import io.pieterswillens.poc.use.cases.event.handlers.EmailEventHandler
import io.pieterswillens.poc.use.cases.risicomodel.EvalueerRisicomodelUseCase
import io.pieterswillens.poc.use.cases.risicomodel.TrainRisicoModelUseCase
import io.pieterswillens.poc.suspicious.words.adapter.ReferenceListVerdachteWoordenService

internal object Dependencies {

    /* --- CONFIGS --- */
    private val tribuoConfigProperties = TribuoConfigProperties(minimumRecall = 0.55) // TODO: Remove temp recall once all detectiekenmerken are implemented

    /* --- REPOSITORIES & INFRA --- */
    private val eventHandlers = mutableListOf<EventHandler>()
    private val eventPublisher = InMemoryEventPublisher(eventHandlers)

    private val emailParser = JakartaMailParser(JakartaMailParserConfig)
    internal val emailRepository = InMemoryEmailRepository()
    internal val sampleRepository = InMemorySampleRepository()
    internal val datasetRepository = InMemoryDatasetRepository()
    internal val risicomodelRepository = InMemoryRisicomodelRepository()

    private val tribuoTrainerFactory = TribuoLogisticRegressionTrainerFactory(tribuoConfigProperties)

    /* --- SERVICES --- */
    private val uniquenessValidator = InMemoryEmailUniquenessValidator(emailRepository)
    private val registreerbaarDomeinService = GuavaRegistreerbaarDomeinService()
    private val merknaamService = TrancoMerknaamService(registreerbaarDomeinService)
    private val verdachteWoordenService = ReferenceListVerdachteWoordenService()
    internal val geefSamplesService = InMemoryGeefSamplesService(sampleRepository)
    private val geefTrainingsDatasetService = InMemoryGeefTrainingsDatasetService(datasetRepository, emailRepository)
    private val geefEvaluatieDatasetService = InMemoryGeefEvaluatieDatasetService(datasetRepository, emailRepository)
    private val risicomodelTrainer = TribuoRisicomodelTrainer(tribuoConfigProperties, tribuoTrainerFactory)
    private val risicoscoreCalculator = TribuoRisicoscoreCalculator()

    /* --- REGISTRIES --- */
    internal val detectiekenmerkenRegistry = DetectiekenmerkenRegistry(
        kenmerken = listOf(
            FromWijktAfVanReplyTo(registreerbaarDomeinService),
            FromWijktAfVanReturnPath(registreerbaarDomeinService),
            ReplyToWijktAfVanReturnPath(registreerbaarDomeinService),
            AantalVerschillendeDomeinen(registreerbaarDomeinService),
            DisplayNameWijktAfVanAdres,
            MerknaamInDisplayNameMaarNietInDomein(registreerbaarDomeinService, merknaamService),
            TekensUitMeerdereAlfabettenInFromDomein,
            FromDomeinGeenGeldigRegistreerbaarDomein(registreerbaarDomeinService),
            LengteVanFromDomein,
            AantalCijfersInFromDomein,
            AantalKoppeltekensInFromDomein,
            AantalLabelsInFromDomein,
            MessageIdDomeinWijktAfVanFromDomein(registreerbaarDomeinService),
            MessageIdIsOngeldigOpgebouwd,
            MessageIdDomeinIsOngeldig(registreerbaarDomeinService),
            AantalReceivedHeadersNaOpschoning,
            VerschilTussenDateEnOudsteReceivedTijdstempel,
            ReceivedTijdstempelsZijnNietMonotoon,
            AantalUniekeUrls,
            MaximaleUrlLengte,
            MaximaalAantalSubdomeinen(registreerbaarDomeinService),
            MaximaalAantalPuntenInHost,
            MaximaalAantalKoppeltekensInHost,
            ApenstaartInUrl,
            MaximaalAantalVerdachteWoordenInUrl(verdachteWoordenService),
            MerknaamInUrlBuitenRegistreerbaarDomein(registreerbaarDomeinService, merknaamService),
            RegistreerbaarDomeinOnderPrivateSectieVanPublicSuffixList(registreerbaarDomeinService),
            HostIsEenIpAdres,
            MeerdereAlfabettenInHost,
            LinkTekstWijktAfVanBestemming(registreerbaarDomeinService),
            GeencodeerdeHostInHref,
            TitleVerwijstNaarAnderDomeinDanHref(registreerbaarDomeinService)
        )
    )

    /* --- USE CASES --- */
    internal val registreerEmail = RegistreerEmailUseCase(emailParser, uniquenessValidator, emailRepository, eventPublisher)
    private val berekenDetectiekenmerkenUseCase = BerekenDetectiekenmerkenUseCase(detectiekenmerkenRegistry, emailRepository, eventPublisher)
    private val slaSampleOpUseCase = SlaSampleOpUseCase(sampleRepository, eventPublisher)
    internal val creeerDataset = CreeerDatasetUseCase(geefSamplesService, datasetRepository, eventPublisher)
    internal val trainRisicomodel = TrainRisicoModelUseCase(risicomodelTrainer, risicomodelRepository, geefTrainingsDatasetService, eventPublisher)
    internal val evalueerRisicomodel = EvalueerRisicomodelUseCase(risicomodelRepository, geefEvaluatieDatasetService, risicoscoreCalculator)
    internal val beoordeelEmail = BeoordeelEmailUseCase(emailParser, detectiekenmerkenRegistry, risicomodelRepository, risicoscoreCalculator)

    init {
        eventHandlers.add(EmailEventHandler(berekenDetectiekenmerkenUseCase))
        eventHandlers.add(DatasetEventHandler(slaSampleOpUseCase))
    }
}