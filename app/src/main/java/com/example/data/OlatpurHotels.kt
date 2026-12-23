package com.example.data

object OlatpurHotels {

    val hostelAddressPresets: List<String> = listOf(
        "SVNIRTAR Boys Hostel (New)",
        "SVNIRTAR Boys Hostel (Old)",
        "SVNIRTAR Ladies Hostel",
        "SVNIRTAR Academic Block / Main Gate",
        "SVNIRTAR Staff Quarters",
        "Olatpur PG / Private Room"
    )

    val defaults: List<OlatpurHotel> = listOf(
        OlatpurHotel(
            hotelId = "aryan_hotels",
            name = "Aryan Hotels",
            phone = "7870141912",
            deliveryOpen = true,
            deliveryFeeInr = 10,
            minOrderInr = 50,
            prepTimeLabel = "20–30 min",
            vegAvailable = true,
            nonVegAvailable = true,
            specialty = "Student veg/non-veg thali, egg curry & fried rice",
            menuItems = listOf(
                HotelMenuItem("ar_1", "Veg Student Thali", 60, veg = true, "Rice, Dal, Bhaja, Aloo Curry"),
                HotelMenuItem("ar_2", "Egg Curry Meal (2 eggs)", 75, veg = false, "Rice, Dal, Egg Curry"),
                HotelMenuItem("ar_3", "Chicken Thali", 110, veg = false, "Rice, Dal, Chicken Curry, Salad"),
                HotelMenuItem("ar_4", "Veg Chowmein / Fried Rice", 65, veg = true, "Full plate"),
                HotelMenuItem("ar_5", "Egg Roll", 45, veg = false, "Double egg wrap")
            )
        ),
        OlatpurHotel(
            hotelId = "mamali_restaurant",
            name = "Mamali Restaurant",
            phone = "7870151912",
            deliveryOpen = true,
            deliveryFeeInr = 10,
            minOrderInr = 60,
            prepTimeLabel = "25–35 min",
            vegAvailable = true,
            nonVegAvailable = true,
            specialty = "Homestyle Odia meals, fish curry & roti-tadka",
            menuItems = listOf(
                HotelMenuItem("mm_1", "Odia Veg Meal", 65, veg = true, "Rice, Dalma, Saaga, Papad"),
                HotelMenuItem("mm_2", "Rohu Fish Curry Meal", 105, veg = false, "2 pcs fish, Rice, Dal"),
                HotelMenuItem("mm_3", "4 Roti + Tadka Dal", 55, veg = true, "Fresh tawa roti"),
                HotelMenuItem("mm_4", "Egg Tadka + 4 Roti", 75, veg = false, "High protein dinner"),
                HotelMenuItem("mm_5", "Chicken Kassa (Half)", 100, veg = false, "4 pcs with gravy")
            )
        ),
        OlatpurHotel(
            hotelId = "ganesh_bhai_hotel",
            name = "Ganesh Bhai Hotel",
            phone = "9988556624",
            deliveryOpen = true,
            deliveryFeeInr = 5,
            minOrderInr = 40,
            prepTimeLabel = "15–25 min",
            vegAvailable = true,
            nonVegAvailable = true,
            specialty = "Most affordable hostel meals, pakhala & egg bhurji",
            menuItems = listOf(
                HotelMenuItem("gb_1", "Budget Rice & Dalma", 45, veg = true, "Best daily value"),
                HotelMenuItem("gb_2", "Pakhala Thali (Veg)", 55, veg = true, "Badi Chura, Saaga, Bhaja"),
                HotelMenuItem("gb_3", "Egg Bhurji + 3 Roti", 55, veg = false, "2 eggs cooked fresh"),
                HotelMenuItem("gb_4", "Soya Badi Curry Meal", 50, veg = true, "High protein veg"),
                HotelMenuItem("gb_5", "Boiled Egg Plate (3 eggs)", 35, veg = false, "With onion & masala")
            )
        ),
        OlatpurHotel(
            hotelId = "sahichandan_restaurant",
            name = "Sahichandan Restaurant",
            phone = "6234651244",
            deliveryOpen = true,
            deliveryFeeInr = 10,
            minOrderInr = 60,
            prepTimeLabel = "25–35 min",
            vegAvailable = true,
            nonVegAvailable = true,
            specialty = "Paneer curry, biryani & evening tiffin",
            menuItems = listOf(
                HotelMenuItem("sc_1", "Chicken Biryani (Single)", 110, veg = false, "With raita & gravy"),
                HotelMenuItem("sc_2", "Veg Biryani", 85, veg = true, "With raita"),
                HotelMenuItem("sc_3", "Matar Paneer + 4 Roti", 100, veg = true, "Rich student dinner"),
                HotelMenuItem("sc_4", "Chicken Fried Rice", 95, veg = false, "Full plate"),
                HotelMenuItem("sc_5", "Masala Dosa", 50, veg = true, "With sambar & chutney")
            )
        ),
        OlatpurHotel(
            hotelId = "maharaja_restaurant",
            name = "Maharaja Restaurant",
            phone = "7576724513",
            deliveryOpen = true,
            deliveryFeeInr = 15,
            minOrderInr = 70,
            prepTimeLabel = "30–40 min",
            vegAvailable = true,
            nonVegAvailable = true,
            specialty = "Full thali combos, chilli chicken & paratha",
            menuItems = listOf(
                HotelMenuItem("mh_1", "Maharaja Veg Thali", 85, veg = true, "Rice, 2 Roti, Dal, Paneer, Sweet"),
                HotelMenuItem("mh_2", "Special Chicken Thali", 130, veg = false, "Rice, 2 Roti, Chicken, Dal"),
                HotelMenuItem("mh_3", "Aloo Paratha (2 pcs) + Curd", 60, veg = true, "With pickle"),
                HotelMenuItem("mh_4", "Chilli Chicken (Half)", 110, veg = false, "Spicy dry/gravy"),
                HotelMenuItem("mh_5", "Egg Fried Rice + Chilli Soya", 105, veg = false, "Combo box")
            )
        )
    )

