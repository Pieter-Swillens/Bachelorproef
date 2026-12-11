package io.pieterswillens.poc.domain.email.ports

fun interface MerknaamService {
    fun bekendeMerken(): Set<String>
}
