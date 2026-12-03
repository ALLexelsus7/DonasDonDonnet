# Backend Nativo y Hardware (`core/`)

Servicios nativos de Android y acceso a hardware encapsulados para ser inyectados mediante Koin.

## Qué va aquí
- `alarms/`: Recordatorios programados con `AlarmManager` / `WorkManager`.
- `notifications/`: Notificaciones locales (`NotificationManager` Channels) y Push (`FirebaseMessagingService`).
- `camera/`: Captura de fotos con `CameraX` + `FileProvider` y escaneo QR/Barras con `ML Kit`.
- `media/`: Reproducción de video (`Media3 / ExoPlayer`) y jingle/audio de compra (`MediaPlayer`).
- `location/`: Ubicación (`FusedLocationProviderClient`), geofencing y rutas para Google Maps.
- `sensors/`: `SensorManager` para Acelerómetro (*Shake to Surprise*) y Sensor de luz ambiental (Lux).
