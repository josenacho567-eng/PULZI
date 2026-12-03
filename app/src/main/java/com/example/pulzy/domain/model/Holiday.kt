package com.example.pulzy.domain.model

import java.time.LocalDate

/**
 * Modelo de dominio que representa un feriado.
 */
data class Holiday(
    val date: LocalDate,
    val localName: String,
    val name: String
)
