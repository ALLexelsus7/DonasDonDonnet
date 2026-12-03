# Backend Lógico (`domain/`)

Capa central con las reglas de negocio puras de **Donas Don Donnet**, independiente de Android, Room y Firebase.

## Qué va aquí
- `model/`: Modelos de dominio limpios y enums (`UserRole`, `OrderStatus`, `FulfillmentType`, `ThemeMode`).
- `repository/`: Interfaces de repositorios que definen el contrato entre Frontend (`ui/`) y Datos (`data/`).
- `usecase/`: Casos de uso con lógica de negocio específica (cupones, puntos, *Shake to Surprise*, stock, estados de pedido).
