# Room DAOs (`data/local/dao/`)

Interfaces `@Dao` para consultas reactivas (`Flow`) y operaciones transaccionales (`@Transaction`) en Room.

## Qué va aquí
- `UserDao.kt`: Usuarios, `customer_profiles` y `employee_profiles`.
- `CatalogDao.kt`: `categories`, `products`, `seasons`, `product_seasons` y actualización de stock.
- `OrderDao.kt`: `orders`, `order_items`, `order_status_history` y carrito local.
- `LoyaltyDao.kt`: `coupons`, `loyalty_settings`, `reward_redemptions` y `loyalty_transactions`.
- `StaffDao.kt`: `employee_free_claims` y consultas operativas de personal.
