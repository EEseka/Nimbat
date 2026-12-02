package com.eeseka.nimbat.core.domain.pairing.model

enum class PartnerFeature(val wireId: Int, val maxGuests: Int) {
    HOW_FAR(wireId = 1, maxGuests = 1),
    FIND_IT(wireId = 2, maxGuests = 1),
    BEAM(wireId = 3, maxGuests = 1),
    ROOM_MAP(wireId = 4, maxGuests = 3)
}
