package io.pieterswillens.poc.use.cases.email

import io.pieterswillens.poc.api.BeoordeelEmailInput
import io.pieterswillens.poc.api.BeoordeelEmailPresenter
import io.pieterswillens.poc.api.Uitlegpunt
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieParameter
import io.pieterswillens.poc.testdoubles.TestUtils
import io.pieterswillens.poc.testdoubles.email.MockDetectiekenmerken
import io.pieterswillens.poc.testdoubles.email.StubbedEmailParser
import io.pieterswillens.poc.testdoubles.email.testbuilders.RawEmailTestBuilder
import io.pieterswillens.poc.testdoubles.risicomodel.MockRisicomodelRepository
import io.pieterswillens.poc.testdoubles.risicomodel.MockRisicoscoreCalculator
import io.pieterswillens.poc.testdoubles.risicomodel.RisicomodelTestBuilder
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("Given a use case to beoordeel an email")
class BeoordeelEmailUseCaseTest {

    private val emailParser = StubbedEmailParser()
    private val detectiekenmerken = MockDetectiekenmerken()
    private val risicomodelRepository = MockRisicomodelRepository()
    private val risicoscoreCalculator = MockRisicoscoreCalculator()
    private val useCase = BeoordeelEmailUseCase(emailParser, detectiekenmerken, risicomodelRepository, risicoscoreCalculator)

    private val rawEmail = RawEmailTestBuilder().build()

    @BeforeEach
    fun setUp() {
        risicomodelRepository.save(
            RisicomodelTestBuilder().with(
                detectiekenmerkGewichten = DetectiekenmerkId.entries.associateWith { 1.0 }
            ).build()
        )
    }

    @Nested
    internal inner class `when an email is beoordeeld`: FailingBeoordeelEmailPresenter() {

        private lateinit var presentedRisicoscore: Risicoscore
        private lateinit var presentedUitleg: List<Uitlegpunt>

        @BeforeEach
        fun setUp() {
            risicoscoreCalculator.scoreToReturn(Risicoscore(0.8))
            detectiekenmerken.kenmerkenProfiel = mapOf(
                A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.Afwijkend("bewijs"),
            )

            useCase.execute(BeoordeelEmailCommand(rawEmail.content), this)
        }

        @Test
        fun `then the content of the email is parsed`() {
            assertThat(emailParser.usedEmail).isEqualTo(rawEmail.content)
        }

        @Test
        fun `then the risicoscore of the latest risicomodel is presented`() {
            assertThat(presentedRisicoscore).isEqualTo(Risicoscore(0.8))
        }

        @Test
        fun `then the kenmerken contributing to the risicoscore are presented with their bewijs`() {
            assertThat(presentedUitleg).containsExactly(
                Uitlegpunt(kenmerk = A1_FROM_WIJKT_AF_VAN_REPLY_TO.name, bewijs = "bewijs")
            )
        }

        override fun risicoscoreBepaald(risicoscore: Risicoscore, uitleg: List<Uitlegpunt>) {
            this.presentedRisicoscore = risicoscore
            this.presentedUitleg = uitleg
        }
    }

    @Nested
    internal inner class `when a contributing kenmerk has no bewijs`: FailingBeoordeelEmailPresenter() {

        private lateinit var presentedUitleg: List<Uitlegpunt>

        @BeforeEach
        fun setUp() {
            risicomodelRepository.save(
                RisicomodelTestBuilder().with(
                    standardisatieParameters = DetectiekenmerkId.entries.associateWith { StandardisatieParameter(gemiddelde = 1.0, standaardafwijking = 1.0) },
                    detectiekenmerkGewichten = DetectiekenmerkId.entries.associateWith { -1.0 }
                ).build()
            )
            detectiekenmerken.kenmerkenProfiel = mapOf(A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.NietAfwijkend)

            useCase.execute(BeoordeelEmailCommand(rawEmail.content), this)
        }

        @Test
        fun `then the kenmerk is presented without bewijs`() {
            assertThat(presentedUitleg).containsExactly(Uitlegpunt(kenmerk = A4_AANTAL_VERSCHILLENDE_DOMEINEN.name, bewijs = null))
        }

        override fun risicoscoreBepaald(risicoscore: Risicoscore, uitleg: List<Uitlegpunt>) {
            this.presentedUitleg = uitleg
        }
    }

