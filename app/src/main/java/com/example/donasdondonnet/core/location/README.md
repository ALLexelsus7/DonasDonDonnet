# Location, Maps & Geofencing (`core/location/`)

Servicios de geolocalización con **FusedLocationProviderClient**, geofencing/proximidad y mapas con **OpenStreetMap (`osmdroid`)** (sin API Keys).

## Qué va aquí
- `LocationTracker.kt`: Obtención reactiva (`Flow`) de la ubicación actual del usuario/repartidor.
- `GeofenceManager.kt`: Detección de proximidad / geocercas a la sucursal o destino de entrega.
- `RoutePolylineHelper.kt`: Coordenadas de la sucursal, puntos de ruta (`Polyline`) y cálculo de distancia/ETA.
