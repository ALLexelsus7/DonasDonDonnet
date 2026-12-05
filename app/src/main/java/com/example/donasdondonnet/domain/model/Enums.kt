package com.example.donasdondonnet.domain.model

enum class UserRole {
    CUSTOMER,
    STAFF,
    ADMIN,
}

enum class OrderStatus {
    PENDING,
    BAKING,
    READY,
    ON_THE_WAY,
    DELIVERED,
    CANCELLED,
}

enum class FulfillmentType {
    PICKUP,
    DELIVERY,
}

enum class LoyaltyTransactionType {
    EARNED,
    REDEEMED,
    SHAKE_BONUS,
    ADJUSTMENT,
}

enum class ThemeMode {
    LIGHT,
    DARK,
    AUTO_LUX,
}
