# Backend de Datos (`data/`)

Capa encargada de la persistencia local (**Room + DataStore**) y sincronización remota (**Firebase**).

## Qué va aquí
- `local/`: Base de datos Room (15 entidades y DAOs) y preferencias con DataStore.
- `remote/`: Integración con Firebase Auth, Cloud Firestore, Cloud Storage y DTOs remotos.
- `mapper/`: Conversiones explícitas entre `Entity`, `Dto` y `Domain Model`.
- `repository/`: Implementaciones de las interfaces definidas en `domain/repository/` bajo estrategia offline-first.
