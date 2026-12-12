# PizzeriaApp

## Qué es la app

PizzeriaApp es una aplicación Android para administrar una pizzería. Permite:

- tomar pedidos para retiro en el local o despacho a domicilio,
- seguir cada pedido hasta que se entrega,
- registrar clientes,
- ver los repartidores disponibles,
- revisar el menú y el inventario de ingredientes.

Está hecha con **Kotlin**, **Jetpack Compose** y **Material Theme 3**, y sigue la arquitectura **MVVM**.

## Cómo funciona

### Pantallas

Cada sección de la app es una Activity distinta y se navega entre ellas con intents explícitos.

| Pantalla | Qué se hace ahí |
|---|---|
| Inicio | Muestra el logo, un resumen del día (clientes, pedidos, total vendido) y los botones a cada sección. |
| Pedidos | Lista de pedidos con el cliente y su estado. Cada pedido tiene un botón para avanzar el estado y otro para cancelarlo. El botón Exportar genera un CSV con todos los pedidos. |
| Nuevo pedido | Se elige el cliente y los productos y, si se quiere, se agregan notas. El formulario se valida mientras se llena: cliente obligatorio, al menos un producto, stock suficiente y notas de máximo 120 caracteres. Los totales se calculan en el momento y el botón Confirmar solo se activa si el pedido es válido. |
| Detalle del pedido | Muestra los productos, los totales, el repartidor y las notas. Permite compartir el pedido o llamar al cliente. |
| Clientes | Formulario de registro que valida nombre, teléfono móvil chileno y correo mientras se escribe, y debajo la lista de clientes. |
| Repartidores | Repartidores ordenados por distancia, con su estado y el pedido que llevan. |
| Productos | Menú con precios y el inventario, con un botón para reabastecer cada ingrediente. |

### Ciclo de un pedido

1. Al confirmar un pedido se descuentan los ingredientes del inventario.
2. Si el cliente retira en el local, el pedido queda **Listo**. Cuando el cliente lo retira, se marca como **Entregado**.
3. Si es a domicilio, se asigna el repartidor disponible más cercano y el pedido queda **En camino**. Si no hay repartidores libres, queda **En preparación** hasta que se despache desde la lista de pedidos.
4. Un pedido se puede **cancelar** mientras no haya salido del local. Al cancelarlo, los ingredientes vuelven al inventario.

Precios:

- Se aplica un IVA del 19%.
- Hay un 10% de descuento al llevar más de 3 pizzas.
- Hay un 15% de promoción en pizzas y bebidas hasta el 31-12-2026.

### Lo que pasa en segundo plano

- **Seguimiento de entregas (Service).**
  - Cuando un pedido sale a domicilio, se notifica "Pedido N° en camino".
  - Si nadie lo marca como entregado, a los 15 segundos se da por entregado y se notifica "Pedido N° entregado".
  - Es un servicio en primer plano, así que sigue funcionando aunque se salga de la app.
- **Conexión a Wi-Fi (Broadcast Receiver).**
  - Cuando el teléfono se conecta a una red Wi-Fi, la app sincroniza los pedidos activos y avisa con una notificación.
  - El receiver se registra en código con un `IntentFilter`, porque desde Android 7 los receivers del manifiesto ya no reciben estos eventos.
- **Pedidos para otras apps (Content Provider).**
  - Los pedidos se pueden leer desde `content://com.pizzeria.app.pedidos/pedidos`.
  - Para leerlos se necesita el permiso `com.pizzeria.app.permission.ACCESO_PEDIDOS`, que solo tienen las apps firmadas por el mismo desarrollador.
  - El botón Exportar de la pantalla Pedidos usa este mismo Provider.

### Intents con otras apps

- **Compartir:** envía el resumen del pedido o el CSV por correo, mensajería u otra app (`ACTION_SEND`).
- **Llamar:** abre el marcador con el número del cliente o del repartidor (`ACTION_DIAL`).
- **Enlace externo:** `pizzeria://pedido/1005` abre directamente el detalle de ese pedido. El texto que se comparte incluye este enlace.
- **Notificaciones:** al tocar una notificación se abre el detalle del pedido.

### Arquitectura

- Las pantallas solo muestran datos y avisan lo que hace el usuario.
- Los ViewModels preparan los datos y validan los formularios.
- El repositorio guarda los datos.
- Los ViewModels, el Service, el Receiver y el Provider usan la interfaz `PizzeriaRepository`, sin depender de cómo se guardan los datos.
- Cuando algo cambia, por ejemplo cuando el Service entrega un pedido, todas las pantallas abiertas se actualizan solas.

