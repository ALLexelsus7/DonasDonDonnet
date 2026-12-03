# Navigation (`ui/navigation/`)

Configuración central de **Navigation Compose** con rutas fuertemente tipadas (`@Serializable`).

## Qué va aquí
- `AppRoutes.kt`: Definición de rutas tipadas y parámetros (ej. `OrderTrackingRoute(orderId: String)`).
- `AppNavHost.kt`: Contenedor principal que decide el flujo inicial según sesión y rol (`Auth`, `Customer`, `Staff`).
- Subgrafos de navegación por rol (`AuthNavGraph.kt`, `CustomerNavGraph.kt`, `StaffNavGraph.kt`).
