package com.example.smartcart.data

/**
 * Store zones ordered back-of-store toward registers (lower [routeOrder] = earlier in run).
 */
enum class StoreCategory(val displayName: String, val routeOrder: Int) {
    DAIRY("Dairy", 0),
    MEAT_SEAFOOD("Meat & Seafood", 1),
    INTERNATIONAL("International Foods", 2),
    CANNED("Canned Goods", 3),
    GRAINS_PASTA("Grains & Pasta", 4),
    BAKING_SPICES("Baking & Spices", 5),
    BREAD_BAKERY("Bread & Bakery", 6),
    FROZEN("Frozen Foods", 7),
    SNACKS_BEVERAGES("Snacks & Beverages", 8),
    BREAKFAST_CEREAL("Breakfast & Cereal", 9),
    HOUSEHOLD_PERSONAL("Household & Personal Care", 10),
    PRODUCE("Produce", 11),
    DELI_PREPARED("Deli & Prepared Foods", 12),
    DESSERTS_SWEETS("Desserts & Sweets", 13),
    IMPULSE_REGISTERS("Impulse Buys (Registers)", 14);

    companion object {
        fun fromStorageName(name: String): StoreCategory? =
            entries.firstOrNull { it.name == name }
    }
}
