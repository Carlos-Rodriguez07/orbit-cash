package kinox.orbitcash.domain

/** Las partes de la pantalla que la guía puede iluminar. */
enum class ObjetivoGuia {
    INICIO_MONTO, INICIO_ACCIONES, INICIO_PRIMEROS_PASOS, INICIO_PAGOS, INICIO_MAS, BARRA,
    RESUMEN_FECHAS, RESUMEN_MONTO, RESUMEN_CATEGORIAS,
    METAS_MONTO, METAS_CREAR, METAS_TARJETA,
    PAGOS_MONTO, PAGOS_CUOTAS, PAGOS_FIJOS
}

/** Sin [objetivo] el paso va en el centro, sin iluminar nada. */
data class PasoGuia(val objetivo: ObjetivoGuia?, val titulo: String, val texto: String, val conLogo: Boolean = false)

/**
 * La guía de cada sección, que sale sola la primera vez que se entra. Los pasos cuyo objetivo no está
 * en pantalla se saltan: por eso hay algunos para cuando ya hay datos y otros para cuando no.
 */
enum class Guia(val pasos: List<PasoGuia>) {
    INICIO(
        listOf(
            PasoGuia(
                null, "Te damos la bienvenida a OrbitCash",
                "Te muestro para qué sirve cada parte. Toma menos de un minuto.", conLogo = true
            ),
            PasoGuia(
                ObjetivoGuia.INICIO_MONTO, "Tu dinero de uso diario",
                "Baja cuando anotas un gasto o pagas algo. Tócalo para ocultar las cifras."
            ),
            PasoGuia(
                ObjetivoGuia.INICIO_ACCIONES, "Anota en un toque",
                "Registrar es para gastos e ingresos. Al lado creas pagos fijos, cuotas y metas."
            ),
            PasoGuia(
                ObjetivoGuia.INICIO_PRIMEROS_PASOS, "Empieza por aquí",
                "Anota el dinero que tienes hoy y lo que pagas cada mes."
            ),
            PasoGuia(
                ObjetivoGuia.INICIO_PAGOS, "Tus próximos pagos",
                "Toca Pagar cuando ya lo hayas hecho. Tu dinero baja en ese momento, no antes."
            ),
            PasoGuia(
                ObjetivoGuia.INICIO_MAS, "Ajustes",
                "Aquí activas los recordatorios, guardas una copia de tus datos y repites esta guía."
            ),
            PasoGuia(
                ObjetivoGuia.BARRA, "Muévete por la app",
                "Cuando entres a Resumen, Metas o Pagos por primera vez, te explico cómo funciona."
            )
        )
    ),
    RESUMEN(
        listOf(
            PasoGuia(
                ObjetivoGuia.RESUMEN_FECHAS, "Mes por mes", "Usa las flechas para ver cómo te fue en otros meses."
            ),
            PasoGuia(
                ObjetivoGuia.RESUMEN_MONTO, "Lo que gastaste", "Todo lo que salió en el mes, junto a lo que entró."
            ),
            PasoGuia(
                ObjetivoGuia.RESUMEN_CATEGORIAS, "En qué se va tu dinero",
                "Tus gastos por categoría, de mayor a menor."
            )
        )
    ),
    METAS(
        listOf(
            PasoGuia(
                null, "Tus ahorros van aparte",
                "Lo que guardas en una meta no se mezcla con tu dinero de uso diario."
            ),
            PasoGuia(
                ObjetivoGuia.METAS_CREAR, "Crea tu primera meta",
                "Ponle nombre y, si quieres, cuánto necesitas. Luego vas apartando de a poco."
            ),
            PasoGuia(ObjetivoGuia.METAS_MONTO, "Lo que llevas ahorrado", "La suma de todas tus metas."),
            PasoGuia(
                ObjetivoGuia.METAS_TARJETA, "Aportar y retirar",
                "Al aportar eliges si sale de tu dinero diario o si ya lo tenías ahorrado. Toca la meta para editarla."
            )
        )
    ),
    PAGOS(
        listOf(
            PasoGuia(
                ObjetivoGuia.PAGOS_MONTO, "Lo que pagas al mes", "La suma de tus cuotas y tus pagos fijos."
            ),
            PasoGuia(
                ObjetivoGuia.PAGOS_CUOTAS, "Deudas por cuotas",
                "Pon los meses y cuánto pagas. La app calcula cuánto llevas y cuánto te falta."
            ),
            PasoGuia(
                ObjetivoGuia.PAGOS_FIJOS, "Pagos fijos",
                "Lo que se repite todos los meses, como la luz o el internet. Te recordamos la fecha si activas los avisos."
            )
        )
    )
}
