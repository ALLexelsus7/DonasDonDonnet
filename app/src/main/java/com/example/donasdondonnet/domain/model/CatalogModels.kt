package com.example.donasdondonnet.domain.model

data class Category(
    val id: String,
    val name: String,
)

data class Season(
    val id: String,
    val name: String,
    val startDate: Long,
    val endDate: Long,
)

data class Product(
    val id: String,
    val categoryId: String,
    val title: String,
    val description: String,
    val price: Double,
    val stock: Int,
    val imageUrl: String? = null,
    val isActive: Boolean = true,
    val isRewardEligible: Boolean = false,
    val seasonIds: List<String> = emptyList(),
)

data class StoreStory(
    val id: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val videoUrl: String,
)
