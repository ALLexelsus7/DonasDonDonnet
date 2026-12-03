# Customer Cart & Checkout (`ui/screens/customer/cart/`)

Carrito de compras local (Room) y flujo de confirmación de pedido (**Checkout**).

## Qué va aquí
- `CartScreen.kt`, `CartViewModel.kt`, `CartUiState.kt`.
- Modificación de cantidades y eliminación de artículos del carrito.
- Integración con escaneo de **cupón QR** (`core/camera/` + validación de dueño del cupón).
- Selección de modalidad: **Recoger en sucursal** (sucursal + horario + alarma recordatorio) o **Envío a domicilio** (dirección/coordenadas).
- Resumen de subtotal, descuento y total; al confirmar reproduce el jingle (`core/media/`) y crea el pedido.
