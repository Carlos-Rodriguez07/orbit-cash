# Guía de diseño — OrbitCash

**Dirección:** minimalismo fintech en verde lima y negro, con modo claro y oscuro automático. Una luz suave arriba, superficies
planas y un solo monto protagonista por pantalla.

> Regla de oro: **el efecto decora, los números informan.**
> El color fuerte se guarda para lo que pide atención: un ingreso o un gasto normal va en color neutro.

Las imágenes de `docs/referencias/` son referencia de **estilo** (materiales, colores, sombras, espaciado),
no de contenido ni de distribución. Esta guía manda sobre las imágenes si hay contradicción.

---

## 1. Niveles de superficie

| Nivel | Elementos | Material |
|---|---|---|
| 0 · Fondo | Pantalla completa | `FondoApp`: color sólido y una luz lima elíptica arriba |
| 1 · Contenido | Listas, tarjetas, formularios, diálogos | **Plano**: `SuperficiePlana`, sin blur |
| 2 · Barra superior | Solo cuando el contenido pasa por debajo | **Vidrio**: `materialVidrio`, con blur |
| 3 · Por encima | Barra de secciones, diálogos y avisos | Sólida: `superficieElevada` |

La luz pasa de lima a `luzFalta` cuando en Inicio no alcanza para lo pendiente.

---

## 2. Tokens de color

Los valores viven en `ui/theme/Tokens.kt` (`TokensColor`, una instancia clara y otra oscura) y se leen con
`LocalTokens`. **Ningún color escrito a mano en pantallas.** Correr `ContrasteTokensTest` si se tocan.

| Token | Uso |
|---|---|
| `fondo`, `luz`, `luzFalta` | Fondo y su luz |
| `textoPrincipal`, `textoSecundario` | Texto sobre fondo y superficies |
| `sobreLuz` | Texto secundario directo sobre la luz |
| `superficiePlana`, `bordePlano`, `divisor` | Tarjetas y listas |
| `bordeFuerte` | Borde de lo que se toca o se escribe |
| `superficieElevada` | Barra de secciones, diálogos y avisos |
| `pastilla` | Píldoras y botones redondos sobre la luz |
| `pista` | Parte vacía de una barra de progreso |
| `acento` | Lima para texto, íconos y bordes; en claro es verde bosque, porque el lima no se lee sobre blanco |
| `acentoRelleno`, `sobreAcento` | Relleno lima de botones y lo que va encima |
| `seleccion` | Fondo de una opción elegida |
| `avance` | Barras de metas, cuotas y categorías, y pasos de la guía |
| `alerta`, `sobreAlerta` | Solo errores y borrar |

Los montos de ingresos y gastos van en `textoPrincipal` y se distinguen por el signo.
Las tarjetas de pago van todas en lima (`Degradados.PorPagar`): lo vencido se distingue por "Venció" en negrita,
no por el color. El logo son tres barras que suben, el planeta y su anillo con puntas finas. El logo y la entrada usan `ColoresMarca`, igual en ambos modos.
Seguir el modo del sistema. Color dinámico desactivado.

---

## 3. Tipografía

- Fuente: **Manrope** (Google Fonts, licencia OFL). Pesos Regular 400, Medium 500, SemiBold 600 y ExtraBold 800, en `res/font/`.
- Montos: siempre con **números tabulares** (`fontFeatureSettings = "tnum"`).

| Estilo | Uso | Tamaño / peso |
|---|---|---|
| `montoGrande` | Monto con el que abre cada pantalla; centavos atenuados | 50sp / ExtraBold |
| `tituloPantalla` | "Metas", "Deudas" | 28sp / ExtraBold |
| `tituloDialogo` | Título de una ventana | 20sp / ExtraBold |
| `montoFila` | Monto principal de una tarjeta | 20sp / ExtraBold |
| `tituloSeccion` | "Próximos pagos", "Hoy" | 16sp / SemiBold |
| `cuerpo` | Nombres | 16sp / Medium |
| `montoLista` | Montos en listas | 16sp / SemiBold |
| `etiqueta` | Frase encima de un monto grande | 15sp / Medium |
| `detalle` | Categoría, fecha, ayudas | 13sp / Regular |

Sin MAYÚSCULAS forzadas. Los títulos van en tipo oración.

---

## 4. Espaciado y forma

- Margen lateral de pantalla: **20dp**. Separación entre bloques: **16dp**. Padding interno de tarjeta: **20dp**.
- Radios: tarjetas **24dp**, botones y chips **cápsula (50%)**, campos **16dp**.
- Alto mínimo táctil: **48dp**.

---

