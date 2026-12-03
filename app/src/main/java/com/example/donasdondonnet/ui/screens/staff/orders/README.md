# Staff Orders (`ui/screens/staff/orders/`)

Panel de gestión de pedidos para el rol **Personal / Administrador**.

## Qué va aquí
- `StaffOrdersScreen.kt`, `StaffOrdersViewModel.kt`, `StaffOrdersUiState.kt`.
- Métricas rápidas del turno y filtros por estado (*Pendientes, Horneando, Listos*).
- Tarjetas de pedido (`#DD-XXX`) con detalles, notas del cliente y botón para avanzar el estado (disparando notificaciones locales/push y registrando en `order_status_history`).
- Flujo para capturar y subir **evidencia fotográfica de entrega** con CameraX + Firebase Storage.
