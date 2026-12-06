# AGENTS.md — Donas Don Donnet

Guía oficial de arquitectura, estilo de código, diseño visual y flujo de trabajo para el equipo de desarrollo y asistentes de IA del proyecto **Donas Don Donnet** (CETI — Desarrollo para Dispositivos Móviles II).

---

## 1. Resumen del Proyecto

- **Aplicación**: App móvil nativa Android con **Jetpack Compose** para la venta artesanal de donas gourmet y café (*Donas Don Donnet*).
- **Roles de usuario**:
  - **Cliente (`CUSTOMER`)**: Exploración de catálogo, historias en video, personalización de pedidos, carrito y checkout con escaneo de cupones QR, rastreo en mapa con ruta, sistema de recompensas **Don Club** y función *Shake to Surprise* (al alcanzar 5,000 puntos).
  - **Personal / Administrador (`STAFF` / `ADMIN`)**: Gestión de pedidos por turno y cambio de estados, evidencia fotográfica de entregas, administración de inventario y catálogo (fotos con cámara), envío de promociones push (FCM) y reclamo de artículos gratuitos mensuales de empleado.
- **Entorno de desarrollo oficial**:
  - **Android Studio**: `2026.2.2` (`AI-262.10968.63.2622.17032966`) o superior.
  - **AGP / Gradle / Kotlin / JDK**: AGP `9.5.3` · Gradle `9.6.0` · Kotlin `2.5.0` · JDK `25` (Gradle Daemon) · `compileSdk/targetSdk 37`, `minSdk 24`.
- **Stack técnico**:
  - **UI**: Kotlin + Jetpack Compose + Material Design 3 + Navigation Compose (rutas fuertemente tipadas).
  - **Arquitectura**: MVVM + Clean-lite por capas (*layer-first*) dentro del módulo `:app`.
  - **Inyección de dependencias**: **Koin**.
  - **Persistencia local**: Room Database (15 entidades) + Jetpack DataStore (Preferences).
  - **Backend remoto**: Firebase (Authentication, Cloud Firestore, Cloud Storage y Cloud Messaging / FCM).
  - **Hardware y APIs nativas**: OpenStreetMap (`osmdroid`, open-source sin API Key) + FusedLocationProviderClient, CameraX + FileProvider, ML Kit Barcode Scanning, AndroidX Media3 / ExoPlayer + MediaPlayer, AlarmManager / WorkManager, NotificationManager (Channels) y SensorManager (Acelerómetro + Sensor de luz ambiental Lux).

---

## 2. Arquitectura y División Frontend / Backend

Todo el proyecto vive dentro del módulo `:app` bajo el paquete base `com.example.donasdondonnet`, organizado por capas (*layer-first*) con una frontera estricta entre **Frontend** y **Backend interno**:

```text
com.example.donasdondonnet/
├── ui/                  # FRONTEND (Jetpack Compose, ViewModels, navegación, tema)
│   ├── theme/
│   ├── components/
│   ├── navigation/
│   └── screens/
│       ├── auth/
│       ├── customer/    # home, menu, cart, tracking, loyalty, profile
│       └── staff/       # orders, inventory, promotions, profile
├── domain/              # BACKEND: Modelos puros, interfaces de repositorios y reglas de negocio
│   ├── model/
│   ├── repository/
│   └── usecase/
├── data/                # BACKEND: Room, DataStore, Firebase, mappers e implementaciones
│   ├── local/           # database, entity, dao, datastore
│   ├── remote/          # firebase, dto
│   ├── mapper/
│   └── repository/
├── core/                # BACKEND: Hardware y servicios nativos de Android
│   ├── alarms/
│   ├── notifications/
│   ├── camera/
│   ├── media/
│   ├── location/
│   └── sensors/
└── di/                  # CONEXIÓN: Módulos de Koin
```

### Reglas estrictas de dependencia entre capas

| Capa | Puede importar / usar | NO debe importar / usar |
| :--- | :--- | :--- |
| `ui/` (Frontend) | `domain/` (`model`, `usecase`, `repository` interfaces), `ui/theme`, `ui/components` | `data/` (`Entity`, `Dao`, `Dto`, Firebase SDK, Room), lógica pesada en Composables |
| `domain/` (Backend lógico) | Solo Kotlin estándar y Coroutines (`Flow`) | Android SDK (`Context`, `View`), Room, Firebase, Compose |
| `data/` (Backend datos) | `domain/`, Room, DataStore, Firebase SDK | `ui/`, Composables, `ViewModel` |
| `core/` (Backend nativo) | Android SDK, CameraX, ML Kit, Media3, Maps, `domain/` | `ui/` pantallas, `Dao` directo |
| `di/` (Koin) | Todas las capas para cablear dependencias | Lógica de negocio o UI |

