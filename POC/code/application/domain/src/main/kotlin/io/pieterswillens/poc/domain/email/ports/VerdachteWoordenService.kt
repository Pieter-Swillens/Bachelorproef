package io.pieterswillens.poc.domain.email.ports

fun interface VerdachteWoordenService {
    fun verdachteWoorden(): Set<String>
}
