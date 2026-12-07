package com.example.donasdondonnet.data.local.database

import androidx.room.TypeConverter
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.LoyaltyTransactionType
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.UserRole
import java.time.Instant
import java.time.LocalDate

/**
 * Enums del dominio -> String (por nombre) con valor por defecto si un valor guardado ya no existe
 * (así renombrar/quitar un valor del enum no revienta la app al leer datos viejos).
 * Fechas: Instant <-> Long (epoch millis), LocalDate <-> String ISO.
 * Nota: java.time requiere minSdk 26 o core library desugaring habilitado.
 */
class Converters {
  private inline fun <reified E : Enum<E>> parse(v: String, default: E): E =
    enumValues<E>().firstOrNull { it.name == v } ?: default

  @TypeConverter fun userRoleToString(v: UserRole): String = v.name
  @TypeConverter fun stringToUserRole(v: String): UserRole = parse(v, UserRole.CUSTOMER)

  @TypeConverter fun orderStatusToString(v: OrderStatus): String = v.name
  @TypeConverter fun stringToOrderStatus(v: String): OrderStatus = parse(v, OrderStatus.PENDING)

  @TypeConverter fun fulfillmentToString(v: FulfillmentType): String = v.name
  @TypeConverter fun stringToFulfillment(v: String): FulfillmentType = parse(v, FulfillmentType.PICKUP)

  @TypeConverter fun loyaltyTypeToString(v: LoyaltyTransactionType): String = v.name
  @TypeConverter fun stringToLoyaltyType(v: String): LoyaltyTransactionType = parse(v, LoyaltyTransactionType.ADJUSTMENT)

  @TypeConverter fun instantToLong(v: Instant?): Long? = v?.toEpochMilli()
  @TypeConverter fun longToInstant(v: Long?): Instant? = v?.let { Instant.ofEpochMilli(it) }

  @TypeConverter fun localDateToString(v: LocalDate?): String? = v?.toString()
  @TypeConverter fun stringToLocalDate(v: String?): LocalDate? = v?.let { LocalDate.parse(it) }
}