> **Regla de trabajo en paralelo**: Gracias a que `domain/repository/` define interfaces, quienes trabajen en **Frontend** pueden construir pantallas con datos simulados o previews sin quedar bloqueados mientras el equipo de **Backend** termina Room y Firebase.

---

## 3. Convenciones de Idioma y Nomenclatura

- **Código en inglés**: Nombres de paquetes, clases, funciones, propiedades, entidades de Room, columnas SQLite, colecciones de Firestore y nombres de recursos (`ic_donut_logo`, `cart_confirm_button`).
- **Textos de UI y documentación en español (`es-MX`)**: Todos los textos visibles al usuario (en `res/values/strings.xml`), notificaciones, mensajes de error amigables, `AGENTS.md` y los `README.md`.
- **Prohibido texto visible hardcodeado**: Todo texto de la interfaz debe vivir en `strings.xml` (excepto datos dinámicos provenientes del modelo/base de datos).

### Convención de nombres de archivos

| Tipo | Sufijo / Patrón | Ejemplo |
| :--- | :--- | :--- |
| Pantalla Compose | `<Nombre>Screen.kt` | `MenuScreen.kt` |
| ViewModel | `<Nombre>ViewModel.kt` | `MenuViewModel.kt` |
| Estado de UI | `<Nombre>UiState.kt` | `MenuUiState.kt` |
| Entidad Room | `<Nombre>Entity.kt` | `ProductEntity.kt` |
| DAO Room | `<Nombre>Dao.kt` | `ProductDao.kt` |
| DTO Firebase | `<Nombre>Dto.kt` | `ProductDto.kt` |
| Mapper | `<Nombre>Mapper.kt` | `ProductMapper.kt` |
| Interfaz repositorio | `<Nombre>Repository.kt` | `OrderRepository.kt` |
| Implementación repo | `<Nombre>RepositoryImpl.kt` | `OrderRepositoryImpl.kt` |
| Caso de uso | `<Verbo><Objeto>UseCase.kt` | `RedeemRewardUseCase.kt` |
| Módulo Koin | `<Capa>Module.kt` | `DatabaseModule.kt` |

---

## 4. Guía de Estilo — Frontend (Jetpack Compose & Material 3)

### 4.1 Sistema de Diseño y Paleta de Colores

La app soporta **Tema Claro**, **Tema Oscuro** (cumpliendo contraste accesible **WCAG**) y **cambio automático por sensor de luz ambiental (Lux)**.

#### Tema Claro (Paleta oficial del documento de diseño)
- `DonutPrimary = Color(0xFFD81B60)` — Fresa / Rosa cálido (acción principal y glaseado).
- `DonutSecondary = Color(0xFFFFB300)` — Amarillo dorado / Masa horneada (acentos, puntos y badges).
- `DonutTertiary = Color(0xFF4E342E)` — Café / Chocolate artesanal (textos fuertes, encabezados y contraste).
- `DonutBackground = Color(0xFFFFF8E1)` — Crema suave / Vainilla (fondo principal).
- `DonutSurface = Color(0xFFFFFFFF)` — Blanco limpio (tarjetas de producto y contenedores).

#### Tema Oscuro (Inspirado en los mockups de interfaz)
- Fondo principal espresso / chocolate muy oscuro (`#1C1412` / `#241A17`).
- Superficies de tarjetas en marrón cacao elevado (`#2E211D` / `#382924`) con bordes sutiles cálidos.
- Acentos en caramelo / durazno horneado (`#E8965A` / `#FFB300`) para botones primarios (CTA) y rosa glaseado suave (`#F48FB1` / `#FFD1DC`) para insignias, avatares y estados destacados.
- Textos sobre oscuro en crema cálido (`#FFF8E1`) y arena suave (`#D7CCC8`) garantizando legibilidad WCAG.

