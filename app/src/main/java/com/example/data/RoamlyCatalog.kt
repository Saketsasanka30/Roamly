package com.example.data

import androidx.annotation.DrawableRes
import com.example.R
import com.example.model.DestinationCatalogItem
import com.example.model.FlightOffer
import com.example.model.HotelOffer
import com.example.model.RestaurantSpot
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

object RoamlyCatalog {

    @DrawableRes
    fun coverDrawableForKey(key: String): Int = when (key.lowercase()) {
        "ireland" -> R.drawable.img_dest_ireland_1796296606869
        "norway" -> R.drawable.img_dest_norway_1796296606699
        "japan" -> R.drawable.img_dest_japan_1796296607094
        else -> R.drawable.img_hero_journey_1796296606085
    }

    val destinations: List<DestinationCatalogItem> = listOf(
        DestinationCatalogItem(
            id = "ireland",
            name = "Ireland",
            country = "Ireland",
            region = "Europe",
            priceFromUsd = 3200,
            description = "Emerald meadows, rugged coastal cliffs, and village walks along the Wild Atlantic Way.",
            curated = true,
            coverKey = "ireland",
            tags = listOf("Top Picks", "Europe", "Quick Escapes", "Adventure"),
            bestTime = "May to September",
            avgDailyBudgetUsd = 220,
            airportCode = "DUB",
            lat = 52.9715,
            lng = -9.4309,
            highlights = listOf("Cliffs of Moher", "Dingle Peninsula", "Galway Latin Quarter", "Trinity College Library")
        ),
        DestinationCatalogItem(
            id = "norway",
            name = "Norway",
            country = "Norway",
            region = "Europe",
            priceFromUsd = 4100,
            description = "Majestic fjords, aurora skies, and timber hamlets along mirror water.",
            curated = false,
            coverKey = "norway",
            tags = listOf("Top Picks", "Europe", "Luxury", "Adventure", "Mountain"),
            bestTime = "June to August / Feb",
            avgDailyBudgetUsd = 290,
            airportCode = "OSL",
            lat = 68.2086,
            lng = 13.8819,
            highlights = listOf("Lofoten Islands", "Geirangerfjord", "Reinebringen Ridge", "Bergen Bryggen")
        ),
        DestinationCatalogItem(
            id = "japan",
            name = "Japan",
            country = "Japan",
            region = "Asia",
            priceFromUsd = 3800,
            description = "Cedar shrines, blooming sakura, and lantern-lit alleys shaped by local craft.",
            curated = true,
            coverKey = "japan",
            tags = listOf("Top Picks", "Asia", "Hidden Gems", "Solo", "Family"),
            bestTime = "March to May / October",
            avgDailyBudgetUsd = 195,
            airportCode = "KIX",
            lat = 35.0116,
            lng = 135.7681,
            highlights = listOf("Fushimi Inari Taisha", "Arashiyama Bamboo Grove", "Gion Evening Walk", "Naoshima Art Island")
        ),
        DestinationCatalogItem(
            id = "iceland",
            name = "Iceland",
            country = "Iceland",
            region = "Europe",
            priceFromUsd = 4500,
            description = "Volcanic glaciers, geothermal lagoons, and silent black-sand coasts.",
            curated = false,
            coverKey = "iceland",
            tags = listOf("Europe", "Adventure", "Hidden Gems", "Quick Escapes"),
            bestTime = "June to September",
            avgDailyBudgetUsd = 310,
            airportCode = "KEF",
            lat = 64.1466,
            lng = -21.9426,
            highlights = listOf("Sky Lagoon", "Vik Black Sand Beach", "Jokulsarlon Glacier", "Golden Circle")
        ),
        DestinationCatalogItem(
            id = "patagonia",
            name = "Patagonia",
            country = "Chile",
            region = "South America",
            priceFromUsd = 3600,
            description = "Granite spires, turquoise glacial lakes, and windswept steppe trails.",
            curated = true,
            coverKey = "norway",
            tags = listOf("South America", "Adventure", "Mountain", "Hidden Gems"),
            bestTime = "November to March",
            avgDailyBudgetUsd = 180,
            airportCode = "PUQ",
            lat = -50.9423,
            lng = -73.4068,
            highlights = listOf("Torres del Paine", "Grey Glacier Boat", "El Chalten Fitz Roy", "Puerto Natales")
        ),
        DestinationCatalogItem(
            id = "oaxaca",
            name = "Oaxaca",
            country = "Mexico",
            region = "North America",
            priceFromUsd = 1650,
            description = "Terracotta courtyards, artisanal markets, and culinary heritage.",
            curated = true,
            coverKey = "ireland",
            tags = listOf("Budget", "Solo", "Quick Escapes", "Hidden Gems"),
            bestTime = "October to April",
            avgDailyBudgetUsd = 110,
            airportCode = "OAX",
            lat = 17.0732,
            lng = -96.7266,
            highlights = listOf("Monte Alban", "Hierve el Agua", "Mercado 20 de Noviembre", "Jalatlaco Quarter")
        )
    )

