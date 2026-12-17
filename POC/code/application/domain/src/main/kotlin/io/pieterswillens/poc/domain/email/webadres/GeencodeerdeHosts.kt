package io.pieterswillens.poc.domain.email.webadres

import io.pieterswillens.poc.vocabulary.Url
import java.net.IDN

internal object GeencodeerdeHostHerkenner {
    private val PROCENTCODES_REGEX = Regex("(%[0-9a-f]{2})+", RegexOption.IGNORE_CASE)
    private const val PUNYCODE_LABELPREFIX = "xn--"

    fun leesbareVormVan(host: Url.Domeinnaam): String? {
        val zonderProcentcodes = host.value.zonderProcentcodes()

        return zonderProcentcodes.ipv4InOnleesbareNotatie()?.alsGewoonDecimaalGeschreven()
            ?: zonderProcentcodes.takeIf { it.heeftPunycode() }?.let { IDN.toUnicode(it) }
            ?: zonderProcentcodes.takeIf { it != host.value }
    }

    private fun String.zonderProcentcodes(): String =
        PROCENTCODES_REGEX.replace(this) { reeks ->
            reeks.value.split('%')
                .drop(1)
                .map { it.toInt(16).toByte() }
                .toByteArray()
                .decodeToString()
        }

    private fun String.heeftPunycode(): Boolean = split('.').any { it.startsWith(PUNYCODE_LABELPREFIX, ignoreCase = true) }
}

private val HEXADECIMAAL_DEEL_REGEX = Regex("""^0x[0-9a-f]*$""", RegexOption.IGNORE_CASE)
private val OCTAAL_DEEL_REGEX = Regex("""^0[0-7]+$""")
private val DECIMAAL_DEEL_REGEX = Regex("""^(0|[1-9][0-9]*)$""")
private const val MAX_DELEN_IPV4 = 4
private const val BYTES_IPV4 = 4
private const val BITS_PER_BYTE = 8
private const val WAARDEN_PER_BYTE = 256L

internal fun Url.Domeinnaam.isIpv4Adres(): Boolean = value.ipv4Waarde() != null

private fun String.ipv4InOnleesbareNotatie(): Long? = ipv4Waarde()?.takeIf { !isGewoonDecimaalGeschreven() }

private fun String.isGewoonDecimaalGeschreven(): Boolean {
    val delen = split('.')

    return delen.size == MAX_DELEN_IPV4 && delen.all { DECIMAAL_DEEL_REGEX.matches(it) }
}

private fun String.ipv4Waarde(): Long? {
    val delen = split('.')
    if (delen.size > MAX_DELEN_IPV4) return null

    val getallen = delen.map { it.alsGetal() ?: return null }
    val voorsteBytes = getallen.dropLast(1)
    val bytesInLaatsteDeel = BYTES_IPV4 - voorsteBytes.size
    if (voorsteBytes.any { it >= WAARDEN_PER_BYTE } || getallen.last() >= WAARDEN_PER_BYTE.pow(bytesInLaatsteDeel)) return null

    return voorsteBytes.foldIndexed(getallen.last()) { index, waarde, byte ->
        waarde + (byte shl (BITS_PER_BYTE * (BYTES_IPV4 - 1 - index)))
    }
}

private fun String.alsGetal(): Long? = when {
    HEXADECIMAAL_DEEL_REGEX.matches(this) -> substring(2).ifEmpty { "0" }.toLongOrNull(16)
    OCTAAL_DEEL_REGEX.matches(this) -> substring(1).toLongOrNull(8)
    DECIMAAL_DEEL_REGEX.matches(this) -> toLongOrNull()
    else -> null
}

private fun Long.alsGewoonDecimaalGeschreven(): String =
    (BYTES_IPV4 - 1 downTo 0).joinToString(".") { ((this shr (BITS_PER_BYTE * it)) and (WAARDEN_PER_BYTE - 1)).toString() }

private fun Long.pow(exponent: Int): Long = (1..exponent).fold(1L) { resultaat, _ -> resultaat * this }
