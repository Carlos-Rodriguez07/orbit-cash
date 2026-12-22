# Guía de diseño — Gastos Quincena

**Dirección:** minimalismo fintech + glassmorphism suave, con modo claro y oscuro automático.

> Regla de oro: **el efecto decora, los números informan.**
> Si algo se lee mucho, es **plano**. Si algo destaca o flota, es **vidrio**.

Las imágenes de `docs/referencias/` son referencia de **estilo** (materiales, colores, sombras, espaciado),
no de contenido ni de distribución. Esta guía manda sobre las imágenes si hay contradicción.

---

## 1. Niveles de superficie

| Nivel | Elementos | Material |
|---|---|---|
| 0 · Fondo | Pantalla completa | Color sólido + 2 resplandores radiales muy suaves |
| 1 · Contenido | Listas de pagos y movimientos, formularios, listas de deudas/obligaciones | **Plano**: `SuperficiePlana`, sin blur |
| 2 · Flotante | Tarjeta de resumen, barra superior al hacer scroll, barra inferior, FAB, diálogos, bottom sheets | **Vidrio**: `SuperficieVidrio`, con blur |

Máximo **2 elementos de vidrio visibles a la vez** en pantalla (además de las barras superior e inferior). Nunca anidar vidrio dentro de vidrio.

---

## 2. Tokens de color

Definir en `ui/theme/Tokens.kt` como `data class TokensColor` con una instancia clara y otra oscura,
expuesta por `CompositionLocal` (`LocalTokens`). **Ningún color hardcodeado en pantallas.**

| Token | Claro | Oscuro |
|---|---|---|
| `fondo` | `#F2F3F7` | `#0A0B10` |
| `resplandor1` (arriba-izq) | `#B9A7FF` @ 35% | `#7C4DFF` @ 18% |
| `resplandor2` (abajo-der) | `#9EE7F5` @ 35% | `#00B8D9` @ 14% |
| `superficiePlana` | `#FFFFFF` | `#15171F` |
| `bordePlano` | `#000000` @ 6% | `#FFFFFF` @ 6% |
| `vidrioRelleno` | `#FFFFFF` @ 60% | `#FFFFFF` @ 8% |
| `vidrioBordeArriba` | `#FFFFFF` @ 90% | `#FFFFFF` @ 22% |
| `vidrioBordeAbajo` | `#FFFFFF` @ 40% | `#FFFFFF` @ 6% |
| `sombra` | `#1B1F3B` @ 10% | `#000000` @ 40% |
| `textoPrincipal` | `#111318` | `#FFFFFF` @ 95% |
| `textoSecundario` | `#5B6070` | `#FFFFFF` @ 62% |
| `divisor` | `#000000` @ 6% | `#FFFFFF` @ 7% |
| `acento` (acciones, selección) | `#5B5BF0` | `#8C8CFF` |
| `ingreso` | `#12A150` | `#5CF2B0` |
| `gasto` | `#E5484D` | `#FF7A85` |
| `pendiente` | `#D97706` | `#FFB547` |

Seguir el modo del sistema con `isSystemInDarkTheme()`. Desactivar el color dinámico.

---

## 3. Tipografía

- Fuente: **Manrope** (Google Fonts, licencia OFL). Pesos Regular 400, Medium 500, SemiBold 600 y ExtraBold 800, en `res/font/`.
- Montos: siempre con **números tabulares** (`fontFeatureSettings = "tnum"`).

| Estilo | Uso | Tamaño / peso |
|---|---|---|
| `montoHero` | Disponible de la quincena | 40sp / ExtraBold |
| `tituloPantalla` | "Mis gastos", "Deudas" | 28sp / ExtraBold |
| `tituloSeccion` | "Pagos de esta quincena" | 15sp / SemiBold, `textoSecundario` |
| `cuerpo` | Nombres de movimientos | 16sp / Medium |
| `detalle` | Categoría · fecha | 13sp / Regular, `textoSecundario` |
| `montoLista` | Montos en listas | 16sp / SemiBold |

