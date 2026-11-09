# Gastos Quincena

App Android para controlar ingresos, gastos, obligaciones fijas y deudas **por quincena**
(1–15 y 16–fin de mes).

**Stack:** Kotlin · Jetpack Compose (Material 3) · Room (SQLite) · Navigation Compose · MVVM

## Cómo abrirlo

1. En Android Studio: **File → Open** y elige la carpeta `gastos-quincena`.
2. Espera a que termine el *Gradle Sync* (descarga Gradle 8.9 y las dependencias).
   Si Android Studio ofrece actualizar AGP o librerías, puedes aceptar.
3. Ejecuta en un emulador o celular con Android 8.0 (API 26) o superior.

Pruebas unitarias: clic derecho en `app/src/test` → *Run Tests*, o `./gradlew test`.

## Estructura

```
app/src/main/java/com/carlos/gastosquincena/
├── GastosApp.kt              # Crea la base de datos y el repositorio (DI manual)
├── MainActivity.kt           # Navegación entre pantallas
├── data/
│   ├── entity/Entidades.kt   # Tablas: categorias, movimientos, deudas, obligaciones
│   ├── dao/Daos.kt           # Consultas SQL (Room)
│   ├── AppDatabase.kt        # Base de datos + categorías precargadas
│   └── GastosRepository.kt   # Lógica de datos: resumen, pagos de la quincena, registrar pago
├── domain/
│   ├── Quincena.kt           # Cálculo de rangos de quincena
│   ├── Dinero.kt             # Centavos <-> texto
│   └── Modelos.kt            # ResumenQuincena, PagoPendiente
└── ui/
    ├── theme/Theme.kt
    ├── inicio/               # Pantalla principal por quincena
    └── movimiento/           # Formulario para registrar ingreso/gasto
```

## Decisiones de diseño

- **Dinero en centavos (`Long`)**: evita errores de redondeo de `Double` ($0.10 + $0.20 ≠ $0.30).
- **Fechas como `epochDay`**: consultas por rango simples (`BETWEEN inicio AND fin`).
- **Pagos enlazados**: un movimiento puede apuntar a una deuda (`deudaId`) u obligación
  (`obligacionId`). Así la app sabe qué ya pagaste en la quincena.
- **Pagar una deuda** crea el gasto *y* descuenta el saldo en una sola transacción.
- **Obligaciones quincenales**: el día indicado es de la 1.ª quincena; en la 2.ª vencen ese día + 15.

## Qué hace la versión 0.1

- Navegar entre quincenas y ver: ingresos, gastos, pagos pendientes y **disponible después de pagos**.
- Lista de obligaciones y cuotas de deuda que vencen en la quincena, con botón **Pagar** y aviso de vencido.
- Registrar ingresos y gastos con categoría y fecha; eliminar movimientos.

## Siguientes pasos

- [ ] Pantallas para crear/editar **deudas** (ej. tarjeta BAC: corte 27, pago 16) y **obligaciones fijas**
- [ ] Editar movimientos
- [ ] Resumen mensual y gráfico de gastos por categoría
- [ ] Plan de pago de deudas (avalancha / bola de nieve)
- [ ] Recordatorios con notificaciones (WorkManager) antes de cada vencimiento
- [ ] Respaldo/exportación a CSV
