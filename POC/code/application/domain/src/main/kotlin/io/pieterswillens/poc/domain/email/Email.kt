package io.pieterswillens.poc.domain.email

import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerken
import io.pieterswillens.poc.domain.email.ports.EmailUniquenessValidationResult
import io.pieterswillens.poc.domain.email.ports.EmailUniquenessValidator
import io.pieterswillens.poc.domain.email.ports.ParsedEmail
import io.pieterswillens.poc.domain.email.presenter.BerekenDetectiekenmerkenDomainPresenter
import io.pieterswillens.poc.domain.email.presenter.RegistreerEmailDomainPresenter
import io.pieterswillens.poc.vocabulary.*
import kotlin.time.Instant

class Email private constructor(
    val emailId: EmailId,
    val fromEmail: EmailAdres,
    val replyToEmail: EmailAdres?,
    val returnPath: EmailAdres?,
    val displayName: EmailDisplayName?,
    val emailMessageId: EmailMessageId,
    val receivedHeaders: List<ReceivedHeader>,
    val verzendDatum: Instant?,
    val urls: List<Url>,
    val hyperlinks: List<Hyperlink>,
    val afbeeldingskaartLinks: List<Url>,
    status: EmailStatus
) {

    var status: EmailStatus = status
        private set

    fun berekenDetectiekenmerken(
        detectiekenmerken: Detectiekenmerken,
        presenter: BerekenDetectiekenmerkenDomainPresenter,
    ) {
        status = EmailStatus.DetectiekenmerkenBerekend(
            kenmerkenprofiel = detectiekenmerken.geefKenmerkenProfiel(this)
        )
        presenter.detectieKenmerkenSuccesvolBerekend(emailId)
    }

    companion object {
        fun registreer(
            parsedEmail: ParsedEmail,
            emailUniquenessValidator: EmailUniquenessValidator,
            presenter: RegistreerEmailDomainPresenter
        ): Email? {
            return when (val uniquenessValidationResult = emailUniquenessValidator.validate(parsedEmail.messageId)) {
                is EmailUniquenessValidationResult.BestaatAl -> {
                    presenter.emailAlreadyRegistered(uniquenessValidationResult.emailId)
                    null
                }

                EmailUniquenessValidationResult.BestaatNogNiet -> Email(
                    emailId = EmailId.createNew(),
                    fromEmail = parsedEmail.from,
                    replyToEmail = parsedEmail.replyTo,
                    returnPath = parsedEmail.returnPath,
                    emailMessageId = parsedEmail.messageId,
                    displayName = parsedEmail.displayName,
                    receivedHeaders = parsedEmail.receivedHeaders,
                    verzendDatum = parsedEmail.verzendDatum,
                    urls = parsedEmail.urls,
                    hyperlinks = parsedEmail.hyperlinks,
                    afbeeldingskaartLinks = parsedEmail.afbeeldingskaartLinks,
                    status = EmailStatus.Geregistreerd
                )

            }
        }

        fun voorBeoordeling(parsedEmail: ParsedEmail) = Email(
            emailId = EmailId.createNew(),
            fromEmail = parsedEmail.from,
            replyToEmail = parsedEmail.replyTo,
            returnPath = parsedEmail.returnPath,
            emailMessageId = parsedEmail.messageId,
            displayName = parsedEmail.displayName,
            receivedHeaders = parsedEmail.receivedHeaders,
            verzendDatum = parsedEmail.verzendDatum,
            urls = parsedEmail.urls,
            hyperlinks = parsedEmail.hyperlinks,
            afbeeldingskaartLinks = parsedEmail.afbeeldingskaartLinks,
            status = EmailStatus.TerBeoordeling
        )

        fun fromSnapshot(snapshot: EmailSnapshot): Email {
            return Email(
                emailId = snapshot.emailId,
                fromEmail = snapshot.fromEmail,
                replyToEmail = snapshot.replyToEmail,
                returnPath = snapshot.returnPathEmail,
                emailMessageId = snapshot.emailMessageId,
                displayName = snapshot.displayName,
                receivedHeaders = snapshot.receivedHeaders,
                verzendDatum = snapshot.verzendDatum,
                urls = snapshot.urls,
                hyperlinks = snapshot.hyperlinks,
                afbeeldingskaartLinks = snapshot.afbeeldingskaartLinks,
                status = snapshot.status
            )
        }
    }
}