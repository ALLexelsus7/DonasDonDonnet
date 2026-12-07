package com.example.donasdondonnet.data.mapper

import com.example.donasdondonnet.data.local.entity.*
import com.example.donasdondonnet.data.remote.dto.*
import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.Season

// En catálogo el id de dominio = id de Room como String = id del documento de Firestore.

fun CategoryEntity.toDomain() = Category(id.toString(), name)
fun Category.toEntity() = CategoryEntity(id.toIntOrNull() ?: 0, name.trim())
fun CategoryEntity.toDto() = CategoryDto(id.toString(), name)
fun CategoryDto.toEntityOrNull(): CategoryEntity? = id.toIntOrNull()?.let { CategoryEntity(it, name) }

fun SeasonEntity.toDomain() = Season(id.toString(), name, IsoDates.toMillis(startDate), IsoDates.toMillis(endDate))
fun SeasonDto.toEntityOrNull(): SeasonEntity? = id.toIntOrNull()?.let { SeasonEntity(it, name, startDate, endDate) }

fun ProductEntity.toDomain(seasonIds: List<String> = emptyList()) = Product(
  id = id.toString(), categoryId = categoryId.toString(), title = title,
  description = description.orEmpty(), price = price, stock = stock, imageUrl = imageUrl,
  isActive = isActive, isRewardEligible = isRewardEligible, seasonIds = seasonIds
)

fun Product.toEntity() = ProductEntity(
  id = id.toIntOrNull() ?: 0,
  categoryId = categoryId.toIntOrNull() ?: error("Categoría inválida"),
  title = title.trim(), description = description.ifBlank { null }, price = price, stock = stock,
  imageUrl = imageUrl, isActive = isActive, isRewardEligible = isRewardEligible
)

fun ProductEntity.toDto(seasonIds: List<Int>) = ProductDto(
  id = id.toString(), categoryId = categoryId.toString(), title = title, description = description,
  price = price, stock = stock, imageUrl = imageUrl, isActive = isActive,
  isRewardEligible = isRewardEligible, seasonIds = seasonIds.map { it.toString() }
)

fun ProductDto.toEntityOrNull(): ProductEntity? {
  val pid = id.toIntOrNull() ?: return null
  val cid = categoryId.toIntOrNull() ?: return null
  return ProductEntity(pid, cid, title, description, price, stock, imageUrl, isActive, isRewardEligible)
}
