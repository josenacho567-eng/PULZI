package com.example.pulzy.ui.evento

/**
 * Estado inmutable de los campos del formulario "Crear / Editar evento" (state hoisting).
 * Se mantiene separado de [com.example.pulzy.ui.ubicacion.UbicacionEventoUiState] para cumplir SRP.
 */
data class CrearEventoFormState(
    val esEdicion: Boolean = false,
    val titulo: String = "",
    val descripcion: String = "",
    val fecha: String = "",
    val hora: String = "",
    val lugarDescriptivo: String = "",
    val cupo: String = "",
    val precioPorPersona: String = "",
    val establecimientoNombre: String = "Terraza 16",
    val establecimientoIniciales: String = "T16",
    val establecimientoZona: String = "Sopocachi",
    val esAlAireLibre: Boolean = false
) {
    val puedePublicar: Boolean
        get() = titulo.isNotBlank() &&
            fecha.isNotBlank() &&
            hora.isNotBlank() &&
            cupo.isNotBlank()
}
