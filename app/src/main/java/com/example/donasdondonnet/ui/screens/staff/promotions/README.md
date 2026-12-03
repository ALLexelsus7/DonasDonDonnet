# Staff Promotions (`ui/screens/staff/promotions/`)

Gestión de promociones, cupones y envío de notificaciones Push para **Personal / Administrador**.

## Qué va aquí
- `PromotionsScreen.kt`, `PromotionsViewModel.kt`, `PromotionsUiState.kt`.
- Creación y gestión de temporadas (`seasons`) y cupones QR (`coupons`).
- Formulario para disparar notificaciones push promocionales vía **Firebase Cloud Messaging (FCM)** (ej. *"¡Hoy 2x1 en donas de glaseado clásico!"*).
