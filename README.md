# PizzeriaApp

## Qué es la app

PizzeriaApp es una aplicación Android para administrar una pizzería y para que sus clientes sigan sus pedidos. Tiene dos tipos de usuario:

- **Personal de la pizzería:** toma pedidos, administra clientes, despacha con repartidores, controla el inventario y revisa el registro de eventos.
- **Clientes:** ven el estado de sus pedidos en tiempo real, su historial y las promociones vigentes.

Está hecha con **Kotlin**, **Jetpack Compose** y **Material Theme 3**, sigue la arquitectura **MVVM** y usa **WorkManager** para el trabajo en segundo plano.

## Cuentas de prueba

| Rol | Correo | Contraseña |
|---|---|---|
| Personal | `admin@pizzeria.cl` | `Pizza2026` |
| Personal | `caja@pizzeria.cl` | `Caja2026` |
| Cliente | `camila.rojas@correo.cl` | `Cliente2026` |
| Cliente | `diego.fuentes@correo.cl` | `Cliente2026` |
| Cliente sin contraseña | `valentina.soto@correo.cl` | se crea con "¿Olvidaste tu contraseña?" |

Un cliente registrado desde la pantalla Clientes también puede crear su contraseña con la recuperación, usando su correo.

## Cómo funciona

### Acceso seguro

- Las contraseñas se guardan con **PBKDF2 (HMAC-SHA256)** y una sal aleatoria por cuenta; nunca en texto plano. La comparación se hace en tiempo constante.
- Tres intentos fallidos bloquean la cuenta por 30 segundos.
- El mensaje de error es el mismo si el correo no existe o si la contraseña es incorrecta, para no revelar qué cuentas existen.
- **Recuperación de contraseña:** se pide un código de 6 dígitos que llega como notificación (simula el correo). El código vence a los 10 minutos y admite 3 intentos. La nueva contraseña debe tener al menos 8 caracteres con letras y números.
- Cada pantalla interna revisa la sesión y el rol: sin sesión se vuelve al ingreso. Un enlace `pizzeria://pedido/{id}` abierto sin sesión pide ingresar y luego abre ese pedido.

### Pantallas del personal

Cada sección es una Activity distinta y se navega entre ellas con intents explícitos.

| Pantalla | Qué se hace ahí |
|---|---|
| Inicio | Resumen del día (clientes, pedidos, ventas, promoción, stock bajo, última sincronización) y accesos a cada sección. Botón Salir. |
| Pedidos | Búsqueda por cliente, teléfono o número; filtros por estado (con la cantidad de cada uno) y por tipo de entrega; orden por fecha, total o cliente. Cada pedido muestra el avance del repartidor y permite avanzar el estado, cancelar o eliminar con confirmación. Exportar genera un CSV. |
| Nuevo pedido | Cliente (con sus preferencias de compra a la vista), pizzas por **tamaño** (Personal, Mediana, Familiar) con sus **ingredientes**, bebidas y extras, **preferencias de entrega** (domicilio o retiro, lo antes posible u hora programada, indicaciones) y notas. Se valida todo mientras se llena: stock, horario, dirección y largo de los textos. |
| Detalle del pedido | Productos con ingredientes, totales, repartidor y progreso de la entrega en tiempo real. Permite editar notas y entrega mientras está en preparación, eliminar, compartir, llamar y ver el **historial** del pedido con notas que se pueden agregar, editar y borrar. |
| Clientes | Registro y edición con nombre, teléfono, correo, dirección y **preferencias de compra**. Lista con búsqueda, filtro por tipo de entrega, orden y el historial de pedidos de cada cliente. Eliminar pide confirmación y no se permite si tiene pedidos activos. |
| Repartidores | Ordenados por distancia, con su estado, el pedido que llevan y el avance de la entrega. |
| Productos | Menú agrupado por **categoría** (pizzas, bebidas, extras) con precios por tamaño, e inventario con reabastecimiento. |
| Registro de eventos | Todo lo que ocurre: pedidos creados, editados y eliminados, cambios de estado, clientes, inventario, notas, notificaciones, sesiones y sincronizaciones, con fecha, hora y autor. Filtros por tipo (varios a la vez), período (hoy, 7 días, 30 días, todo), texto y orden. Se puede exportar. |

### Portal del cliente

- Pedidos en curso con su estado y el avance del repartidor en tiempo real.
- Historial de pedidos filtrado por entregados o cancelados, con la línea de tiempo de cada uno.
- Tarjeta con la promoción vigente y las preferencias registradas del cliente.

### Ciclo de un pedido

1. Al confirmar un pedido se descuentan los ingredientes del inventario.
2. Retiro en el local: queda **Listo** y pasa a **Entregado** cuando el cliente lo retira.
3. Domicilio: se asigna el repartidor disponible más cercano y queda **En camino**. Si no hay repartidores libres, queda **En preparación** hasta despacharlo.
4. Hora programada: queda **En preparación** hasta despacharlo y se avisa 10 minutos antes de la hora.
5. Se puede **cancelar** mientras no salga del local (los ingredientes vuelven al inventario) y **eliminar** si está en preparación o terminado. El historial siempre se conserva.

