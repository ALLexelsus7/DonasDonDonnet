# Repository Implementations (`data/repository/`)

Implementaciones concretas de las interfaces definidas en `domain/repository/`.

## Qué va aquí
- `AuthRepositoryImpl.kt`, `CatalogRepositoryImpl.kt`, `CartRepositoryImpl.kt`, `OrderRepositoryImpl.kt`, `LoyaltyRepositoryImpl.kt`, `StaffRepositoryImpl.kt`, `PreferencesRepositoryImpl.kt`.
- Aquí vive la estrategia **offline-first**: consultar Room como fuente local reactiva (`Flow`) y sincronizar cambios con Firebase.
