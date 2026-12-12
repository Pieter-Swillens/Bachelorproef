package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore
import org.tribuo.Prediction
import org.tribuo.classification.Label

internal const val PHISHING_LABEL = "PHISHING"
internal const val LEGITIEM_LABEL = "LEGITIEM"

/* Een model dat enkel legitieme e-mails zag, kent het phishing-label niet. */
internal fun Prediction<Label>.phishingRisicoscore() = Risicoscore(outputScores[PHISHING_LABEL]?.score ?: 0.0)
