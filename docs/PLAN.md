# OrbitCash — Plan hacia la versión 1.0

Meta: una 1.0 pequeña, simple e intuitiva para compartir con amigos.
Los pasos, en commits pequeños, están en `docs/ROADMAP.md`.

## Principio rector
La app responde una pregunta: **"¿cuánto me queda después de pagar lo que debo este periodo?"**
Cada función nueva debe ayudar a responderla; si no, espera.
La experiencia debe sentirse tan natural como el scroll de Instagram: nada que aprender, nada que pensar.

## Alcance 1.0
1. Editar movimientos; ocultar (archivar) y reactivar deudas y pagos fijos
2. Respaldo: exportar/importar copia completa + exportar a CSV
3. Periodo quincenal o mensual, con los días de pago que elija cada usuario (uno para toda la app; cambiarlo no altera datos)
4. Recordatorios de pago (notificaciones)
5. Primer uso guiado (ver detalle abajo)
6. La tarjeta de crédito sigue como deuda con día de corte y de pago
7. Las metas quedan como están
8. Extras rápidos propuestos (pendientes de aprobar): atajo "Registrar gasto" en el ícono, ocultar cifras con un toque, "Enviar comentario"

## Primer uso (solo la primera vez que se abre la app)
**Bienvenida + configuración, máximo 4 pantallas, todas con "Saltar":**
1. Bienvenida: logo y "Gestiona tu órbita de gastos" → Empezar
2. ¿Cada cuánto cobras? Quincenal / Mensual + días de pago
3. ¿Cuánto recibes normalmente? (opcional; se crea como primer ingreso)
4. Agrega tu primer pago fijo (luz, internet…) o "Lo hago después"
→ Termina en Inicio, ya con datos.

**Pistas en contexto (una sola vez cada una), en lugar de un tutorial largo:**
- Primera vez en Inicio con actividad: "Desliza para borrar"
- Primer pago pendiente: "Toca Pagar cuando lo hayas pagado"
- Primer gasto registrado: "¡Listo! Así de rápido"
Cada pista se cierra con un toque y no vuelve a salir.

**Técnico:**
- Bandera onboardingCompletado (y una por pista) en DataStore.
- La pantalla de inicio de la navegación se decide al arrancar según la bandera; usar la Splash Screen API para esperar la lectura y evitar un parpadeo de Inicio.
- Si la base ya tiene datos (usuarios existentes), se marca como completado sin mostrarlo.
- "Ver tutorial de nuevo" en Más.

## Principios de UX
- **Inicio = un solo scroll:** "Te quedan $X" grande arriba → próximos pagos como tarjetas con botón Pagar → actividad agrupada por día.
- **Registrar un gasto en < 5 segundos:** + → teclado numérico grande → categoría con íconos (más usadas primero) → listo. Fecha hoy por defecto, descripción opcional.
- **Gestos en vez de diálogos:** deslizar para borrar con "Deshacer"; tocar para editar; pagar con un toque + animación y vibración.
- **Lenguaje de persona:** Pagos fijos (no "obligaciones"), Actividad (no "movimientos"), Te quedan, Ocultar (no "archivar").
- **Mostrar solo lo necesario:** opciones avanzadas bajo "Más opciones"; barra inferior de 3–4 pestañas (Inicio · Pagos · Metas · Más); ningún estado vacío sin acción.
- **Fluidez:** animaciones cortas a 60 fps; efectos de vidrio solo en el resumen, nunca en listas.

## Antes de compartir
- Decidir el applicationId definitivo (cambiarlo después borra los datos de los amigos)
- Firma de release (guardar el keystore), versión 1.0.0, R8, reporte de errores
- Beta con 3–5 amigos (Firebase App Distribution recomendado)
- **Prueba de fuego:** un amigo, sin explicación, registra "café $3" y paga la luz sin preguntar.

## Para la 1.1 (ya pensado, decidir según lo que pidan los amigos)
- Cuentas creadas y nombradas por cada usuario (efectivo, banco, débito, crédito, billeteras)
- Transferencias entre cuentas (pagar la tarjeta no es gasto doble)
- Elegir de qué cuenta sale cada pago / a qué cuenta entra cada ingreso (cuenta predeterminada por pago fijo)
- Metas de ahorro integradas como tipo de cuenta (aportes = transferencias, aporte sugerido por periodo)
- Widget "Te quedan $X", gastos favoritos, bloqueo con huella, respaldo automático
- Modo "sin periodo", periodo semanal, resumen mensual con gráfico, plan de pago de deudas

## Preguntas abiertas
- ¿"Otras cuentas" incluye perfiles separados (Personal / Negocio)? → 1.1 o después