    @Nested
    internal inner class `when a contributing kenmerk is gemeten`: FailingBeoordeelEmailPresenter() {

        private lateinit var presentedUitleg: List<Uitlegpunt>

        @BeforeEach
        fun setUp() {
            detectiekenmerken.kenmerkenProfiel = mapOf(A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(3, "3 domeinen"))

            useCase.execute(BeoordeelEmailCommand(rawEmail.content), this)
        }

        @Test
        fun `then the kenmerk is presented with its bewijs`() {
            assertThat(presentedUitleg).containsExactly(Uitlegpunt(kenmerk = A4_AANTAL_VERSCHILLENDE_DOMEINEN.name, bewijs = "3 domeinen"))
        }

        override fun risicoscoreBepaald(risicoscore: Risicoscore, uitleg: List<Uitlegpunt>) {
            this.presentedUitleg = uitleg
        }
    }

    @Nested
    internal inner class `when no kenmerk contributes to the risicoscore`: FailingBeoordeelEmailPresenter() {

        private lateinit var presentedUitleg: List<Uitlegpunt>

        @BeforeEach
        fun setUp() {
            detectiekenmerken.kenmerkenProfiel = mapOf(A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietAfwijkend)

            useCase.execute(BeoordeelEmailCommand(rawEmail.content), this)
        }

        @Test
        fun `then no uitleg is presented`() {
            assertThat(presentedUitleg).isEmpty()
        }

        override fun risicoscoreBepaald(risicoscore: Risicoscore, uitleg: List<Uitlegpunt>) {
            this.presentedUitleg = uitleg
        }
    }

    @Nested
    internal inner class `when no risicomodel has been trained`: FailingBeoordeelEmailPresenter() {

        private var nogGeenRisicomodelGetraindCalled = false

        @BeforeEach
        fun setUp() {
            risicomodelRepository.clear()
            useCase.execute(BeoordeelEmailCommand(rawEmail.content), this)
        }

        @Test
        fun `then the email is not even parsed`() {
            assertThat(emailParser.usedEmail).isNull()
        }

        @Test
        fun `then nogGeenRisicomodelGetraind is presented`() {
            assertThat(nogGeenRisicomodelGetraindCalled).isTrue()
        }

        override fun nogGeenRisicomodelGetraind() {
            this.nogGeenRisicomodelGetraindCalled = true
        }
    }

    @Nested
    internal inner class `when the email cannot be parsed`: FailingBeoordeelEmailPresenter() {

        private var emailKonNietWordenVerwerktCalled = false

        @BeforeEach
        fun setUp() {
            emailParser.failOnNextCall()
            useCase.execute(BeoordeelEmailCommand(rawEmail.content), this)
        }

        @Test
        fun `then no risicoscore is calculated`() {
            assertThat(risicoscoreCalculator.ontvangenModelArtefact).isNull()
        }

        @Test
        fun `then emailKonNietWordenVerwerkt is presented`() {
            assertThat(emailKonNietWordenVerwerktCalled).isTrue()
        }

        override fun emailKonNietWordenVerwerkt() {
            this.emailKonNietWordenVerwerktCalled = true
        }
    }

    @Test
    fun `when the api is used then the content of the input is beoordeeld`() {
        val presenter = object : FailingBeoordeelEmailPresenter() {
            var score: Risicoscore? = null
            override fun risicoscoreBepaald(risicoscore: Risicoscore, uitleg: List<Uitlegpunt>) {
                score = risicoscore
            }
        }
        risicoscoreCalculator.scoreToReturn(Risicoscore(0.3))

        useCase.beoordeelEmail(BeoordeelEmailInput(rawEmail.content), presenter)

        assertThat(presenter.score).isEqualTo(Risicoscore(0.3))
        assertThat(emailParser.usedEmail).isEqualTo(rawEmail.content)
    }

    open class FailingBeoordeelEmailPresenter: BeoordeelEmailPresenter {
        override fun risicoscoreBepaald(risicoscore: Risicoscore, uitleg: List<Uitlegpunt>) = TestUtils.fail()
        override fun emailKonNietWordenVerwerkt() = TestUtils.fail()
        override fun nogGeenRisicomodelGetraind() = TestUtils.fail()
    }
}
