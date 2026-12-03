# Order Tracking (`ui/screens/customer/tracking/`)

Seguimiento en tiempo real de pedidos para el **Cliente**.

## Qué va aquí
- `OrderTrackingScreen.kt`, `OrderTrackingViewModel.kt`, `OrderTrackingUiState.kt`.
- Mapa interactivo con **Google Maps Compose SDK** mostrando ubicación de la sucursal, ubicación del cliente y ruta trazada (**Polyline**).
- Tarjeta con horario estimado de entrega/recolección e información del repartidor.
- Línea de tiempo con el historial de estados (`order_status_history`: *Recibido, Horneando, Listo / En camino, Entregado*).
