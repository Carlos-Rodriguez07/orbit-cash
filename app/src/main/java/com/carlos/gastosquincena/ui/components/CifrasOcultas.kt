package com.carlos.gastosquincena.ui.components

import androidx.compose.runtime.compositionLocalOf

/** true si el usuario ocultó los montos, para usar la app con gente cerca. */
val LocalCifrasOcultas = compositionLocalOf { false }

private val Cifra = Regex("""\$[\d,]+(\.\d+)?""")

/** "Faltan $20.00 de $50.00" -> "Faltan $•••• de $••••". Lo que no es dinero queda igual. */
fun ocultarCifras(texto: String): String = Cifra.replace(texto) { "$••••" }
