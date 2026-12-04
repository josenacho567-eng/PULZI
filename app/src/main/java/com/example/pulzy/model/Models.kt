package com.example.pulzy.model

import java.util.UUID

enum class VerificationStatus { NONE, PENDING, APPROVED, REJECTED }

// El repositorio conserva esta entidad durante la sesión del proceso.
data class PerfilCuenta(
    val id: String = UUID.randomUUID().toString(),
    val correo: String = "",
    val nombre: String = "Estudiante PULZI",
    val universidad: String = "Universidad Mayor de San Andrés",
    val fotoUri: String? = null,
    val correoUniversitario: String? = null,
    val verificacion: VerificationStatus = VerificationStatus.NONE,
    val temas: Set<String> = setOf("Música", "Cultura", "Comunidad"),
    val eventosGuardados: Set<String> = emptySet()
)