    val flights: List<FlightOffer> = listOf(
        FlightOffer(
            id = "fl_dub",
            airline = "Aer Lingus / Etihad",
            route = "DEL -> DUB",
            airportFrom = "DEL (BOM nearby)",
            airportTo = "DUB",
            duration = "11h 45m",
            stops = "1 Stop",
            baggageInfo = "1 carry-on + 23kg checked included",
            priceUsd = 640,
            trendPrices = listOf(780, 720, 690, 640, 660, 740, 810),
            cheapestMonth = "May"
        ),
        FlightOffer(
            id = "fl_kix",
            airline = "ANA / JAL",
            route = "DEL -> KIX",
            airportFrom = "DEL",
            airportTo = "KIX (ITM nearby)",
            duration = "9h 40m",
            stops = "Nonstop / 1 Stop",
            baggageInfo = "2x 23kg checked + carry-on",
            priceUsd = 790,
            trendPrices = listOf(1020, 910, 840, 790, 810, 950, 1080),
            cheapestMonth = "November"
        ),
        FlightOffer(
            id = "fl_osl",
            airline = "Finnair / SAS",
            route = "BOM -> OSL",
            airportFrom = "BOM (DEL nearby)",
            airportTo = "OSL",
            duration = "10h 35m",
            stops = "1 Stop",
            baggageInfo = "1 carry-on + 23kg checked",
            priceUsd = 580,
            trendPrices = listOf(690, 650, 610, 580, 600, 710, 790),
            cheapestMonth = "October"
        ),
        FlightOffer(
            id = "fl_kef",
            airline = "Lufthansa / Icelandair",
            route = "DEL -> KEF",
            airportFrom = "DEL",
            airportTo = "KEF",
            duration = "12h 25m",
            stops = "1 Stop",
            baggageInfo = "1 carry-on included",
            priceUsd = 670,
            trendPrices = listOf(790, 740, 695, 670, 710, 810, 840),
            cheapestMonth = "April"
        )
    )

    val hotels: List<HotelOffer> = listOf(
        HotelOffer(
            id = "ht_kyoto",
            name = "Ace Hotel Kyoto",
            destination = "Japan",
            rating = 4.8,
            reviewCount = 1240,
            pricePerNightUsd = 265,
            amenities = listOf("Wi-Fi", "Breakfast", "Courtyard", "Bicycle Rental"),
            checkIn = "15:00",
            checkOut = "12:00",
            neighborhood = "Nakagyo Ward"
        ),
        HotelOffer(
            id = "ht_galway",
            name = "The Dean Galway",
            destination = "Ireland",
            rating = 4.7,
            reviewCount = 890,
            pricePerNightUsd = 210,
            amenities = listOf("Thermal Pool", "Rooftop Bar", "Gym", "Wi-Fi"),
            checkIn = "15:00",
            checkOut = "11:00",
            neighborhood = "Prospect Hill"
        ),
        HotelOffer(
            id = "ht_lofoten",
            name = "Hattvika Lodge",
            destination = "Norway",
            rating = 4.9,
            reviewCount = 530,
            pricePerNightUsd = 310,
            amenities = listOf("Fjord Sauna", "Kayaks", "Kitchenette", "EV Charge"),
            checkIn = "16:00",
            checkOut = "11:00",
            neighborhood = "Ballstad Harbour"
        ),
        HotelOffer(
            id = "ht_iceland",
            name = "Edition Reykjavik",
            destination = "Iceland",
            rating = 4.8,
            reviewCount = 670,
            pricePerNightUsd = 360,
            amenities = listOf("Spa", "Harbour View", "Fine Dining", "Concierge"),
            checkIn = "15:00",
            checkOut = "12:00",
            neighborhood = "Old Harbour"
        )
    )

