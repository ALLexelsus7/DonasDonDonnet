# Physical Sensors (`core/sensors/`)

Manejo de sensores físicos mediante **SensorManager**.

## Qué va aquí
- `ShakeDetector.kt`: Escucha del **acelerómetro** (con umbral y cooldown) para la función **Shake to Surprise** al alcanzar 5,000 puntos en la pantalla principal.
- `AmbientLightObserver.kt`: Escucha del **sensor de luz ambiental (Lux)** (con histéresis) para alternar dinámicamente entre Tema Claro y Tema Oscuro cuando el modo es `AUTO_LUX`.
- Ambos deben desregistrar sus listeners automáticamente cuando ya no se recolectan.
