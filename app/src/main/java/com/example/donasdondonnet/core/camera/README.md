# Camera & Barcode Scanning (`core/camera/`)

Integración de **CameraX**, **FileProvider** y **ML Kit Barcode Scanning**.

## Qué va aquí
- `CameraPhotoManager.kt` y utilidades de `FileProvider`: Captura de fotografías de nuevos productos (Admin) y evidencia de entrega (Repartidor).
- `QrBarcodeAnalyzer.kt`: Analizador `ImageAnalysis.Analyzer` con ML Kit para escanear códigos QR y de barras en cupones o tickets.
