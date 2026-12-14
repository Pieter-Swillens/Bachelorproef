package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.vocabulary.ReceivedHeader

internal fun List<ReceivedHeader>.hops(): List<ReceivedHeader> =
    distinct().filter { it.isOverdrachtTussenServers() }

private fun ReceivedHeader.isOverdrachtTussenServers(): Boolean {
    val verzender = verzender() ?: return false

    return !verzender.isDeEigenMachine()
}

private fun ReceivedHeader.verzender(): String? = VERZENDER_REGEX.find(value)?.groupValues?.get(1)

private fun String.isDeEigenMachine(): Boolean =
    LOCALHOST_REGEX.containsMatchIn(this) ||
        LOOPBACK_IPV4_REGEX.containsMatchIn(this) ||
        LOOPBACK_IPV6_REGEX.containsMatchIn(this)

private val VERZENDER_REGEX = Regex("""^from\s+(.+?)(?=\s+by\s|;|$)""", RegexOption.IGNORE_CASE)

private val LOCALHOST_REGEX = Regex(
    """(?<![\w.-])localhost(\.localdomain)?(?![\w.-])""",
    RegexOption.IGNORE_CASE
)

private val LOOPBACK_IPV4_REGEX = Regex("""(?<![\w.-])127\.\d{1,3}\.\d{1,3}\.\d{1,3}(?![\w.-])""")

private val LOOPBACK_IPV6_REGEX = Regex(
    """(?<![\w.-])(?<![0-9a-f]:)(?:IPv6:)?::1(?![\w:])""",
    RegexOption.IGNORE_CASE
)
