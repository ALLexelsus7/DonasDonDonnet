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
- **Hardware y APIs Nativas**: Google Maps Compose + FusedLocationProviderClient, CameraX + FileProvider, ML Kit Barcode Scanning, AndroidX Media3 / ExoPlayer + MediaPlayer, AlarmManager / WorkManager, NotificationManager y SensorManager (Acelerómetro + Lux).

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

## 🚀 Primeros Pasos para el Equipo

1. **Clonar el repositorio**:
   ```bash
   git clone https://github.com/ALLexelsus7/DonasDonDonnet.git
   ```
2. **Abrir en Android Studio** y esperar la sincronización de Gradle.
3. **Leer la guía oficial de estilo y arquitectura**: antes de escribir código, revisa [`AGENTS.md`](./AGENTS.md) para seguir las convenciones de Compose, Room, Firebase, Koin, idioma y Git.
4. **Ramas de trabajo**: crear ramas desde `develop` con el formato `feat/<modulo>-<descripcion>` y verificar que `./gradlew :app:assembleDebug` compile antes de abrir un Pull Request.
5. **Secretos**: nunca subir claves API de Google Maps ni archivos sensibles fuera de `local.properties`.

---

## 👥 Equipo

- Alex Ruiz Jordan
- Alexis Moreno Ramos
- Samuel de Jesús Torres Godoy
- Donnet Hazael Pitalua Santana
