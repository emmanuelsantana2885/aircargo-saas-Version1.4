package com.aircargo.mobile.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Espaciado, elevación y tamaños táctiles (F02).
 *
 * La retícula es de 4 dp. Todo control interactivo mide al menos
 * [minTouchTarget] (48 dp), que es el mínimo que exige el DoD de la fase y la
 * guía de accesibilidad de Material.
 */
object Dimens {
    val none = 0.dp

    val space2 = 2.dp
    val space4 = 4.dp
    val space8 = 8.dp
    val space12 = 12.dp
    val space16 = 16.dp
    val space20 = 20.dp
    val space24 = 24.dp
    val space32 = 32.dp
    val space40 = 40.dp

    /** Margen horizontal de pantalla. */
    val screenPadding = space16

    /** Separación entre secciones de una pantalla. */
    val sectionGap = space24

    /** Separación entre campos de un formulario. */
    val fieldGap = space12

    val minTouchTarget = 48.dp

    /** Alto mínimo de un campo de texto para que sea cómodo con dedo. */
    val fieldMinHeight = 56.dp

    val cardPadding = space16
    val cardElevation = 1.dp
    val sheetElevation = 8.dp

    val hairline = 1.dp
    val iconSmall = 16.dp
    val icon = 20.dp
    val iconLarge = 24.dp

    /** Ancho máximo del contenido en tablet para no estirar líneas de texto. */
    val readableMaxWidth = 960.dp
}
