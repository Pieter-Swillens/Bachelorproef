package io.pieterswillens.poc.tranco.adapter

import io.pieterswillens.poc.domain.email.ports.MerknaamService
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.tranco.adapter.config.TrancoConfigProperties
import java.io.InputStream

class TrancoMerknaamService(
    registreerbaarDomeinService: RegistreerbaarDomeinService,
    private val config: TrancoConfigProperties = TrancoConfigProperties()
) : MerknaamService {

    private val merkenLader = TrancoMerkenLoader(
        registreerbaarDomeinService = registreerbaarDomeinService,
        minimumLengte = config.minimumLengte,
        uitgeslotenMerken = config.uitgeslotenMerken
    )

    private val alleMerkenUitTrancoLijst: Set<String> = merkenLader.load(trancoLijst())

    override fun bekendeMerken(): Set<String> = alleMerkenUitTrancoLijst

    private fun trancoLijst(): InputStream =
        TrancoMerknaamService::class.java.getResourceAsStream(config.resource)
            ?: error("Tranco-lijst niet gevonden op de classpath: ${config.resource}")
}
