package io.pieterswillens.poc.suspicious.words.adapter

import io.pieterswillens.poc.domain.email.ports.VerdachteWoordenService
import io.pieterswillens.poc.suspicious.words.adapter.config.SuspiciousWordsConfigProperties
import java.io.InputStream

class ReferenceListVerdachteWoordenService(
    private val config: SuspiciousWordsConfigProperties = SuspiciousWordsConfigProperties()
) : VerdachteWoordenService {

    private val alleVerdachteWoordenUitReferentielijst: Set<String> = SuspiciousWordsLoader().load(referentielijst())

    override fun verdachteWoorden(): Set<String> = alleVerdachteWoordenUitReferentielijst

    private fun referentielijst(): InputStream =
        ReferenceListVerdachteWoordenService::class.java.getResourceAsStream(config.resource)
            ?: error("Referentielijst van verdachte woorden niet gevonden op de classpath: ${config.resource}")
}
