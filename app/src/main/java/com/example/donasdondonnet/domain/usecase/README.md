# Domain Use Cases (`domain/usecase/`)

Casos de uso con reglas de negocio reutilizables (una responsabilidad por clase usando `operator fun invoke`).

## Qué va aquí
- `ApplyCouponUseCase.kt`: Validar dueño, vigencia y uso único del cupón en el pedido.
- `PlaceOrderUseCase.kt`: Validar stock, calcular totales/descuentos, registrar pedido y acumular puntos.
- `UpdateOrderStatusUseCase.kt`: Avanzar estado del pedido y registrar entrada en `order_status_history`.
- `TriggerShakeSurpriseUseCase.kt`: Verificar umbral de **5,000 puntos** y otorgar cupón/dona aleatoria.
- `RedeemRewardUseCase.kt`: Validar puntos suficientes y elegibilidad del producto para canje.
- `ClaimEmployeeFreeItemUseCase.kt`: Verificar límite mensual gratuito (`monthlyFreeLimit`) del empleado.
