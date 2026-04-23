package com.example.smartcart.data

import java.util.UUID

data class ShoppingItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: StoreCategory,
)

data class ShoppingDraft(
    val name: String = "",
    val category: StoreCategory? = null,
) {
    val isComplete: Boolean get() = name.isNotBlank() && category != null

    val isPartial: Boolean get() = name.isNotBlank() || category != null
}
