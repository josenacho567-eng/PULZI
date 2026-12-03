package com.example.pulzy.model

import java.util.UUID

// El repositorio conserva esta entidad durante la sesión del proceso.
data class Usuario(
    val id: String = UUID.randomUUID().toString(),
    val correo: String = "",
    val nombre: String = "Estudiante PULZI",
    val universidad: String = "Universidad Mayor de San Andrés",
    val fotoUri: String? = null,
    val temas: Set<String> = setOf("Música", "Cultura", "Comunidad"),
    val eventosGuardados: Set<String> = emptySet()
)

