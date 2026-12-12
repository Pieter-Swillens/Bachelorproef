package io.pieterswillens.poc.use.cases.email

import io.pieterswillens.poc.api.BeoordeelEmail
import io.pieterswillens.poc.api.BeoordeelEmailInput
import io.pieterswillens.poc.api.BeoordeelEmailPresenter
import io.pieterswillens.poc.api.Uitlegpunt
import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerken
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.ports.EmailParser
import io.pieterswillens.poc.domain.email.ports.EmailParsingResult
import io.pieterswillens.poc.domain.risicomodel.BijdragendKenmerk
import io.pieterswillens.poc.domain.risicomodel.RisicomodelRepository
import io.pieterswillens.poc.domain.risicomodel.RisicoscoreCalculator
import io.pieterswillens.poc.use.cases.Command
import io.pieterswillens.poc.use.cases.UseCase

class BeoordeelEmailUseCase(
    private val emailParser: EmailParser,
    private val detectiekenmerken: Detectiekenmerken,
    private val risicomodelRepository: RisicomodelRepository,
    private val risicoscoreCalculator: RisicoscoreCalculator
) : BeoordeelEmail, UseCase<BeoordeelEmailCommand, BeoordeelEmailPresenter> {

    override fun beoordeelEmail(input: BeoordeelEmailInput, presenter: BeoordeelEmailPresenter) {
        execute(command = BeoordeelEmailCommand(input.content), presenter = presenter)
    }

    override fun execute(command: BeoordeelEmailCommand, presenter: BeoordeelEmailPresenter) {
        val risicomodel = risicomodelRepository.getLatest() ?: return presenter.nogGeenRisicomodelGetraind()

        when (val parsingResult = emailParser.parse(command.content)) {
            EmailParsingResult.Mislukt -> presenter.emailKonNietWordenVerwerkt()
            is EmailParsingResult.Ok -> {
                val email = Email.voorBeoordeling(parsingResult.parsedEmail)
                val beoordeling = risicomodel.beoordeel(
                    kenmerkenprofiel = detectiekenmerken.geefKenmerkenProfiel(email),
                    risicoscoreCalculator = risicoscoreCalculator
                )
                presenter.risicoscoreBepaald(
                    risicoscore = beoordeling.score,
                    uitleg = beoordeling.bijdragendeKenmerken.map { it.toUitlegpunt() }
                )
            }
        }
    }

    private fun BijdragendKenmerk.toUitlegpunt() = Uitlegpunt(
        kenmerk = kenmerk.name,
        bewijs = (resultaat as? ExtractieResult.Vastgesteld)?.bewijs
    )
}

class BeoordeelEmailCommand(val content: ByteArray): Command
