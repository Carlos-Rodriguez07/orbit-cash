# OrbitCash — Hoja de ruta hacia la 1.0

Plan dividido en **commits pequeños**. Cada casilla es un commit.
Detalle de cada función y principios de UX: ver `docs/PLAN.md` (o el plan del Project).

---

## Reglas de trabajo (para Claude Code)

1. **Un commit = un solo cambio con sentido.** Si una tarea crece, divídela en más commits y agrégalos a esta lista antes de seguir.
2. **Antes de cada commit:** compila (`gradlew.bat assembleDebug`) y corre las pruebas (`gradlew.bat test`). Nunca hagas commit de algo que no compila o con pruebas en rojo.
3. **Mensajes en español con prefijo** (Conventional Commits):
   `feat:` función nueva · `fix:` corrección · `refactor:` reorganizar sin cambiar comportamiento · `test:` pruebas · `docs:` documentación · `chore:` mantenimiento · `build:` configuración de Gradle.
   Ejemplo: `feat: editar movimientos desde Inicio`
4. **No mezcles** un refactor con una función nueva en el mismo commit.
5. **Una rama y un PR por cada cambio pequeño.** Rama corta desde `master` actualizado, commit, `git push` y PR hacia `master`. El merge lo decido yo. Al terminar cada fase, etiqueta (`git tag v0.X`).
6. **Al hacer cada commit, marca su casilla aquí** (`- [x]`) en el mismo commit.
7. **Un PR a la vez:** cuando esté abierto, dime qué probar en el celular y espera a que lo fusione para empezar el siguiente, salvo que te diga "sigue con toda la fase".
8. **Pregunta antes de:** cambiar el esquema de Room, agregar dependencias, subir versiones de Kotlin/AGP, o tocar el `applicationId`.
9. Todo cambio de esquema va con su `Migration` y una prueba con `MigrationTestHelper`. Nunca `fallbackToDestructiveMigration`.
10. Nunca hagas commit de `local.properties`, keystores ni contraseñas.
11. Si encuentras un bug fuera de la tarea actual, **no lo arregles de paso**: anótalo en la sección "Bugs encontrados" y sigue.
12. Al terminar cada fase, agrega una línea a `CHANGELOG.md`.

---

## Fase A · Preparar el terreno
- [x] `chore: agregar ROADMAP, PLAN y CHANGELOG en docs/`
- [x] `docs: reglas de trabajo por commits en CLAUDE.md` (Git ignora ese archivo: el cambio queda solo en local)
- [x] `test: preparar MigrationTestHelper y probar las migraciones 1→4` (los esquemas 1 a 4 ya están exportados)
- [x] `build: agregar DataStore Preferences`
- [x] `feat: PreferenciasRepository (lectura y escritura de ajustes)`

## Fase B · Editar y ocultar
- [x] `feat: abrir un movimiento en modo edición (ruta con id opcional)`
- [x] `feat: guardar cambios de un movimiento`
- [x] `refactor: extraer a domain/ el ajuste de saldo de deuda` + pruebas
- [x] `feat: al eliminar un pago de deuda, ajustar el saldo` (editar pagos está bloqueado a propósito: ver CLAUDE.md)
- [x] `feat: "Deshacer" al borrar`
- [x] `feat: ocultar y reactivar deudas`
- [x] `refactor: componente BloquePlegable para listas archivadas`
- [x] `feat: ver y reactivar pagos fijos ocultos`
- [x] `chore: textos simples (Pagos fijos, Actividad, Ocultar)` ("Te quedan" espera a la decisión sobre el monto grande)

## Fase C · Respaldo
- [x] `feat: pantalla Respaldo` (se abre desde el ícono de ajustes en Inicio)
- [x] `feat: exportar respaldo (.db) con el selector de archivos`
- [x] `feat: validar archivo de respaldo` + pruebas
- [x] `feat: importar respaldo con copia automática previa y reinicio`
- [x] `feat: exportar actividad a CSV` + pruebas del formato
- [x] `feat: mostrar fecha del último respaldo`

## Fase D · Periodo configurable
_Ojo: `CalendarioQuincenas` ya mueve el inicio por fines de semana, 15 de septiembre y adelantos manuales. No romper esas reglas._
- [x] `refactor: Quincena → Periodo (sin cambiar comportamiento)` + pruebas existentes en verde
- [x] `feat: periodo quincenal con días de pago personalizados` + pruebas
- [x] `feat: periodo mensual con día de pago personalizado` + pruebas
- [x] `feat: guardar el tipo de periodo en preferencias y usarlo en Inicio`
- [x] `feat: pantalla Más con ajuste de periodo`

## Fase E · Inicio tipo feed y registro rápido
- [x] `feat: Inicio en un solo scroll ("Te quedan" → próximos pagos → actividad)`
- [x] `feat: actividad agrupada por día (Hoy, Ayer, fecha)`
- [x] `feat: registro rápido con teclado numérico grande`
- [x] `feat: ordenar categorías por uso` (los íconos ya existen)
- [x] `feat: pagar con un toque, animación y vibración`
- [x] `feat: barra inferior` (quedó Inicio · Mes · + · Metas · Deudas; "Más" se abre desde el ícono de ajustes de Inicio)

## Fase F · Recordatorios
- [x] `feat: canal de notificaciones y permiso (Android 13+)`
- [x] `feat: revisión diaria de vencimientos con WorkManager`
- [x] `feat: notificación de pago próximo y vencido (con acción "Pagar")`
- [x] `feat: ajustes de recordatorios (activar, hora, días antes)`

## Fase G · Primer uso
- [x] `build: agregar Splash Screen API`
- [x] `feat: decidir pantalla inicial según bandera de primer uso`
- [x] `feat: bienvenida y elección de periodo`
- [x] `feat: ingreso habitual y primer pago fijo (opcionales)`
- [x] `feat: pistas en contexto que aparecen una sola vez`
- [x] `feat: "Ver tutorial de nuevo" en Más`
- [x] `fix: usuarios con datos existentes no ven la bienvenida`

## Fase H · Extras rápidos
- [x] `feat: atajo en el ícono de la app ("Registrar gasto")`
- [x] `feat: tocar el monto principal para ocultar cifras`
- [x] `feat: "Enviar comentario" en Más (versión de la app incluida)`

## Fase I · Preparar el release
- [x] `chore: definir applicationId final` → `kinox.orbitcash`
- [x] `build: firma de release (keystore.properties fuera del repo)`
- [x] `build: activar R8 y reglas necesarias` + probar la versión release
- [x] `build: versionName 1.0.0 y versionCode`
- [x] `docs: política de privacidad`
- [x] `feat: dinero diario sin quincenas, deudas por cuotas y pestaña Pagos`
- [x] `feat: guía por sección la primera vez, en lugar de la bienvenida`
- [ ] `docs: CHANGELOG 1.0.0` → etiqueta `v1.0.0`

---

## Decisiones pendientes
- _(ninguna)_

---

## Bugs encontrados
_(Anotar aquí lo que aparezca fuera de la tarea actual.)_

## Para la 1.1
Cuentas y transferencias · metas integradas en cuentas · widget "Te quedan" · gastos favoritos · bloqueo con huella · respaldo automático · plan de pago de deudas.