Sin MAYÚSCULAS forzadas. Los títulos van en tipo oración.

---

## 4. Espaciado y forma

- Margen lateral de pantalla: **20dp**. Separación entre bloques: **16dp**. Padding interno de tarjeta: **20dp**.
- Radios: tarjetas **24dp**, botones y chips **cápsula (50%)**, campos **16dp**.
- Alto mínimo táctil: **48dp**.

---

## 5. Componentes (`ui/components/`)

### SuperficieVidrio
- Blur del contenido de atrás con **Haze** (radio 24dp), relleno `vidrioRelleno`.
- Borde de 1dp con degradado vertical `vidrioBordeArriba` → `vidrioBordeAbajo`.
- Sombra amplia y suave: elevación ~12dp, color `sombra`, sin borde duro.
- Brillo sutil: degradado radial blanco al 10% (claro) / 5% (oscuro) en la esquina superior izquierda.
- Respaldo si no hay blur (API < 31): mismo relleno con +25% de opacidad y el mismo borde. La decisión vive en **una sola función**.

### SuperficiePlana
- Relleno `superficiePlana`, borde de 1dp `bordePlano`, radio 24dp, sin sombra en oscuro y sombra mínima (2dp) en claro.

### Botones
- `BotonPrincipal`: cápsula de relleno `acento` y texto blanco SemiBold. Uno por pantalla como máximo.
- `BotonSecundario`: cápsula `SuperficiePlana` con texto `textoPrincipal` e ícono de línea a la izquierda.
- `FabVidrio`: círculo de 56dp de vidrio con ícono `acento`.
- Al presionar cualquiera: escala 0.97 con spring corto.

### Chips y campos
- `ChipSeleccion`: sin seleccionar es plano con borde `bordePlano`; seleccionado se rellena con `acento` al 15% y borde y texto `acento`.
- `CampoTexto`: contenedor plano con radio 16dp y borde `bordePlano`, que pasa a `acento` al enfocar. Etiqueta arriba, nunca dentro.

### Fila de movimiento / pago
- Ícono de categoría en un círculo de 40dp con el color de la categoría al 15% y el ícono en el color pleno.
- Nombre (`cuerpo`) y "Categoría · fecha" (`detalle`) a la izquierda. Monto (`montoLista`) a la derecha, con signo y color semántico.
- Divisor de 1dp `divisor` entre filas, con sangría de 72dp.
- Eliminar: **deslizar a la izquierda** borra al instante y muestra un aviso plano con "Deshacer" sobre la barra inferior. Se quita el ícono de basura visible.

### Colores por categoría (círculo del ícono)
Vivienda `#5B8DEF` · Comida `#F59E0B` · Transporte `#10B981` · Servicios `#06B6D4` · Deudas `#EF4444` ·
Educación `#8B5CF6` · Entretenimiento `#EC4899` · Otros `#94A3B8` · Salario `#22C55E` · Otros ingresos `#14B8A6`.
Los íconos son de `material-icons-extended` (agregar la dependencia), en estilo Outlined/Rounded.

---

## 6. Pantallas

### Inicio
1. **Barra superior**: título "Mis gastos" (`tituloPantalla`) sobre el fondo, sin contenedor, y un ícono de ajustes a la derecha que abre Respaldo. Al hacer scroll se vuelve vidrio con Haze y el título se reduce a 20sp.
2. **Selector de quincena**: fila simple con flechas y la etiqueta centrada. "Ir a la actual" como texto `acento` pequeño.
3. **Tarjeta de resumen** → `SuperficieVidrio` (el protagonista):
   - "Disponible" (`detalle`) y el monto (`montoHero`): ingresos menos gastos; los pagos pendientes no restan hasta pagarse. Si es negativo, va en `gasto`.
   - Barra de progreso fina (6dp, cápsula): porción gastada del ingreso de la quincena, en `acento`. Si supera el 100%, en `gasto`.
   - Tres columnas iguales: Ingresos / Gastos / Pendiente, con etiqueta pequeña y monto en su color semántico.