Precios: la pizza Mediana usa el precio base, la Personal un 75% y la Familiar un 135%. Se aplica IVA del 19%, 10% de descuento con más de 3 pizzas y 15% de promoción en pizzas y bebidas hasta el 31-12-2026.

### Notificaciones automáticas

| Condición | Aviso |
|---|---|
| Se registra un pedido para preparar | Pedido recibido, con el tipo de entrega |
| Un pedido de retiro queda listo | Pedido listo para retirar |
| El pedido sale a reparto | Pedido en camino, con el repartidor y la dirección |
| El repartidor lleva el 75% del recorrido | Pedido próximo a ser entregado |
| El repartidor llega o el personal marca la entrega o el retiro | Pedido entregado |
| Se cancela un pedido | Pedido cancelado |
| Un pedido lleva 10 minutos en preparación | Alerta de pedido demorado (solo si sigue en preparación) |
| Faltan 10 minutos para una entrega programada | Recordatorio de entrega (solo si el pedido sigue activo) |
| Un pedido deja ingredientes bajo el mínimo | Alerta de stock bajo |
| Un cliente ingresa durante la promoción | Promoción personalizada |
| Se solicita recuperar la contraseña | Código de verificación |
| El teléfono se conecta a Wi-Fi | Pedidos sincronizados |

Las notificaciones usan canales separados (pedidos, alertas, promociones, seguridad, conexión y seguimiento) y al tocarlas abren el pedido correspondiente.

### Trabajo en segundo plano

- **Seguimiento de entregas (Service en primer plano, tipo `dataSync`).** Simula el recorrido del repartidor y actualiza el avance cada segundo en todas las pantallas. Si Android no permite iniciarlo porque la app ya está en segundo plano, el seguimiento pasa a un **Worker urgente** de WorkManager, se registra en el historial y se avisa al usuario con una notificación. Si el sistema corta el Service por tiempo (`onTimeout`), las entregas pendientes también pasan al Worker.
- **Sincronización por Wi-Fi.** Un Broadcast Receiver la hace al instante mientras la app está abierta, y un **Worker periódico** con la restricción de red sin costo la repite cada 15 minutos aunque Android haya cerrado el proceso de la app.
- **Recordatorios y alertas.** Se programan con WorkManager al crear o editar un pedido y, al cumplirse el plazo, revisan si la condición sigue vigente antes de avisar.
- **Pedidos para otras apps (Content Provider).** `content://com.pizzeria.app.pedidos/pedidos`, protegido con el permiso de firma `com.pizzeria.app.permission.ACCESO_PEDIDOS`.

### Animaciones

- Transición con fundido (fade in/out) al abrir y cerrar cada pantalla.
- Fundido entre los pasos de ingreso y recuperación de contraseña.
- Los elementos de las listas aparecen y desaparecen con fundido al filtrar, ordenar o eliminar.
- Paneles que se despliegan con fundido: historial de clientes, filtros por tipo, mensajes de error, promociones y totales.
- Las etiquetas de estado cambian con fundido cruzado y la barra de avance del repartidor se mueve de forma continua.

### Manejo de errores

- Las validaciones se muestran mientras se escribe y los botones solo se activan con datos válidos.
- Las operaciones del repositorio devuelven `Resultado` (éxito o error con mensaje); las excepciones inesperadas se capturan en los ViewModels y se informan con un mensaje sin cerrar la app.
- Las acciones que no se pueden deshacer piden confirmación.
- Intents sin una app que los reciba, notificaciones desactivadas (el código de verificación se muestra en pantalla) e inicio del Service desde segundo plano tienen su alternativa.

### Optimización

- R8 reduce y optimiza el código y elimina recursos sin uso en el APK de release.
- Las listas usan `LazyColumn` con claves estables y tipos de contenido.
- Los ViewModels solo recalculan cuando cambia el repositorio o el filtro, y los estados se leen con `collectAsStateWithLifecycle`.
- El repositorio es compartido y seguro entre hilos; las tareas largas usan corrutinas y WorkManager.

### Arquitectura

- Las pantallas de Compose solo muestran datos y avisan lo que hace el usuario.
- Los ViewModels preparan los datos, validan formularios y piden el trabajo en segundo plano a través de la interfaz `TareasSegundoPlano`, así se pueden probar sin Android.
- Los repositorios (`PizzeriaRepository` y `AutenticacionRepository`) guardan los datos y el historial.
- La lógica de negocio usa estructuras de control y colecciones de Kotlin (`filter`, `groupBy`, `sortedWith`, `associateWith`, `when`, clases selladas y enums).

## Dónde encontrar cada cosa

El proyecto tiene tres módulos: `app` usa `data` y `utils`, y `data` usa `utils`.