#### Reglas de theming
- Nunca usar colores literales (`Color(0xFF...)`) dentro de las pantallas; consumir siempre `MaterialTheme.colorScheme.*` y tokens definidos en `ui/theme/`.
- El modo de tema se guarda en DataStore con 3 valores: `LIGHT`, `DARK`, `AUTO_LUX`.
- Cuando el modo sea `AUTO_LUX`, el sensor de luz en `core/sensors/` aplicará histéresis (umbral con margen y debounce) para evitar parpadeos entre tema claro y oscuro.

### 4.2 Patrón de Pantallas y Estado (MVVM + UDF)

1. **Separar Route vs Screen**:
   - `<Feature>Route(...)`: obtiene el `ViewModel` con Koin (`koinViewModel()`), recolecta el estado con `collectAsStateWithLifecycle()` y conecta navegación/eventos.
   - `<Feature>Screen(uiState, onAction, ...)`: Composable **stateless** (sin `ViewModel`), fácil de probar y previsualizar.
2. **Un solo `UiState` inmutable**:
   - Usar `data class` con propiedades `val` y listas inmutables.
   - Exponer siempre `StateFlow<UiState>` desde el `ViewModel` (`private val _uiState = MutableStateFlow(...)`).
   - Eventos de un solo disparo (navegar, mostrar Snackbar, reproducir jingle, abrir cámara) mediante `SharedFlow` o `Channel` consumido con `LaunchedEffect`.
3. **Composables limpios**:
   - Sin lógica de negocio, sin llamadas a Room/Firebase y sin cálculos complejos de dominio dentro del `@Composable`.
   - Todo componente reutilizable recibe `modifier: Modifier = Modifier` como primer parámetro opcional.
   - Agregar `@Preview(name = "Light")` y `@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)` en pantallas y componentes clave.
4. **Edge-to-Edge y Navegación**:
   - Respetar siempre `innerPadding` de `Scaffold` y los `WindowInsets` (status bar, navigation bar e IME/teclado).
   - Usar **Navigation Compose con rutas tipadas** (`@Serializable` data objects/classes) separando los grafos de **Auth**, **Cliente** (BottomBar: *Inicio, Menú, Carrito, Premios*) y **Personal/Admin** (BottomBar: *Pedidos, Inventario, Perfil*).

---

## 5. Guía de Estilo — Backend Interno (`domain`, `data`, `core`, `di`)

### 5.1 Modelo Relacional en Room (15 Entidades obligatorias)

Todas las entidades en `data/local/entity/` deben respetar las 15 tablas y sus llaves foráneas definidas en el documento de diseño:

1. `users`: `id`, `name`, `email`, `passwordHash`, `phone`, `role`, `isActive`, `createdAt`
2. `customer_profiles`: `userId` (PK/FK -> `users.id`), `loyaltyPoints`
3. `employee_profiles`: `userId` (PK/FK -> `users.id`), `employeeCode`, `hireDate`, `monthlyFreeLimit`
4. `categories`: `id`, `name`
5. `products`: `id`, `categoryId` (FK -> `categories.id`), `title`, `description`, `price`, `stock`, `imageUrl`, `isActive`, `isRewardEligible`
6. `seasons`: `id`, `name`, `startDate`, `endDate`
7. `product_seasons`: `productId`, `seasonId` (PK compuesta M:N)
8. `coupons`: `id`, `customerId` (FK -> `customer_profiles.userId`), `qrCode`, `discountPercentage`, `issuedAt`, `expirationDate`, `redeemedAt`
9. `orders`: `id`, `userId`, `couponId` (UNIQUE + FK compuesta `(couponId, userId) -> (coupons.id, coupons.customerId)`), `fulfillmentType`, `businessDate`, `orderNumber`, `createdAt`, `status`, `estimatedReadyAt`, `preparedBy`, `subtotal`, `discountAmount`, `totalAmount`, `deliveryAddress`, `deliveryLat`, `deliveryLng`
10. `order_items`: `id`, `orderId`, `productId`, `quantity`, `unitPrice`
11. `order_status_history`: `id`, `orderId`, `status`, `changedBy`, `changedAt`
12. `loyalty_settings`: `id`, `pointsPerCurrencyUnit`, `pointsToRedeem`
13. `reward_redemptions`: `id`, `customerId`, `productId`, `pointsSpent`, `redeemedAt`, `attendedBy`
14. `loyalty_transactions`: `id`, `customerId`, `orderId`, `redemptionId`, `points`, `type`, `createdAt`
15. `employee_free_claims`: `id`, `employeeId`, `productId`, `claimDate`, `claimedAt`

