# Jetpack DataStore (`data/local/datastore/`)

Almacenamiento ligero de preferencias del usuario mediante **Preferences DataStore**.

## Qué va aquí
- `UserPreferencesDataStore.kt`: Lectura reactiva (`Flow`) y escritura `suspend` de:
  - Modo de tema (`LIGHT`, `DARK`, `AUTO_LUX`).
  - Datos ligeros de sesión (ID de usuario activo, rol seleccionado, token FCM).
  - Preferencias de notificaciones/sonido.