```text
PizzeriaApp/
├── app/src/
│   ├── main/
│   │   ├── AndroidManifest.xml          Activities, Service, Provider, permisos y enlace pizzeria://
│   │   └── kotlin/com/pizzeria/app/
│   │       ├── PizzeriaApplication.kt   repositorios compartidos, canales y trabajo periódico
│   │       ├── activity/                una Activity por pantalla y la revisión de sesión
│   │       ├── ui/pantallas/            diseño de cada pantalla en Compose
│   │       ├── ui/componentes/          barra superior, filtros, diálogos, progreso y entrega
│   │       ├── viewmodel/               ViewModels y modelos listos para mostrar
│   │       ├── service/                 SeguimientoPedidoService y el recorrido del repartidor
│   │       ├── worker/                  seguimiento, sincronización y recordatorios
│   │       ├── receiver/                ConectividadReceiver
│   │       ├── provider/                PedidosProvider y exportación CSV
│   │       └── util/                    intents, notificaciones y tareas en segundo plano
│   ├── test/                            pruebas de los ViewModels
│   └── androidTest/                     pruebas en el emulador y capturas
├── data/src/main/kotlin/com/pizzeria/data/
│   ├── model/                           Cliente, Producto, Pizza, Pedido, Entrega, Actividad, Cuenta
│   ├── logic/                           totales, inventario, filtros y reglas de entrega
│   └── repository/                      repositorios en memoria y datos iniciales
├── utils/src/main/kotlin/com/pizzeria/utils/
│                                        validaciones, seguridad de contraseñas, formatos y Resultado
├── apk/                                 APK de release instalable
├── capturas/                            pantallas en teléfono vertical, horizontal y tablet
└── reportes/                            reportes HTML de las pruebas
```

| Si buscas... | Está en |
|---|---|
| Ingreso y recuperación | `activity/LoginActivity.kt`, `ui/pantallas/AccesoScreen.kt`, `viewmodel/AccesoViewModel.kt` y `data/.../repository/AutenticacionRepositoryMemoria.kt` |
| Hash de contraseñas | `utils/.../Seguridad.kt` |
| Formulario de pedido | `ui/pantallas/NuevoPedidoScreen.kt` y `viewmodel/NuevoPedidoViewModel.kt` |
| Filtros y orden | `data/.../logic/Filtros.kt` |
| Registro de eventos | `ui/pantallas/ActividadScreen.kt` y `viewmodel/ActividadViewModel.kt` |
| Portal del cliente | `ui/pantallas/PortalClienteScreen.kt` y `viewmodel/PortalClienteViewModel.kt` |
| Seguimiento de entregas | `service/SeguimientoPedidoService.kt`, `service/RutaEntrega.kt` y `worker/SeguimientoWorker.kt` |
| Recordatorios y alertas | `worker/RecordatorioWorker.kt` y `util/TareasAndroid.kt` |
| Sincronización | `receiver/ConectividadReceiver.kt` y `worker/SincronizacionWorker.kt` |
| Animaciones | `ui/componentes/Componentes.kt` y `activity/Contenido.kt` |
| Datos de ejemplo | `data/.../repository/DatosIniciales.kt` |

## Pruebas

| Módulo | Qué se prueba |
|---|---|
| `utils` | Validaciones, formatos, hash de contraseñas y códigos |
| `data` | Repositorio (CRUD de clientes, pedidos y notas, historial), autenticación, filtros, entregas y cálculos |
| `app` (unitarias) | ViewModels de acceso, clientes, nuevo pedido, pedidos, registro de eventos y portal |
| `app` (emulador) | Ingreso y recuperación, formularios, intents, Content Provider, Service, Workers, Receiver, adaptación a tamaños y recorrido completo |

Los reportes están en `reportes/` (abrir `index.html` de cada carpeta): `unitarias_utils`, `unitarias_data`, `unitarias_app` e `instrumentadas_emulador`.

Para ejecutarlas:

```powershell
.\gradlew test
```

```powershell
.\gradlew connectedDebugAndroidTest
```

## Capturas

`capturas/` tiene las mismas pantallas en tres tamaños, generadas por `CapturasPantallaTest` en el emulador:

- `telefono_vertical/`: 1080 x 2400
- `telefono_horizontal/`: 2400 x 1080
- `tablet/`: 1600 x 2560

Cada carpeta incluye ingreso, recuperación, inicio, pedidos, nuevo pedido, detalle, clientes, productos, repartidores, registro de eventos y portal del cliente. `telefono_vertical/12_notificaciones.png` muestra las alertas automáticas.

## Cómo ejecutar

1. Abrir la carpeta `PizzeriaApp` en Android Studio y esperar la sincronización de Gradle.
2. Elegir un emulador o un teléfono con Android 8 o superior y apretar Run.
3. Aceptar el permiso de notificaciones e ingresar con una de las cuentas de prueba.

Para instalar el APK sin Android Studio: `apk/PizzeriaApp-3.0.apk`.

## Versiones

- Android Gradle Plugin 9.5.2, Gradle 9.9.3, Kotlin 2.4.21
- Compose BOM 2026.09.00, WorkManager 2.12.0
- compileSdk y targetSdk 37, minSdk 26

Los datos se guardan en memoria, así que la app parte con los datos de ejemplo cada vez que se abre.
