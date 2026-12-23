package com.example.data

/**
 * Baseline student wet-market prices grounded in Bhubaneswar / Cuttack local bazaars (Unit-1 / Unit-4).
 * Users can override any price directly in the Bazaar tab, dynamically recalculating all meals.
 */
object OdishaStaples {
    val all: List<StapleItem> = listOf(
        // Grains & Staples
        StapleItem("rice", "Usuna Rice", "ଉଷୁନା ଚାଉଳ", "kg", 40.0, StapleCategory.GRAINS),
        StapleItem("chuda", "Flattened Rice (Chuda)", "ଚୁଡ଼ା", "kg", 42.0, StapleCategory.GRAINS),
        StapleItem("atta", "Whole Wheat Atta", "ଅଟା", "kg", 40.0, StapleCategory.GRAINS),
        StapleItem("suji", "Semolina (Suji)", "ସୁଜି", "kg", 48.0, StapleCategory.GRAINS),
        StapleItem("ragi", "Mandia / Ragi Flour", "ମାଣ୍ଡିଆ", "kg", 56.0, StapleCategory.GRAINS),
        StapleItem("mudhi", "Puffed Rice (Mudhi)", "ମୁଢ଼ି", "kg", 55.0, StapleCategory.GRAINS),
        StapleItem("oats", "Rolled Oats", "ଓଟ୍ସ", "kg", 150.0, StapleCategory.GRAINS),

        // Dal & Veg Protein
        StapleItem("musura_dal", "Musura Dal (Red Lentil)", "ମସୁର ଡାଲି", "kg", 95.0, StapleCategory.VEG_PROTEIN),
        StapleItem("mooga_dal", "Mooga Dal (Green Gram)", "ମୁଗ ଡାଲି", "kg", 122.0, StapleCategory.VEG_PROTEIN),
        StapleItem("harada_dal", "Harada / Toor Dal", "ହରଡ଼ ଡାଲି", "kg", 130.0, StapleCategory.VEG_PROTEIN),
        StapleItem("chana_dal", "Buta / Chana Dal", "ବୁଟ ଡାଲି", "kg", 92.0, StapleCategory.VEG_PROTEIN),
        StapleItem("kala_chana", "Black Chickpeas", "କଳା ଚଣା", "kg", 88.0, StapleCategory.VEG_PROTEIN),
        StapleItem("kabuli_chana", "Kabuli Chana", "କାବୁଲି ଚଣା", "kg", 125.0, StapleCategory.VEG_PROTEIN),
        StapleItem("rajma", "Rajma Beans", "ରାଜମା", "kg", 130.0, StapleCategory.VEG_PROTEIN),
        StapleItem("soya_badi", "Soya Chunks (Badi)", "ସୋୟା ବଡ଼ି", "kg", 96.0, StapleCategory.VEG_PROTEIN),
        StapleItem("badi", "Sun-Dried Badi", "ବଡ଼ି", "kg", 180.0, StapleCategory.VEG_PROTEIN),
        StapleItem("peanuts", "Roasted Peanuts", "ବାଦାମ", "kg", 135.0, StapleCategory.VEG_PROTEIN),
        StapleItem("paneer", "Fresh Paneer", "ପନିର", "kg", 320.0, StapleCategory.VEG_PROTEIN),
        StapleItem("curd", "Curd / Dahi", "ଦହି", "kg", 65.0, StapleCategory.VEG_PROTEIN),
        StapleItem("sattu", "Chatu / Sattu", "ଛତୁଆ", "kg", 110.0, StapleCategory.VEG_PROTEIN),
        StapleItem("besan", "Gram Flour (Besan)", "ବେସନ", "kg", 95.0, StapleCategory.VEG_PROTEIN),
        StapleItem("green_peas", "Matar / Green Peas", "ମଟର", "kg", 75.0, StapleCategory.VEG_PROTEIN),

        // Non-Veg Proteins
        StapleItem("egg", "Eggs (Anda)", "ଅଣ୍ଡା", "pc", 7.0, StapleCategory.NON_VEG),
        StapleItem("chicken", "Broiler Chicken", "କୁକୁଡ଼ା ମାଂସ", "kg", 220.0, StapleCategory.NON_VEG),
        StapleItem("fish", "Rohu / Bhakura Fish", "ରୋହି/ଭାକୁର ମାଛ", "kg", 225.0, StapleCategory.NON_VEG),
        StapleItem("small_fish", "Small Local Fish", "ଚୁନା ମାଛ", "kg", 170.0, StapleCategory.NON_VEG),
        StapleItem("sukhua", "Dried Fish (Sukhua)", "ଶୁଖୁଆ", "kg", 260.0, StapleCategory.NON_VEG),

        // Greens & Seasonal Vegetables
        StapleItem("saaga", "Fresh Saaga (Greens)", "ଶାଗ", "bunch", 12.0, StapleCategory.VEGGIES),
        StapleItem("potato", "Potato (Alu)", "ଆଳୁ", "kg", 24.0, StapleCategory.VEGGIES),
        StapleItem("onion", "Onion (Piaja)", "ପିଆଜ", "kg", 34.0, StapleCategory.VEGGIES),
        StapleItem("tomato", "Tomato (Bilati)", "ଟମାଟୋ", "kg", 32.0, StapleCategory.VEGGIES),
        StapleItem("pumpkin", "Pumpkin (Kakharu)", "କଖାରୁ", "kg", 26.0, StapleCategory.VEGGIES),
        StapleItem("brinjal", "Brinjal (Baigana)", "ବାଇଗଣ", "kg", 36.0, StapleCategory.VEGGIES),
        StapleItem("drumstick", "Drumstick (Sajana)", "ସଜନା ଛୁଇଁ", "kg", 60.0, StapleCategory.VEGGIES),
        StapleItem("raw_banana", "Raw Banana (Kancha Kadali)", "କଞ୍ଚା କଦଳୀ", "pc", 6.0, StapleCategory.VEGGIES),
        StapleItem("papaya", "Raw Papaya", "ଅମୃତଭଣ୍ଡା", "kg", 28.0, StapleCategory.VEGGIES),
        StapleItem("cabbage", "Cabbage (Bandhakobi)", "ବନ୍ଧାକୋବି", "kg", 28.0, StapleCategory.VEGGIES),
        StapleItem("cauliflower", "Cauliflower (Phulakobi)", "ଫୁଲକୋବି", "kg", 38.0, StapleCategory.VEGGIES),
        StapleItem("beans", "French / Yard Beans", "ବିନ୍ସ/ଝୁଡ଼ଙ୍ଗ", "kg", 50.0, StapleCategory.VEGGIES),
        StapleItem("ridge_gourd", "Ridge Gourd (Janhi)", "ଜହ୍ନି", "kg", 40.0, StapleCategory.VEGGIES),
        StapleItem("pointed_gourd", "Pointed Gourd (Potala)", "ପୋଟଳ", "kg", 55.0, StapleCategory.VEGGIES),
        StapleItem("bitter_gourd", "Bitter Gourd (Kalara)", "କଲରା", "kg", 48.0, StapleCategory.VEGGIES),
        StapleItem("cucumber", "Cucumber (Kakudi)", "କାକୁଡ଼ି", "kg", 34.0, StapleCategory.VEGGIES),
        StapleItem("carrot", "Carrot (Gajara)", "ଗାଜର", "kg", 45.0, StapleCategory.VEGGIES),
        StapleItem("lemon", "Lemon (Lembu)", "ଲେମ୍ବୁ", "pc", 4.0, StapleCategory.VEGGIES),
        StapleItem("mushroom", "Oyster Mushroom (Chhatu)", "ଛତୁ", "kg", 150.0, StapleCategory.VEGGIES),

        // Oil & Spices
        StapleItem("mustard_oil", "Mustard Oil", "ସୋରିଷ ତେଲ", "L", 148.0, StapleCategory.PANTRY),
        StapleItem("spices", "Panch Phutan & Masala", "ପଞ୍ଚଫୁଟଣ/ମସଲା", "100g", 45.0, StapleCategory.PANTRY),
        StapleItem("ginger_garlic", "Ginger & Garlic", "ଅଦା/ରସୁଣ", "100g", 20.0, StapleCategory.PANTRY),
        StapleItem("coconut", "Grated Coconut", "ନଡ଼ିଆ", "pc", 25.0, StapleCategory.PANTRY)
    )

