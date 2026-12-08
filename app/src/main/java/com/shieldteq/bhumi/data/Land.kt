package com.shieldteq.bhumi.data

import java.util.UUID

data class GeoCoordinate(
    val latitude: Double,
    val longitude: Double
)

data class Land(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val coordinates: List<GeoCoordinate>
)
