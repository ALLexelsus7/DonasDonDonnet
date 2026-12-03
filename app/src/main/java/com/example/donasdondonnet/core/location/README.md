# Location, Maps & Geofencing (`core/location/`)

Servicios de geolocalización con **FusedLocationProviderClient**, geofencing y utilidades para **Google Maps Compose SDK**.

## Qué va aquí
- `LocationTracker.kt`: Obtención reactiva (`Flow`) de la ubicación actual del usuario/repartidor.
- `GeofenceManager.kt`: Geocercas para notificar proximidad a la sucursal o llegada de la entrega.
- `RoutePolylineHelper.kt`: Datos y utilidades para el trazado de rutas (`Polyline`) entre sucursal y cliente.
