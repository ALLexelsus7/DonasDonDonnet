package com.example.donasdondonnet.domain.usecase

import com.example.donasdondonnet.domain.model.FieldError
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.ProductDraft
import com.example.donasdondonnet.domain.model.ProductField
import com.example.donasdondonnet.domain.model.StaffRules
import com.example.donasdondonnet.domain.repository.CatalogRepository
import kotlinx.coroutines.flow.first

/**
 * Valida el formulario de producto campo por campo y lo guarda (alta o edición).
 * Si algo falla devuelve [StaffRuleException.InvalidProduct] con el error de cada campo.
 */
class SaveProductUseCase(
    private val catalogRepository: CatalogRepository,
) {
    suspend operator fun invoke(draft: ProductDraft): Result<Unit> {
        val errors = validate(draft).toMutableMap()

        val title = draft.title.trim()
        if (ProductField.TITLE !in errors) {
            val duplicate = catalogRepository.observeProducts().first().any {
                it.id != draft.id && it.title.trim().equals(title, ignoreCase = true)
            }
            if (duplicate) errors[ProductField.TITLE] = FieldError.DUPLICATE
        }

        if (errors.isNotEmpty()) {
            return Result.failure(StaffRuleException.InvalidProduct(errors))
        }

        val product = Product(
            id = draft.id.orEmpty(),
            categoryId = draft.categoryId.orEmpty(),
            title = title,
            description = draft.description.trim(),
            price = parsePrice(draft.priceText)!!,
            stock = draft.stockText.trim().toInt(),
            imageUrl = draft.imageUrl,
            isActive = draft.isActive,
            isRewardEligible = draft.isRewardEligible,
            seasonIds = draft.seasonIds,
        )
        return catalogRepository.upsertProduct(product)
    }

    companion object {
        /** Acepta "45", "45.5", "45,50" y "$45". */
        fun parsePrice(raw: String): Double? =
            raw.trim().removePrefix("$").trim().replace(',', '.').toDoubleOrNull()

        fun validate(draft: ProductDraft): Map<ProductField, FieldError> {
            val errors = mutableMapOf<ProductField, FieldError>()

            val title = draft.title.trim()
            when {
                title.isEmpty() -> errors[ProductField.TITLE] = FieldError.REQUIRED
                title.length > StaffRules.PRODUCT_TITLE_MAX -> errors[ProductField.TITLE] = FieldError.TOO_LONG
            }

            if (draft.description.trim().length > StaffRules.PRODUCT_DESCRIPTION_MAX) {
                errors[ProductField.DESCRIPTION] = FieldError.TOO_LONG
            }

            val price = parsePrice(draft.priceText)
            when {
                draft.priceText.isBlank() -> errors[ProductField.PRICE] = FieldError.REQUIRED
                price == null -> errors[ProductField.PRICE] = FieldError.NOT_A_NUMBER
                price <= 0.0 -> errors[ProductField.PRICE] = FieldError.NOT_POSITIVE
                price > StaffRules.PRODUCT_PRICE_MAX -> errors[ProductField.PRICE] = FieldError.TOO_LARGE
            }

            val stock = draft.stockText.trim().toIntOrNull()
            when {
                draft.stockText.isBlank() -> errors[ProductField.STOCK] = FieldError.REQUIRED
                stock == null -> errors[ProductField.STOCK] = FieldError.NOT_A_NUMBER
                stock < 0 -> errors[ProductField.STOCK] = FieldError.NEGATIVE
                stock > StaffRules.PRODUCT_STOCK_MAX -> errors[ProductField.STOCK] = FieldError.TOO_LARGE
            }

            if (draft.categoryId.isNullOrBlank()) {
                errors[ProductField.CATEGORY] = FieldError.REQUIRED
            }
            return errors
        }
    }
}
