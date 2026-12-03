# Remote DTOs (`data/remote/dto/`)

Objetos de transferencia de datos para serializar y deserializar documentos de **Cloud Firestore**.

## Qué va aquí
- Clases `data class` con valores por defecto (requerido por Firestore) como `UserDto.kt`, `ProductDto.kt`, `OrderDto.kt`, `CouponDto.kt`, `LoyaltyTransactionDto.kt`, etc.
- Nunca exponer DTOs directamente hacia `ui/`; convertirlos antes en `data/mapper/`.
