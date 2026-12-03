# Room Database (`data/local/database/`)

Configuración principal de la base de datos local **Room**.

## Qué va aquí
- `AppDatabase.kt`: Clase `@Database` que registra las 15 entidades del modelo relacional y expone los DAOs.
- `Converters.kt`: `@TypeConverter` para fechas/timestamps, enums y tipos auxiliares.
- `DatabaseCallback.kt` (opcional): Datos semilla iniciales (categorías, `loyalty_settings`, catálogo inicial).
