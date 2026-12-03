# Room Entities (`data/local/entity/`)

Las **15 entidades `@Entity`** del modelo relacional de *Donas Don Donnet* (más tabla auxiliar de carrito local si se requiere).

## Tablas obligatorias
1. `UserEntity` (`users`)
2. `CustomerProfileEntity` (`customer_profiles`)
3. `EmployeeProfileEntity` (`employee_profiles`)
4. `CategoryEntity` (`categories`)
5. `ProductEntity` (`products`)
6. `SeasonEntity` (`seasons`)
7. `ProductSeasonCrossRef` (`product_seasons`)
8. `CouponEntity` (`coupons`)
9. `OrderEntity` (`orders`) — incluye `UNIQUE(couponId)` y FK compuesta `(couponId, userId) -> (coupons.id, coupons.customerId)`
10. `OrderItemEntity` (`order_items`)
11. `OrderStatusHistoryEntity` (`order_status_history`)
12. `LoyaltySettingsEntity` (`loyalty_settings`)
13. `RewardRedemptionEntity` (`reward_redemptions`)
14. `LoyaltyTransactionEntity` (`loyalty_transactions`)
15. `EmployeeFreeClaimEntity` (`employee_free_claims`)