    val byKey: Map<String, StapleItem> = all.associateBy { it.key }

    fun effectiveUnitPrice(key: String, customPrices: Map<String, Double>): Double {
        val base = byKey[key]?.defaultUnitPriceInr ?: 0.0
        val custom = customPrices[key]
        return if (custom != null && custom > 0.0) custom else base
    }

    fun calculateMealCost(meal: MealOption, customPrices: Map<String, Double>): Int {
        meal.customCostOverride?.let { return it }
        val total = meal.ingredients.sumOf { ref ->
            effectiveUnitPrice(ref.stapleKey, customPrices) * ref.quantity
        }
        return total.toInt().coerceAtLeast(10)
    }

    fun formatQuantity(qty: Double, unit: String): String {
        return when (unit) {
            "kg" -> if (qty < 1.0) "${(qty * 1000).toInt()}g" else String.format("%.2f kg", qty).replace(".00", "")
            "L" -> if (qty < 1.0) "${(qty * 1000).toInt()} ml" else String.format("%.2f L", qty).replace(".00", "")
            "100g" -> "${(qty * 100).toInt()}g"
            "pc" -> if (qty % 1.0 == 0.0) "${qty.toInt()} pc" else String.format("%.1f pc", qty)
            "bunch" -> if (qty % 1.0 == 0.0) "${qty.toInt()} bunch" else String.format("%.1f bunch", qty)
            else -> String.format("%.1f %s", qty, unit)
        }
    }
}
