package com.example.pulzy.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Formas oficiales del sistema de diseño PULZI (Figma):
 * - extraSmall (8.dp): mini badges, date boxes, thumbnails
 * - small (11.dp): campos de texto, botones principales y tarjetas de selección
 * - medium (14.dp): tarjetas compactas, buscadores y banners de estado
 * - large (18.dp): tarjetas destacadas y contenedores de confirmación
 * - extraLarge (24.dp): hojas modales y chips redondeados
 */
val PulzyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(11.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)