## Dónde encontrar cada cosa

El proyecto tiene tres módulos: `app` usa `data` y `utils`, y `data` usa `utils`.

```text
PizzeriaApp/
├── app/
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml        Activities, Service, Provider, permisos y enlace pizzeria://
│       │   ├── res/drawable/              logo e íconos
│       │   └── kotlin/com/pizzeria/app/
│       │       ├── PizzeriaApplication.kt     repositorio compartido, canales de notificación y registro del receiver
│       │       ├── activity/                  una Activity por pantalla
│       │       ├── ui/pantallas/              diseño de cada pantalla en Compose
│       │       ├── ui/componentes/            barra superior, etiquetas de estado y diálogo de cancelación
│       │       ├── ui/theme/                  colores (azul marino y rojo ladrillo) y tipografía
│       │       ├── viewmodel/                 ViewModels y datos listos para mostrar
│       │       ├── service/                   SeguimientoPedidoService
│       │       ├── receiver/                  ConectividadReceiver
│       │       ├── provider/                  PedidosProvider, su contrato y la exportación a CSV
│       │       └── util/                      intents, notificaciones y enlaces
│       ├── test/                      pruebas de los ViewModels
│       └── androidTest/               pruebas en el emulador
│
├── data/src/main/kotlin/com/pizzeria/data/
│   ├── model/                         Cliente, Producto, Pedido, Repartidor
│   ├── logic/                         cálculo de totales, inventario y registro
│   └── repository/                    PizzeriaRepository, su implementación en memoria y los datos iniciales
│
├── utils/src/main/kotlin/com/pizzeria/utils/
│                                      validaciones, formato de montos y Resultado
│
└── capturas/                          capturas de la app funcionando
```

| Si buscas... | Está en |
|---|---|
| La pantalla de inicio | `activity/MainActivity.kt` y `ui/pantallas/InicioScreen.kt` |
| El formulario de pedido y sus validaciones | `ui/pantallas/NuevoPedidoScreen.kt` y `viewmodel/RegistroViewModel.kt` |
| La lista de pedidos | `ui/pantallas/PedidosScreen.kt` y `viewmodel/PedidosViewModel.kt` |
| Las notificaciones de entrega | `service/SeguimientoPedidoService.kt` y `util/Notificaciones.kt` |
| La sincronización por Wi-Fi | `receiver/ConectividadReceiver.kt` |
| La exportación de pedidos | `provider/PedidosProvider.kt` y `provider/ExportarPedidos.kt` |
| Compartir, llamar y abrir pantallas | `util/Intents.kt` |
| El enlace `pizzeria://` | `util/Enlaces.kt` y el `intent-filter` de `DetallePedidoActivity` en el manifiesto |
| Los colores | `ui/theme/Color.kt` |
| Precios, descuentos e IVA | `data/.../logic/Calculos.kt` |
| Los datos de ejemplo | `data/.../repository/DatosIniciales.kt` |

### Capturas

| Archivo | Muestra |
|---|---|
| `01_inicio`, `02_horizontal_inicio` | Inicio en vertical y en horizontal |
| `03_pedidos` | Lista de pedidos |
| `04` a `06` | Nuevo pedido: vacío, sin stock y listo para confirmar |
| `07_detalle_en_camino` | Detalle de un pedido despachado |
| `08`, `09` | Notificaciones de pedido en camino y entregado |
| `10_notif_wifi` | Notificación al conectarse a Wi-Fi |
| `11_deeplink` | Pedido abierto desde el enlace `pizzeria://` |
| `12_compartir`, `13_exportar` | Compartir un pedido y exportar la lista |
| `14`, `15` | Clientes y validación del formulario |
| `16`, `17` | Repartidores y productos |

## Cómo ejecutar

1. Abrir la carpeta `PizzeriaApp` en Android Studio y esperar la sincronización de Gradle.
2. Elegir un emulador o un teléfono con Android 8 o superior y apretar Run.
3. Al abrir la app por primera vez, aceptar el permiso de notificaciones.

Para correr las pruebas, las del computador se ejecutan con:

```powershell
.\gradlew test
```

Y las del emulador, con el emulador abierto:

```powershell
.\gradlew connectedDebugAndroidTest
```

## Versiones

- Android Gradle Plugin 9.5.2, Gradle 9.9.3, Kotlin 2.4.21
- Compose BOM 2026.09.00
- compileSdk y targetSdk 37, minSdk 26

Los datos se guardan en memoria, así que la app parte con los datos de ejemplo cada vez que se abre.
