# Notifications (`core/notifications/`)

Notificaciones locales (**NotificationManager / Channels**) y notificaciones Push remotas (**Firebase Cloud Messaging**).

## Qué va aquí
- `NotificationChannels.kt`: Creación de canales (ej. *Estados de pedido*, *Promociones*, *Recordatorios*).
- `LocalNotificationManager.kt`: Notificaciones locales de estado (*"Tu pedido se está horneando"*, *"Listo para recoger"*).
- `DonasFirebaseMessagingService.kt`: Servicio `FirebaseMessagingService` para recibir promociones push y actualizar el token FCM.