## 5. Componentes (`ui/components/`)

- **Barra de secciones** (`BarraNavegacion`): cuatro secciones con ícono y nombre. La activa sube a un círculo
  de 56dp que flota sobre una muesca. Al cambiar, círculo y muesca se deslizan juntos en 340ms.
  No tiene botón de crear y se oculta en formularios.
- **MontoGrande**: etiqueta, monto y una línea de detalle. Abre Resumen, Metas, Deudas y Pagos fijos.
- **SuperficiePlana**: borde de 1dp, radio 24dp, sombra mínima solo en claro.
- **Botones**: `BotonPrincipal` (relleno `acento`), `BotonSecundario` (plano con borde), `BotonTexto`.
  Al presionar, escala 0.97.
- **Opciones / ChipSeleccion**: reparten el ancho en partes iguales. La elegida lleva fondo `seleccion` y borde.
- **CampoTexto**: etiqueta arriba, radio 16dp. El error va debajo del campo que hay que corregir
  (`ErrorDeFormulario` y `Campo`), con triángulo; solo lo que no es de un campo usa `MensajeError`.
- **DialogoApp / DialogoFecha**: superficie plana y velo de `TokensColor.velo`.
- **AccionDeFormulario**: eliminar u ocultar, en pequeño encima de "Guardar". Nunca en las listas.
- **EstadoVacio**: ícono en círculo, qué falta, para qué sirve y un botón.
- **Filas**: íconos de línea de un solo color (`icono`), sin círculo. `FilaEnlace` lleva flecha si abre algo.
  Deslizar a la izquierda borra al instante y ofrece "Deshacer".

---

## 6. Pantallas

- **Inicio**: "Tienes" con el dinero de uso diario, sin restar lo pendiente ni sumar lo ahorrado; debajo, lo que
  falta pagar y, si no alcanza, una píldora y la luz de alerta. Acciones redondas (Registrar, Pago fijo, Cuotas,
  Meta); próximos pagos en tarjetas; registros por día, sin cortes.
- **Resumen**: "Gastaste" con ingresos, gastos y balance; categorías en barras de un solo color, de mayor a menor.
  Va por mes y es solo un reporte. Nada de donas.
- **Metas**: una tarjeta por meta con barra y porcentaje, "Aportar" y "Retirar". Tocarla la edita.
  Aportar pregunta si sale del dinero diario o si ya se tenía; retirar, si vuelve al diario o si se gastó.
- **Pagos**: total al mes y dos grupos, cada uno con su "Agregar". **Cuotas**: tarjeta con barra, porcentaje, cuotas
  pagadas, lo que falta y "Pagar cuota". **Fijos**: filas con su próxima fecha. Si se pasó, "Venció el …" en negrita.
- **Nueva deuda**: meses, cuota, día y cuotas ya pagadas; el total y el porcentaje salen solos mientras se escribe.
- **Registrar**: monto centrado y teclado propio; fecha y descripción son dos botones sobre el teclado.
  Al editar se usa el teclado del sistema y aparece "Eliminar".
- **Entrada**: al abrir la app, a pantalla completa y en negro (ver §7).
- **Guía**: la primera vez que se entra a cada sección, un velo negro ilumina una parte a la vez con borde lima; una
  flecha con rizo la une a su explicación. Avance, "Siguiente" y "Saltar". Sale con los colores del modo oscuro en los dos
  modos. Se repite desde Más.

---

## 7. Movimiento

- Transiciones entre pantallas: fade + desplazamiento de 24dp, 250ms.
- **Entrada** (`ui/Entrada.kt`, unos 3 s): una línea llega desde la izquierda, le da vueltas al planeta hasta ser
  su anillo, del planeta suben las barras del logo y al lado aparece el nombre. Después se abre un círculo hacia la app.
  Solo sale al abrir la app; un toque la adelanta y el atajo "Registrar gasto" la salta.
- **Conteo** (`Conteo.kt`, 1.7 s): tras la entrada, cada cifra rueda hacia arriba dentro de su línea y se detiene
  de izquierda a derecha. No actúa con las cifras ocultas.
- La luz del fondo es estática; solo cambia de color.
- Respetar la escala de animación del sistema (0 = sin animación).

---

## 8. Calidad

- Contraste WCAG AA: 4.5:1 para texto normal y 3:1 para montos grandes, en ambos modos también sobre la luz y el vidrio.
- `contentDescription` en íconos que funcionan como botón. Los decorativos van en `null`.
- @Preview de cada componente y de Inicio, en modo claro y oscuro.
- Rendimiento: blur solo en la barra superior. Nada de blur dentro de las listas.