    val restaurants: List<RestaurantSpot> = listOf(
        RestaurantSpot(
            id = "rs_kyoto",
            name = "Kikunoi Roan",
            destination = "Japan",
            cuisine = "Kaiseki",
            priceTier = "Fine Dining",
            rating = 4.9,
            hours = "17:00 to 22:00",
            highlightDish = "Seasonal Bamboo & Yuzu Dashi"
        ),
        RestaurantSpot(
            id = "rs_ireland",
            name = "Kai Restaurant",
            destination = "Ireland",
            cuisine = "Modern Irish",
            priceTier = "Mid-range",
            rating = 4.8,
            hours = "12:00 to 21:30",
            highlightDish = "Wild Atlantic Hake & Seaweed Butter"
        ),
        RestaurantSpot(
            id = "rs_norway",
            name = "Fiskekrogen",
            destination = "Norway",
            cuisine = "Nordic Seafood",
            priceTier = "Fine Dining",
            rating = 4.7,
            hours = "16:00 to 23:00",
            highlightDish = "Arctic Char & Smoked Trout Roe"
        ),
        RestaurantSpot(
            id = "rs_oaxaca",
            name = "Casa Oaxaca",
            destination = "Mexico",
            cuisine = "Oaxacan",
            priceTier = "Mid-range",
            rating = 4.8,
            hours = "13:00 to 22:30",
            highlightDish = "Mole Negro & Heirloom Corn Tetela"
        )
    )

    val currencyRatesFromUsd: Map<String, Double> = mapOf(
        "INR" to 85.0,
        "USD" to 1.0,
        "EUR" to 0.92,
        "GBP" to 0.79,
        "JPY" to 149.5,
        "NOK" to 10.6,
        "ISK" to 137.0,
        "MXN" to 17.2
    )

    fun convertFromUsd(amountUsd: Double, targetCurrency: String): Double {
        val rate = currencyRatesFromUsd[targetCurrency.uppercase()] ?: 85.0
        return amountUsd * rate
    }

    fun convert(amount: Double, fromCurrency: String, toCurrency: String): Double {
        val fromRate = currencyRatesFromUsd[fromCurrency.uppercase()] ?: 85.0
        val toRate = currencyRatesFromUsd[toCurrency.uppercase()] ?: 85.0
        if (fromRate <= 0.0) return amount
        return (amount / fromRate) * toRate
    }

    fun currencySymbol(code: String): String = when (code.uppercase()) {
        "INR" -> "₹"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "JPY" -> "¥"
        "NOK" -> "kr "
        "ISK" -> "kr "
        "MXN" -> "MX$"
        else -> "₹"
    }

    fun formatMoney(amount: Double, currencyCode: String): String {
        val code = currencyCode.uppercase()
        val symbol = currencySymbol(code)
        val locale = if (code == "INR") Locale("en", "IN") else Locale.US
        val formatted = NumberFormat.getNumberInstance(locale).format(amount.roundToLong())
        return "$symbol$formatted"
    }

    fun formatFromUsd(amountUsd: Double, targetCurrency: String): String {
        return formatMoney(convertFromUsd(amountUsd, targetCurrency), targetCurrency)
    }
}
