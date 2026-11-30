package com.eeseka.nimbat.core.domain.pairing.model

enum class PartnerFeature(val wireId: Int, val maxGuests: Int) {
    HOW_FAR(wireId = 1, maxGuests = 1),
    FIND_IT(wireId = 2, maxGuests = 1),
    MEASURE(wireId = 3, maxGuests = 1),
    ROOM_MAP(wireId = 4, maxGuests = 3),
    BEAM(wireId = 5, maxGuests = 1),
    TRIPWIRE(wireId = 6, maxGuests = 1)
}
