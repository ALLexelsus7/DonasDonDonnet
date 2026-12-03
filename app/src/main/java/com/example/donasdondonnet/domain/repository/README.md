# Domain Repositories (`domain/repository/`)

Interfaces de repositorio que sirven de contrato entre el Frontend (`ui/`) y la capa de datos (`data/`).

## Qué va aquí
- `AuthRepository.kt`: Login, registro, cierre de sesión y usuario actual.
- `CatalogRepository.kt`: Categorías, productos, temporadas y stock.
- `CartRepository.kt`: Carrito local y aplicación de cupones.
- `OrderRepository.kt`: Creación de pedidos, historial, rastreo y cambios de estado.
- `LoyaltyRepository.kt`: Puntos, cupones, *Shake to Surprise*, canjes y movimientos.
- `StaffRepository.kt`: Perfil de empleado y reclamos gratuitos mensuales.
- `PreferencesRepository.kt`: Preferencias de tema (Claro/Oscuro/Auto Lux) y sesión en DataStore.