    fun mergeWithCloud(cloudHotels: List<HotelProfileDoc>): List<OlatpurHotel> {
        val cloudById = cloudHotels.associateBy { it.id }
        val mergedDefaults = defaults.map { base ->
            val cloud = cloudById[base.hotelId]
            if (cloud != null) {
                base.copy(
                    ownerUid = cloud.ownerUid,
                    name = cloud.name.ifBlank { base.name },
                    phone = cloud.phone.ifBlank { base.phone },
                    deliveryOpen = cloud.deliveryOpen,
                    deliveryFeeInr = cloud.deliveryFeeInr.toInt().coerceIn(0, 100),
                    minOrderInr = cloud.minOrderInr.toInt().coerceIn(0, 1000),
                    prepTimeLabel = cloud.prepTimeLabel.ifBlank { base.prepTimeLabel },
                    vegAvailable = cloud.vegAvailable,
                    nonVegAvailable = cloud.nonVegAvailable,
                    specialty = cloud.specialty.ifBlank { base.specialty },
                    upiId = cloud.upiId.trim(),
                    registeredOnCloud = true
                )
            } else {
                base
            }
        }
        val defaultIds = defaults.map { it.hotelId }.toSet()
        val extraCloudHotels = cloudHotels
            .filter { it.id !in defaultIds && it.id.isNotBlank() }
            .map { cloud ->
                OlatpurHotel(
                    hotelId = cloud.id,
                    ownerUid = cloud.ownerUid,
                    name = cloud.name,
                    phone = cloud.phone,
                    deliveryOpen = cloud.deliveryOpen,
                    deliveryFeeInr = cloud.deliveryFeeInr.toInt().coerceIn(0, 100),
                    minOrderInr = cloud.minOrderInr.toInt().coerceIn(0, 1000),
                    prepTimeLabel = cloud.prepTimeLabel.ifBlank { "25–35 min" },
                    vegAvailable = cloud.vegAvailable,
                    nonVegAvailable = cloud.nonVegAvailable,
                    specialty = cloud.specialty.ifBlank { "Local Olatpur kitchen near SVNIRTAR" },
                    upiId = cloud.upiId.trim(),
                    menuItems = listOf(
                        HotelMenuItem("${cloud.id}_veg", "Veg Meal / Thali", 65, veg = true, "Call/WhatsApp for today's menu"),
                        HotelMenuItem("${cloud.id}_egg", "Egg Curry Meal", 80, veg = false, "Call/WhatsApp for today's menu"),
                        HotelMenuItem("${cloud.id}_chk", "Chicken Meal", 115, veg = false, "Call/WhatsApp for today's menu")
                    ),
                    registeredOnCloud = true
                )
            }
        return mergedDefaults + extraCloudHotels
    }
}
