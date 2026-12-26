# OrbitCash

App Android para controlar ingresos, gastos, pagos fijos y deudas por cuotas.

**Stack:** Kotlin · Jetpack Compose (Material 3) · Room (SQLite) · Navigation Compose · MVVM

## Cómo abrirlo

1. En Android Studio: **File → Open** y elige la carpeta `gastos-quincena`.
2. Espera a que termine el *Gradle Sync* (descarga Gradle 8.9 y las dependencias).
   Si Android Studio ofrece actualizar AGP o librerías, puedes aceptar.
3. Ejecuta en un emulador o celular con Android 8.0 (API 26) o superior.

Pruebas unitarias: clic derecho en `app/src/test` → *Run Tests*, o `./gradlew test`.

## Estructura

```
app/src/main/java/kinox/orbitcash/
├── GastosApp.kt              # Crea la base de datos y el repositorio (DI manual)
├── MainActivity.kt           # Navegación entre pantallas
├── data/
│   ├── entity/Entidades.kt   # Tablas: categorias, movimientos, deudas, obligaciones
│   ├── dao/Daos.kt           # Consultas SQL (Room)
│   ├── AppDatabase.kt        # Base de datos + categorías precargadas
│   └── GastosRepository.kt   # Lógica de datos: dinero diario, próximos pagos, registrar pago
├── domain/
│   ├── Pagos.kt              # Cuotas, vencimientos y próximos pagos
│   ├── Dinero.kt             # Centavos <-> texto
│   └── Modelos.kt            # Totales, PagoPendiente
└── ui/
    ├── theme/Theme.kt
    ├── inicio/               # Dinero diario, próximos pagos y actividad
    ├── pagos/                # Cuotas y pagos fijos
    └── movimiento/           # Formulario para registrar ingreso/gasto
```

## Decisiones de diseño

- **Dinero en centavos (`Long`)**: evita errores de redondeo de `Double` ($0.10 + $0.20 ≠ $0.30).
- **Fechas como `epochDay`**: consultas por rango simples (`BETWEEN inicio AND fin`).
- **Pagos enlazados**: un movimiento puede apuntar a una deuda (`deudaId`) u obligación
  (`obligacionId`). Así la app sabe qué ya pagaste.
- **El dinero baja al pagar**: lo pendiente se muestra aparte y no se descuenta antes.
- **Las cuotas pagadas se calculan** con los pagos enlazados; no se guardan aparte.

## Qué hace

- Muestra el dinero de uso diario, separado de lo ahorrado en metas.
- Deudas por cuotas con porcentaje pagado, y pagos fijos mensuales, con recordatorios.
- Registrar ingresos y gastos, resumen por mes, respaldo y exportación a CSV.
