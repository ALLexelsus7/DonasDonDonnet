# Repositorios Temporales en Memoria (`data/repository/fake/`)

Implementaciones temporales en memoria creadas por el **Bloque 3** para poder probar Don Club, Rastreo (OpenStreetMap), Sensores y Notificaciones mientras el **Bloque 1** termina Room + DataStore + Firebase.

## Cómo reemplazarlos (Bloque 1)
1. Implementar las versiones reales en `data/repository/` (`OrderRepositoryImpl`, `LoyaltyRepositoryImpl`, `CatalogRepositoryImpl`, `PreferencesRepositoryImpl`).
2. Cambiar los bindings en `di/RepositoryModule.kt` para apuntar a las implementaciones reales.
3. Eliminar esta carpeta `fake/` una vez integrado todo el proyecto.
