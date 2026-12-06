# 🍩 Donas Don Donnet

Aplicación móvil nativa para Android desarrollada en **Kotlin** y **Jetpack Compose** para la gestión de ventas, pedidos, inventario y fidelización de **Donas Don Donnet** (*donas gourmet y café artesanal*).

Proyecto académico — **CETI (Centro de Enseñanza Técnica Industrial)**  
Materia: *Desarrollo para Dispositivos Móviles II*

---

## ✨ Funcionalidades Principales

### 👤 Rol Cliente
- **Inicio e Historias de la Tienda**: Carrusel de videos artesanales (*Media3*), colección de temporada y productos populares.
- **Menú Interactivo**: Búsqueda y filtros por categoría y temporada con visibilidad de stock diario en tiempo real.
- **Carrito y Checkout**: Persistencia local, escaneo de cupones QR (*CameraX + ML Kit*), modalidad *Recoger en sucursal* (con recordatorio programado) o *Envío a domicilio*, y jingle auditivo al confirmar compra.
- **Rastreo de Pedido**: Mapa en tiempo real (*Google Maps Compose SDK*) con ubicación de sucursal, ruta trazada (*Polyline*) y línea de tiempo de estados.
- **Don Club (Recompensas)**: Acumulación y canje de puntos, historial de movimientos y función **Shake to Surprise** (al alcanzar 5,000 puntos y agitar el dispositivo).
- **Tema Adaptativo**: Modo Claro, Modo Oscuro (WCAG) y cambio automático mediante el **sensor de luz ambiental (Lux)**.

### 🛠️ Rol Personal / Administrador
- **Gestión de Pedidos**: Panel por turno con filtros por estado, avance del flujo de preparación y subida de evidencia fotográfica de entrega.
- **Inventario y Catálogo**: Alta/edición de productos, control de stock diario y captura de fotos con *CameraX*.
- **Promociones Push**: Gestión de cupones/temporadas y envío de notificaciones promocionales con *Firebase Cloud Messaging (FCM)*.
- **Perfil de Empleado**: Control de reclamos gratuitos mensuales de personal.

---

## 🧱 Stack Tecnológico

- **UI**: Kotlin, Jetpack Compose, Material Design 3, Navigation Compose (rutas tipadas).
- **Arquitectura**: MVVM por capas (*layer-first*) dividida en Frontend (`ui/`) y Backend interno (`domain/`, `data/`, `core/`).
- **Inyección de Dependencias**: Koin (`di/`).
- **Persistencia Local**: Room Database (15 entidades relacionales) + Jetpack DataStore.
- **Backend Remoto**: Firebase (Authentication, Cloud Firestore, Cloud Storage, Cloud Messaging).
- **Hardware y APIs Nativas**: OpenStreetMap (`osmdroid`, sin API Key) + FusedLocationProviderClient, CameraX + FileProvider, ML Kit Barcode Scanning, AndroidX Media3 / ExoPlayer + MediaPlayer, AlarmManager / WorkManager, NotificationManager y SensorManager (Acelerómetro + Lux).

---

## 📂 Estructura del Proyecto

Todo el código vive dentro de `app/src/main/java/com/example/donasdondonnet/`:

```text
donasdondonnet/
├── ui/          # FRONTEND: tema, componentes, navegación y pantallas por rol (auth, customer, staff)
├── domain/      # BACKEND: modelos puros, interfaces de repositorios y casos de uso
├── data/        # BACKEND: Room (15 entidades + DAOs), DataStore, Firebase, mappers e implementaciones
├── core/        # BACKEND: hardware y servicios nativos (alarms, notifications, camera, media, location, sensors)
└── di/          # CONEXIÓN: módulos de Koin
```

Cada carpeta incluye su propio `README.md` indicando qué archivos corresponden ahí.

---

## 💻 Requisitos del Entorno

Para evitar errores de sincronización con Gradle y AGP, todo el equipo debe trabajar con las siguientes versiones (o superiores compatibles):

| Herramienta | Versión del proyecto |
| :--- | :--- |
| **Android Studio** | **2026.2.2** (`AI-262.10968.63.2622.17032966`) |
| **Android Gradle Plugin (AGP)** | `9.5.3` |
| **Gradle Wrapper** | `9.6.0` |
| **JDK (Gradle Daemon)** | `25` (incluido en Android Studio 2026.2.2 / gestionado por Foojay) |
| **Kotlin** | `2.5.0` |
| **Android SDK** | `compileSdk 37` · `targetSdk 37` · `minSdk 24` |

> **Nota para el equipo**: Si tu Android Studio es anterior a **2026.2.2**, actualízalo antes de abrir el proyecto para soportar **AGP 9.5.3** y **API 37**.

---

## 🚀 Primeros Pasos para el Equipo

1. **Clonar el repositorio y cambiar a `develop`**:
   ```bash
   git clone https://github.com/ALLexelsus7/DonasDonDonnet.git
   cd DonasDonDonnet
   git checkout develop
   ```
2. **Abrir en Android Studio 2026.2.2+** y esperar la sincronización de Gradle (asegúrate de tener instalado el **Android SDK Platform 37** en *SDK Manager*).
3. **Leer la guía oficial de estilo y arquitectura**: antes de escribir código, revisa [`AGENTS.md`](./AGENTS.md) para seguir las convenciones de Compose, Room, Firebase, Koin, idioma y Git.
4. **Ramas de trabajo**: crear ramas desde `develop` con el formato `feat/<modulo>-<descripcion>` y verificar que `./gradlew :app:assembleDebug` compile antes de abrir un Pull Request.
5. **Secretos**: nunca subir claves API de Google Maps ni archivos sensibles fuera de `local.properties`.

---

## 👥 Equipo

- Alex Ruiz Jordan
- Alexis Moreno Ramos
- Samuel de Jesús Torres Godoy
- Donnet Hazael Pitalua Santana
