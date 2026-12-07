package com.example.donasdondonnet.data.mapper

import com.example.donasdondonnet.data.remote.dto.PromotionDto
import com.example.donasdondonnet.domain.model.Promotion

fun PromotionDto.toDomain() = Promotion(
  id = id, title = title, body = body, createdAt = createdAt, sentBy = sentByUid
)
