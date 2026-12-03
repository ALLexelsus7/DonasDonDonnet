# Inyección de Dependencias — Koin (`di/`)

Módulos de **Koin** que conectan el Backend (`data/`, `domain/`, `core/`) con el Frontend (`ui/`).

## Qué va aquí
- `DatabaseModule.kt`: Instancia de Room `AppDatabase`, DAOs y DataStore.
- `FirebaseModule.kt`: Instancias de Firebase Auth, Firestore, Storage y Messaging.
- `RepositoryModule.kt`: Enlace de interfaces de `domain/repository/` con sus implementaciones de `data/repository/`.
- `UseCaseModule.kt`: Registro de casos de uso (`factory`).
- `HardwareModule.kt`: Servicios de `core/` (sensores, cámara, ubicación, media, alarmas, notificaciones).
- `ViewModelModule.kt`: Registro de todos los `ViewModel` de las pantallas.
