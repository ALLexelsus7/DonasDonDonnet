package com.example.donasdondonnet.domain.usecase

import com.example.donasdondonnet.domain.model.FieldError
import com.example.donasdondonnet.domain.model.Promotion
import com.example.donasdondonnet.domain.model.PromotionField
import com.example.donasdondonnet.domain.model.StaffRules
import com.example.donasdondonnet.domain.repository.PromotionRepository

/** Valida y envía una promoción a los clientes. */
class SendPromotionUseCase(
    private val promotionRepository: PromotionRepository,
) {
    suspend operator fun invoke(title: String, body: String, sentByUserId: String?): Result<Promotion> {
        val errors = validate(title, body)
        if (errors.isNotEmpty()) {
            return Result.failure(StaffRuleException.InvalidPromotion(errors))
        }
        return promotionRepository.sendPromotion(title.trim(), body.trim(), sentByUserId)
    }

    companion object {
        fun validate(title: String, body: String): Map<PromotionField, FieldError> {
            val errors = mutableMapOf<PromotionField, FieldError>()
            when {
                title.isBlank() -> errors[PromotionField.TITLE] = FieldError.REQUIRED
                title.trim().length > StaffRules.PROMOTION_TITLE_MAX -> errors[PromotionField.TITLE] = FieldError.TOO_LONG
            }
            when {
                body.isBlank() -> errors[PromotionField.BODY] = FieldError.REQUIRED
                body.trim().length > StaffRules.PROMOTION_BODY_MAX -> errors[PromotionField.BODY] = FieldError.TOO_LONG
            }
            return errors
        }
    }
}
