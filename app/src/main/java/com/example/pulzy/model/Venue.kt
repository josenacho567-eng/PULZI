package com.example.pulzy.model

import java.util.UUID

enum class VenueRole { ADMIN, MANAGER }
data class VenueAccess(val userId: String, val role: VenueRole, val active: Boolean,
    val id: String = UUID.randomUUID().toString())
data class Establishment(
    val id: String,
    val name: String,
    val location: String,
    val creatorId: String,
    val access: List<VenueAccess> = emptyList()
)
