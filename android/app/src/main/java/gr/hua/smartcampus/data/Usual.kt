package gr.hua.smartcampus.data

data class Usual(
    val weight_min_over_80: Double,
    val weight_min_over_1000: Double,
    val weight_avg_co2: Double,
    val weight_avg_occupancy: Double,
    val profile_avg_humidity:Map<String, Double>,
    val profile_avg_occupancy:Map<String, Double>,
    val profile_avg_co2:Map<String, Double>,
    val profile_min_over_1000:Map<String, Double>,
    val profile_min_over_80:Map<String, Double>,
    val profile_avg_temperature:Map<String, Double>
)