4. **Navegación**: píldora de vidrio flotante, solo íconos (con `contentDescription`): Inicio y Mes a la izquierda, Metas y Deudas a la derecha. Al centro, un botón + de `acento` que sobresale y abre un menú de vidrio (crear gasto o ingreso, meta, deuda, pago fijo y ver pagos fijos) sobre un velo; el + gira a × y las opciones suben en cascada. La sección activa tiene indicador al 15% con rebote suave. Las pantallas con barra no llevan FAB propio. Se oculta en formularios.
5. **Pagos de esta quincena** → un solo `SuperficiePlana` con filas. "Pagar" es un chip pequeño `acento`; "Pagado" es un check `ingreso` con texto. Los vencidos muestran un punto `pendiente` y "Vencido" en `pendiente`.
6. **Movimientos** → un solo `SuperficiePlana` con filas.
7. **Estados vacíos**: ícono de línea de 32dp en `textoSecundario`, más una frase corta. Sin tarjeta grande.
8. `FabVidrio` abajo a la derecha. La lista termina con 96dp de padding para que el FAB no tape contenido.

### Deudas / Obligaciones (lista)
- Título de pantalla y botón volver. Cada elemento es una fila dentro de un `SuperficiePlana`.
- Deuda: nombre, saldo grande a la derecha, y debajo "Pago día 16 · Corte día 27" en `detalle`.
- Arriba de la lista, un resumen pequeño en `SuperficieVidrio` con el total adeudado.

### Resumen del mes
- Selector de mes; el mes abarca sus dos quincenas con fechas reales (puede empezar a fines del mes anterior).
- `SuperficieVidrio` con "Gastos del mes" (`montoHero`), ingresos y balance.
- Gastos por categoría como **barras horizontales ordenadas**, un solo color (`acento`), largo relativo a la mayor, con ícono, nombre, monto y % en cada fila. Nada de donas.
- Por quincena: dos filas con su rango, ingresos y gastos.

### Metas (lista)
- Resumen pequeño en `SuperficieVidrio` con el total ahorrado y filas dentro de un `SuperficiePlana`.
- Cada meta: ícono elegido, nombre, "Faltan $X de $Y" con barra de 4dp (o "Sin límite"), saldo a la derecha y chips "Aportar" / "Retirar".
- Retirar pregunta si el dinero vuelve al disponible o si se gastó.

### Formularios (nuevo movimiento, deuda, obligación, meta)
- Campos planos apilados con 16dp entre ellos.
- En nuevo movimiento: el monto va primero y en grande (28sp, centrado), como en apps de pago.
- `BotonPrincipal` "Guardar" fijo abajo, respetando el teclado (`imePadding`).

### Diálogos
- `SuperficieVidrio` con velo de fondo negro al 40% (claro) / 60% (oscuro).

---

## 7. Movimiento

- Transiciones entre pantallas: fade + desplazamiento de 24dp, 250ms.
- Los montos que cambian se animan con `AnimatedContent` (conteo o fade vertical).
- Los resplandores del fondo son estáticos. Si se animan, que sea un ciclo de 30s o más.
- Respetar la escala de animación del sistema (0 = sin animación).

---

## 8. Calidad

- Contraste WCAG AA: 4.5:1 para texto normal y 3:1 para montos grandes, en ambos modos y también sobre el vidrio.
- `contentDescription` en íconos que funcionan como botón. Los decorativos van en `null`.
- @Preview de cada componente y de Inicio, en modo claro y oscuro.
- Rendimiento: el blur solo en las superficies de nivel 2. Nada de blur dentro de las listas.
