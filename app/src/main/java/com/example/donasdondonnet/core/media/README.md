# Audio & Video (`core/media/`)

Reproducción multimedia con **AndroidX Media3 (ExoPlayer)** y **MediaPlayer**.

## Qué va aquí
- `StoreStoriesPlayerManager.kt`: Control de reproducción de video (`ExoPlayer`) para el módulo **Historias de la Tienda**.
- `BrandSoundPlayer.kt`: Feedback auditivo y jingle distintivo de la marca al completar una compra o reclamar una dona.
- Recuerda liberar siempre el reproductor al salir del ciclo de vida (`release()`).
