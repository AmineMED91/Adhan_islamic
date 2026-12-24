package com.adhanislamic.core

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class Wilaya(val code: Int, val french: String, val arabic: String, val place: Coordinates)

/** Les 69 wilayas, situées à leur chef-lieu. Coordonnées : GeoNames (CC BY 4.0). */
object Wilayas {
    val all = listOf(
        Wilaya(1, "Adrar", "أدرار", Coordinates(27.8743, -0.2939)),
        Wilaya(2, "Chlef", "الشلف", Coordinates(36.1653, 1.3345)),
        Wilaya(3, "Laghouat", "الأغواط", Coordinates(33.8000, 2.8651)),
        Wilaya(4, "Oum El Bouaghi", "أم البواقي", Coordinates(35.8754, 7.1135)),
        Wilaya(5, "Batna", "باتنة", Coordinates(35.5560, 6.1741)),
        Wilaya(6, "Béjaïa", "بجاية", Coordinates(36.7559, 5.0843)),
        Wilaya(7, "Biskra", "بسكرة", Coordinates(34.8504, 5.7281)),
        Wilaya(8, "Béchar", "بشار", Coordinates(31.6167, -2.2167)),
        Wilaya(9, "Blida", "البليدة", Coordinates(36.4700, 2.8277)),
        Wilaya(10, "Bouira", "البويرة", Coordinates(36.3749, 3.9020)),
        Wilaya(11, "Tamanrasset", "تمنراست", Coordinates(22.7850, 5.5228)),
        Wilaya(12, "Tébessa", "تبسة", Coordinates(35.4042, 8.1242)),
        Wilaya(13, "Tlemcen", "تلمسان", Coordinates(34.8783, -1.3150)),
        Wilaya(14, "Tiaret", "تيارت", Coordinates(35.3710, 1.3170)),
        Wilaya(15, "Tizi Ouzou", "تيزي وزو", Coordinates(36.7118, 4.0459)),
        Wilaya(16, "Alger", "الجزائر", Coordinates(36.7538, 3.0588)),
        Wilaya(17, "Djelfa", "الجلفة", Coordinates(34.6728, 3.2630)),
        Wilaya(18, "Jijel", "جيجل", Coordinates(36.8210, 5.7635)),
        Wilaya(19, "Sétif", "سطيف", Coordinates(36.1911, 5.4137)),
        Wilaya(20, "Saïda", "سعيدة", Coordinates(34.8303, 0.1517)),
        Wilaya(21, "Skikda", "سكيكدة", Coordinates(36.8762, 6.9092)),
        Wilaya(22, "Sidi Bel Abbès", "سيدي بلعباس", Coordinates(35.1899, -0.6309)),
        Wilaya(23, "Annaba", "عنابة", Coordinates(36.9000, 7.7667)),
        Wilaya(24, "Guelma", "قالمة", Coordinates(36.4621, 7.4261)),
        Wilaya(25, "Constantine", "قسنطينة", Coordinates(36.3650, 6.6147)),
        Wilaya(26, "Médéa", "المدية", Coordinates(36.2642, 2.7539)),
        Wilaya(27, "Mostaganem", "مستغانم", Coordinates(35.9312, 0.0892)),
        Wilaya(28, "M'Sila", "المسيلة", Coordinates(35.7089, 4.5372)),
        Wilaya(29, "Mascara", "معسكر", Coordinates(35.3966, 0.1403)),
        Wilaya(30, "Ouargla", "ورقلة", Coordinates(31.9493, 5.3250)),
        Wilaya(31, "Oran", "وهران", Coordinates(35.6991, -0.6359)),
        Wilaya(32, "El Bayadh", "البيض", Coordinates(33.6832, 1.0193)),
        Wilaya(33, "Illizi", "إليزي", Coordinates(26.4833, 8.4667)),
        Wilaya(34, "Bordj Bou Arreridj", "برج بوعريريج", Coordinates(36.0739, 4.7614)),
        Wilaya(35, "Boumerdès", "بومرداس", Coordinates(36.7664, 3.4772)),
        Wilaya(36, "El Tarf", "الطارف", Coordinates(36.7672, 8.3138)),
        Wilaya(37, "Tindouf", "تندوف", Coordinates(27.6711, -8.1474)),
        Wilaya(38, "Tissemsilt", "تيسمسيلت", Coordinates(35.6072, 1.8108)),
        Wilaya(39, "El Oued", "الوادي", Coordinates(33.3561, 6.8632)),
        Wilaya(40, "Khenchela", "خنشلة", Coordinates(35.4358, 7.1433)),
        Wilaya(41, "Souk Ahras", "سوق أهراس", Coordinates(36.2864, 7.9511)),
        Wilaya(42, "Tipaza", "تيبازة", Coordinates(36.5897, 2.4489)),
        Wilaya(43, "Mila", "ميلة", Coordinates(36.4503, 6.2644)),
        Wilaya(44, "Aïn Defla", "عين الدفلى", Coordinates(36.2641, 1.9679)),
        Wilaya(45, "Naâma", "النعامة", Coordinates(33.2667, -0.3167)),
        Wilaya(46, "Aïn Témouchent", "عين تموشنت", Coordinates(35.2975, -1.1404)),
        Wilaya(47, "Ghardaïa", "غرداية", Coordinates(32.4909, 3.6735)),
        Wilaya(48, "Relizane", "غليزان", Coordinates(35.7373, 0.5560)),
        Wilaya(49, "Timimoun", "تيميمون", Coordinates(29.2642, 0.2358)),
        Wilaya(50, "Bordj Badji Mokhtar", "برج باجي مختار", Coordinates(21.3289, 0.9542)),
        Wilaya(51, "Ouled Djellal", "أولاد جلال", Coordinates(34.4300, 5.0614)),
        Wilaya(52, "Béni Abbès", "بني عباس", Coordinates(30.1331, -2.1661)),
        Wilaya(53, "In Salah", "عين صالح", Coordinates(27.1968, 2.4791)),
        Wilaya(54, "In Guezzam", "عين قزام", Coordinates(19.5736, 5.7681)),
        Wilaya(55, "Touggourt", "تقرت", Coordinates(33.1108, 6.0700)),
        Wilaya(56, "Djanet", "جانت", Coordinates(24.5553, 9.4850)),
        Wilaya(57, "El M'Ghair", "المغير", Coordinates(33.9514, 5.9222)),
        Wilaya(58, "El Meniaa", "المنيعة", Coordinates(30.5756, 2.8842)),
        Wilaya(59, "Aflou", "أفلو", Coordinates(34.1128, 2.1023)),
        Wilaya(60, "Barika", "بريكة", Coordinates(35.3890, 5.3658)),
        Wilaya(61, "El Kantara", "القنطرة", Coordinates(35.2253, 5.7078)),
        Wilaya(62, "Bir El Ater", "بئر العاتر", Coordinates(34.7449, 8.0602)),
        Wilaya(63, "El Aricha", "العريشة", Coordinates(34.2228, -1.2564)),
        Wilaya(64, "Ksar Chellala", "قصر الشلالة", Coordinates(35.2122, 2.3189)),
        Wilaya(65, "Aïn Oussera", "عين وسارة", Coordinates(35.4514, 2.9058)),
        Wilaya(66, "Messaad", "مسعد", Coordinates(34.1543, 3.5031)),
        Wilaya(67, "Ksar El Boukhari", "قصر البخاري", Coordinates(35.8889, 2.7491)),
        Wilaya(68, "Bou Saâda", "بوسعادة", Coordinates(35.2086, 4.1740)),
        Wilaya(69, "El Abiodh Sidi Cheikh", "الأبيض سيدي الشيخ", Coordinates(32.8930, 0.5484)),
    )

    private val byCode = all.associateBy { it.code }
    val algiers = byCode.getValue(16)

    fun find(code: Int): Wilaya? = byCode[code]

    /** Chef-lieu le plus proche, ou `null` au-delà de [maxKilometers]. */
    fun nearest(place: Coordinates, maxKilometers: Double = 200.0): Wilaya? =
        all.map { it to distance(it.place, place) }
            .minBy { it.second }
            .takeIf { it.second <= maxKilometers }
            ?.first

    private fun distance(a: Coordinates, b: Coordinates): Double {
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val h = sin((lat2 - lat1) / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 2 * 6371 * asin(sqrt(h))
    }
}
