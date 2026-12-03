# Mappers (`data/mapper/`)

Funciones de extensión puras para transformar modelos entre capas sin acoplar Room ni Firebase a la UI.

## Qué va aquí
- `UserMapper.kt`, `ProductMapper.kt`, `OrderMapper.kt`, `LoyaltyMapper.kt`, `StaffMapper.kt`.
- Conversiones estándar: `Entity.toDomain()`, `Domain.toEntity()`, `Dto.toEntity()`, `Dto.toDomain()` y `Domain.toDto()`.
