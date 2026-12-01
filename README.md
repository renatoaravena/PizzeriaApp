# PizzeriaApp

Aplicación Android hecha con **Kotlin** y **Jetpack Compose** a partir del proyecto de consola de la pizzería. Permite registrar clientes, ver el menú y el inventario, registrar pedidos y generar un resumen del día.

Actividad de la Semana 6: animaciones Fade In/Out, menú desplegable y notificaciones de progreso.

## Estructura del proyecto

El proyecto está separado en tres módulos con Gradle:

```text
PizzeriaApp/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/libs.versions.toml
│
├── app/      -> pantallas (Compose), ViewModel y navegación
│   └── src/main/java/com/pizzeria/app/
│       ├── MainActivity.kt
│       └── ui/
│           ├── PizzeriaApp.kt
│           ├── PizzeriaViewModel.kt
│           ├── pantallas/
│           │   ├── InicioScreen.kt
│           │   ├── ClientesScreen.kt
│           │   ├── ProductosScreen.kt
│           │   ├── PedidosScreen.kt
│           │   └── NuevoPedidoScreen.kt
│           └── theme/
│
├── data/     -> modelos, cálculos, inventario y repositorio
│   └── src/main/java/com/pizzeria/data/
│       ├── model/
│       ├── logic/
│       └── repository/
│
└── utils/    -> validaciones, formato y manejo de errores
    └── src/main/java/com/pizzeria/utils/
```

- `app` depende de `data` y `utils`.
- `data` depende de `utils`.

## Qué se implementó

### Animaciones (Fade In / Fade Out)

- Al abrir la app se muestra una pantalla de carga y luego la pantalla de inicio aparece con fade in.
- El mensaje "Bienvenidos a la mejor pizzería de la ciudad" aparece con fade in (alpha de 0 a 1 en un segundo).
- Al cambiar de pantalla, la anterior sale con fade out y la nueva entra con fade in. Se hace con `AnimatedVisibility` en `PizzeriaApp.kt`.
- El detalle de cada pedido se muestra y se oculta con fade al tocarlo.

### Menú desplegable

- En la barra superior hay un botón (tres puntos) que abre un `DropdownMenu`.
- Tiene opciones con íconos para Inicio, Clientes, Productos, Pedidos y Nuevo pedido, más la opción Generar resumen.
- En Nuevo pedido el cliente también se elige con un `DropdownMenu`.

### Notificaciones de progreso

- El ViewModel tiene un `LiveData` con el estado de la carga (si está cargando, el mensaje y el avance).
- Mientras se cargan datos se muestra un `CircularProgressIndicator` con el mensaje y un `LinearProgressIndicator` con el avance.
- Mensajes que se muestran: "Cargando menú e inventario...", "Cargando clientes...", "Cargando pedidos...", "Generando resumen...", "Verificando inventario...", "Guardando cliente...", entre otros.
- Al terminar aparece un Snackbar con el resultado, por ejemplo "Pedido N°1005 confirmado" o "Pedido rechazado, falta: Pepperoni (4)".

### Funcionalidades que vienen del proyecto de consola

- Registro de clientes con validación de nombre, correo y teléfono chileno (se guarda como `+56 9 1234 5678`).
- No se registran clientes ni productos repetidos.
- Antes de confirmar un pedido se revisa si hay ingredientes suficientes.
- IVA del 19%, 10% de descuento con más de 3 pizzas y 15% de promoción en pizzas y bebidas entre el 1 de noviembre y el 31 de diciembre de 2026.
- Los pedidos a domicilio se asignan al repartidor disponible más cercano.
- El inventario se puede reabastecer de a 5 unidades.

## Pruebas

### Pruebas unitarias

```powershell
.\gradlew test
```

- `ValidacionesTest` (utils): 8 pruebas, todas pasan.
- `CalculosTest` (data): 7 pruebas, todas pasan.
- `PizzeriaRepositoryTest` (data): 9 pruebas, todas pasan.

### Pruebas en el emulador

Se probó en el AVD `Medium_Phone_API_37.0`:

1. Al abrir la app se ve la carga con su progreso y después el inicio con 3 clientes, 4 pedidos y "Valentina Soto" como último cliente.
2. El menú abre todas las pantallas y el cambio entre ellas se hace con fade.
3. Registrar un cliente con los campos vacíos muestra los errores. Con datos correctos se muestra el progreso y el cliente aparece primero en la lista.
4. Un pedido de 4 Pepperoni y 1 Coca-Cola da un total de $33.701 (subtotal $37.760, descuentos $9.440, IVA $5.381) y se asigna a María González.
5. Un pedido sin stock suficiente se rechaza y el inventario no cambia.
6. El botón +5 reabastece el ingrediente y el stock se actualiza.
7. Generar resumen muestra el progreso y actualiza los datos (4 clientes, 5 pedidos, último cliente "Tomas Munoz").
8. El botón atrás del teléfono vuelve al inicio en vez de cerrar la app.

### Ajustes hechos durante las pruebas

- El Snackbar se cerraba solo al limpiar el mensaje, así que ahora se muestra en otro scope.
- El teclado quedaba abierto después de registrar un cliente, ahora se quita el foco al apretar el botón.
- Compose BOM 2026.11.01 pedía compileSdk 37.1 y el SDK instalado es 37.0, por eso se usa el BOM 2026.09.00.

## Capturas

Están en la carpeta `capturas/`:

- `01_cargando_datos.png` y `02_inicio.png`: carga inicial e inicio.
- `03_menu_desplegable.png`: menú con íconos.
- `04` a `07`: registro de clientes (validación, progreso y resultado).
- `08` a `13`: nuevo pedido, progreso, detalle y pedido rechazado.
- `14` a `17`: productos, inventario y reabastecimiento.
- `18` y `19`: generar resumen.

## Cómo ejecutar

1. Abrir la carpeta `PizzeriaApp` en Android Studio.
2. Esperar que termine la sincronización de Gradle.
3. Elegir el emulador y apretar Run.

También se puede compilar desde la terminal:

```powershell
.\gradlew assembleDebug
```

## Versiones

- Android Gradle Plugin 9.5.2
- Gradle 9.9.3
- Kotlin 2.4.21
- Compose BOM 2026.09.00
- compileSdk y targetSdk 37, minSdk 26

## Notas

- Los datos se guardan en memoria, así que cada vez que se abre la app parte con los datos de ejemplo.
- Los `delay()` del repositorio simulan que la carga demora, para que se alcance a ver la barra de progreso.
