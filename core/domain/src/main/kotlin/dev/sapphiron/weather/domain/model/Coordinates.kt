package dev.sapphiron.weather.domain.model

data class CoordinateCandidate(
    val latitude: Double,
    val longitude: Double,
)

object CoordinateParser {
    private val NUMBER = Regex("^[+-]?(?:\\d+(?:\\.\\d+)?|\\.\\d+)$")
    private val SEPARATORS = Regex("[\\s,;]+")

    fun parse(query: String): CoordinateCandidate? {
        val tokens = query.trim().split(SEPARATORS).filter { it.isNotEmpty() }
        if (tokens.size != 2 || tokens.any { !NUMBER.matches(it) }) {
            return null
        }
        val longitude = tokens[0].toDoubleOrNull() ?: return null
        val latitude = tokens[1].toDoubleOrNull() ?: return null
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
            return null
        }
        return CoordinateCandidate(latitude = latitude, longitude = longitude)
    }
}
