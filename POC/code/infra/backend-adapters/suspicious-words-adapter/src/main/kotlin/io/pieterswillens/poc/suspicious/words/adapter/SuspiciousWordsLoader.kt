package io.pieterswillens.poc.suspicious.words.adapter

import java.io.InputStream

internal class SuspiciousWordsLoader {

    fun load(lijst: InputStream): Set<String> =
        lijst.bufferedReader().useLines { lijnen ->
            lijnen
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith(OPMERKING) }
                .map { it.lowercase() }
                .toCollection(LinkedHashSet())
        }

    private companion object {
        const val OPMERKING = "#"
    }
}