### 5.2 Reglas de Persistencia, Firebase y Coroutines

- **Offline-first**: Room es la fuente de verdad local para lectura reactiva (`Flow<List<...>>`). Los repositorios en `data/repository/` sincronizan con Cloud Firestore y actualizan la caché local.
- **DataStore** solo para preferencias ligeras (sesión actual, rol activo, configuración de tema `LIGHT/DARK/AUTO_LUX`, estado de onboarding).
- **Mappers explícitos**: Nunca pasar `@Entity` de Room ni `Dto` de Firebase hacia `ui/`. Usar funciones de extensión en `data/mapper/`.
- **Coroutines**:
  - Operaciones de red/disco/base de datos siempre `suspend` o `Flow` fuera del hilo principal (`Dispatchers.IO` cuando aplique).
  - Nunca usar `GlobalScope` ni `runBlocking` en código de producción.
  - Manejo explícito de errores (`Result<T>` o `sealed interface` de resultados) con mensajes claros para el usuario.
- **Seguridad**:
  - Nunca guardar contraseñas en texto plano; delegar autenticación real a Firebase Auth (y almacenar solo metadatos/hashes cuando aplique localmente).
  - Validar en lógica de negocio (`domain/usecase/`) la propiedad de cupones, el umbral de **5,000 puntos** para *Shake to Surprise*, stock disponible y límite mensual gratuito del personal.

### 5.3 Hardware y Servicios Nativos (`core/`)

- Encapsular cada API nativa (CameraX, ML Kit, Media3, Maps/Location, AlarmManager/WorkManager, NotificationManager/FCM, SensorManager) en clases dedicadas dentro de `core/`.
- Liberar siempre recursos ligados al ciclo de vida (desregistrar `SensorEventListener`, liberar `ExoPlayer` / `MediaPlayer`, detener actualizaciones de ubicación) para evitar fugas de memoria y consumo de batería.
- Manejar permisos en tiempo de ejecución (Cámara, Ubicación, Notificaciones en Android 13+, Alarmas exactas si aplica) con estados claros y explicación al usuario si los rechaza.

### 5.4 Inyección de Dependencias con Koin (`di/`)

- Dividir la configuración de Koin por responsabilidad para evitar conflictos en Git:
  - `DatabaseModule.kt` (Room `AppDatabase`, DAOs, DataStore)
  - `FirebaseModule.kt` (FirebaseAuth, Firestore, Storage, FCM)
  - `RepositoryModule.kt` (bindings `Repository` -> `RepositoryImpl`)
  - `UseCaseModule.kt` (casos de uso como `factory`)
  - `HardwareModule.kt` (sensores, ubicación, cámara, audio/video, alarmas, notificaciones)
  - `ViewModelModule.kt` (`viewModelOf(...)` / `viewModel { ... }`)
- Inicializar `startKoin { ... }` en una clase `DonasApplication : Application()` registrada en `AndroidManifest.xml`.

---

## 6. Flujo de Trabajo en Git y GitHub (Equipo de 4 integrantes)

### Ramas
- `main`: Rama estable lista para entrega/demostración. No hacer push directo.
- `develop`: Rama de integración continua del equipo.
- Ramas de trabajo desde `develop`:
  - `feat/<modulo>-<descripcion>` (ej. `feat/menu-catalog-filters`, `feat/room-entities`)
  - `fix/<modulo>-<descripcion>` (ej. `fix/cart-coupon-discount`)
  - `docs/<descripcion>` (ej. `docs/update-agents-guide`)

### Commits (Conventional Commits)
Usar prefijos claros en español o inglés consistente:
- `feat(menu): agregar filtro por categoría y temporada`
- `fix(tracking): corregir trazado de polyline en mapa`
- `refactor(data): separar mappers de pedidos`
- `docs: actualizar guías de módulos`

### Pull Requests y Secretos
- Antes de abrir un PR a `develop`, asegurar que el proyecto compila (`./gradlew :app:assembleDebug`) y no rompe código de otros módulos.
- **PROHIBIDO subir claves o secretos al repositorio**:
  - No commitear API Keys de Google Maps en `AndroidManifest.xml` (leerlas desde `local.properties`).
  - Coordinar el manejo seguro de `google-services.json` y mantener `.gitignore` actualizado.
