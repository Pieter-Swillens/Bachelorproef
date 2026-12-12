package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email

interface Detectiekenmerk {
    val id: DetectiekenmerkId

    fun evaluate(email: Email): ExtractieResult
}

enum class DetectiekenmerkId {
    A1_FROM_WIJKT_AF_VAN_REPLY_TO,
    A2_FROM_WIJKT_AF_VAN_RETURN_PATH,
    A3_REPLY_TO_AF_VAN_RETURN_PATH,
    A4_AANTAL_VERSCHILLENDE_DOMEINEN,
    A5_DISPLAYNAME_WIJKT_AF_VAN_ADRES,
    A6_MERKNAAM_IN_DISPLAYNAME_NIET_IN_DOMEIN,
    A7_TEKENS_UIT_MEERDERE_ALFABETTEN_IN_FROM_DOMEIN,
    A8_FROM_DOMEIN_GEEN_GELDIG_REGISTREERBAAR_DOMEIN,
    A9_LENGTE_VAN_FROM_DOMEIN,
    A10_AANTAL_CIJFERS_IN_FROM_DOMEIN,
    A11_AANTAL_KOPPELTEKENS_IN_FROM_DOMEIN,
    A12_AANTAL_LABELS_IN_FROM_DOMEIN
}