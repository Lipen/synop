package dev.sapphiron.weather.domain.model

data class CoordinateCandidate(
    val latitude: Double,
    val longitude: Double,
)

object CoordinateParser {
    private val NUMBER = Regex("^[+-]?(?:\\d+(?:\\.\\d+)?|\\.\\d+)$")
    private val SEPARATORS = Regex("[\\s,;]+")

    fun parse(query: String): List<CoordinateCandidate> {
        val tokens = query.trim().split(SEPARATORS).filter { it.isNotEmpty() }
        if (tokens.size != 2 || tokens.any { !NUMBER.matches(it) }) {
            return emptyList()
        }
        val first = tokens[0].toDoubleOrNull() ?: return emptyList()
        val second = tokens[1].toDoubleOrNull() ?: return emptyList()
        val firstLatitude = first in -90.0..90.0
        val secondLatitude = second in -90.0..90.0
        val firstLongitude = first in -180.0..180.0
        val secondLongitude = second in -180.0..180.0
        val candidates =
            when {
                !firstLatitude && firstLongitude && secondLatitude -> {
                    listOf(CoordinateCandidate(latitude = second, longitude = first))
                }

                !secondLatitude && secondLongitude && firstLatitude -> {
                    listOf(CoordinateCandidate(latitude = first, longitude = second))
                }

                firstLatitude && firstLongitude && secondLatitude && secondLongitude -> {
                    listOf(
                        CoordinateCandidate(latitude = first, longitude = second),
                        CoordinateCandidate(latitude = second, longitude = first),
                    ).distinct()
                }

                else -> {
                    emptyList()
                }
            }
        return candidates.filter {
            it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
        }
    }
}
