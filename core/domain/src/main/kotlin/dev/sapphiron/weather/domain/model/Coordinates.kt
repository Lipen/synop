package dev.sapphiron.weather.domain.model

import kotlin.math.abs

enum class CoordinateError {
    INCOMPLETE,
    INVALID_FORMAT,
    LATITUDE_OUT_OF_RANGE,
    LONGITUDE_OUT_OF_RANGE,
    CONTRADICTING_HEMISPHERE,
    SAME_AXIS,
}

sealed interface CoordinateParseResult {
    data object NotCoordinates : CoordinateParseResult

    data class Parsed(
        val latitude: Double,
        val longitude: Double,
    ) : CoordinateParseResult

    data class Invalid(
        val error: CoordinateError,
    ) : CoordinateParseResult
}

object CoordinateParser {
    private const val CYRILLIC_NORTH = 'С'
    private const val CYRILLIC_SOUTH = 'Ю'
    private const val CYRILLIC_EAST = 'В'
    private const val CYRILLIC_WEST = 'З'

    private val HAS_DIGIT = Regex("\\d")
    private val WORD = Regex("\\p{L}{2,}")
    private val COORDINATE_CHARS =
        Regex("^[0-9\\s.,;+\\-°º'\"′″NnSsEeWwСсЮюВвЗз]+$")
    private val COMMA_PAIR =
        Regex("^([+-]?\\d+)\\s*,\\s*([+-]?\\d+)$")
    private val LONE_NUMBER =
        Regex("^[+-]?(?:\\d+(?:[.,]\\d+)?|\\.\\d+)$")
    private val RUS_NORTH =
        Regex("(?iu)(?<![\\p{L}])с\\.?\\s*ш\\.?(?![\\p{L}])")
    private val RUS_SOUTH =
        Regex("(?iu)(?<![\\p{L}])ю\\.?\\s*ш\\.?(?![\\p{L}])")
    private val RUS_EAST =
        Regex("(?iu)(?<![\\p{L}])в\\.?\\s*д\\.?(?![\\p{L}])")
    private val RUS_WEST =
        Regex("(?iu)(?<![\\p{L}])з\\.?\\s*д\\.?(?![\\p{L}])")

    fun parse(query: String): CoordinateParseResult {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return CoordinateParseResult.NotCoordinates
        }
        val compactPair = COMMA_PAIR.replace(trimmed, "$1 $2")
        val normalized = normalizeDirections(compactPair)
        if (LONE_NUMBER.matches(normalized) || !looksLikeCoordinates(normalized)) {
            return CoordinateParseResult.NotCoordinates
        }
        val cursor = Cursor(normalized)
        try {
            val components = mutableListOf<Component>()
            while (true) {
                cursor.skipSeparators()
                if (cursor.atEnd()) {
                    break
                }
                components += cursor.readComponent()
                if (components.size > 2) {
                    return CoordinateParseResult.Invalid(CoordinateError.INVALID_FORMAT)
                }
            }
            return when (components.size) {
                0 -> CoordinateParseResult.NotCoordinates
                1 -> CoordinateParseResult.Invalid(CoordinateError.INCOMPLETE)
                else -> combine(components[0], components[1])
            }
        } catch (failure: CoordinateParseFailure) {
            return CoordinateParseResult.Invalid(failure.error)
        }
    }

    private fun normalizeDirections(value: String): String {
        var result = RUS_NORTH.replace(value, " N ")
        result = RUS_SOUTH.replace(result, " S ")
        result = RUS_EAST.replace(result, " E ")
        result = RUS_WEST.replace(result, " W ")
        return result
    }

    private fun looksLikeCoordinates(value: String): Boolean =
        HAS_DIGIT.containsMatchIn(value) &&
            (COORDINATE_CHARS.matches(value) || !WORD.containsMatchIn(value))

    private fun combine(
        first: Component,
        second: Component,
    ): CoordinateParseResult {
        val firstAxis = first.axis
        val secondAxis = second.axis
        val latitude: Double
        val longitude: Double
        when {
            firstAxis != null && secondAxis != null -> {
                if (firstAxis == secondAxis) {
                    return CoordinateParseResult.Invalid(CoordinateError.SAME_AXIS)
                }
                latitude = if (firstAxis == Axis.LATITUDE) first.value else second.value
                longitude = if (firstAxis == Axis.LONGITUDE) first.value else second.value
            }

            firstAxis == Axis.LATITUDE -> {
                latitude = first.value
                longitude = second.value
            }

            firstAxis == Axis.LONGITUDE -> {
                latitude = second.value
                longitude = first.value
            }

            secondAxis == Axis.LATITUDE -> {
                latitude = second.value
                longitude = first.value
            }

            secondAxis == Axis.LONGITUDE -> {
                latitude = first.value
                longitude = second.value
            }

            else -> {
                // Unlabelled pairs are latitude then longitude.
                latitude = first.value
                longitude = second.value
            }
        }
        return when {
            latitude !in -90.0..90.0 -> {
                CoordinateParseResult.Invalid(CoordinateError.LATITUDE_OUT_OF_RANGE)
            }

            longitude !in -180.0..180.0 -> {
                CoordinateParseResult.Invalid(CoordinateError.LONGITUDE_OUT_OF_RANGE)
            }

            else -> {
                CoordinateParseResult.Parsed(latitude, longitude)
            }
        }
    }

    private enum class Axis { LATITUDE, LONGITUDE }

    private data class Component(
        val value: Double,
        val axis: Axis?,
    )

    private class CoordinateParseFailure(
        val error: CoordinateError,
    ) : RuntimeException(null, null, false, false)

    private class Cursor(
        private val text: String,
    ) {
        private var index = 0

        fun atEnd(): Boolean = index >= text.length

        fun skipSeparators() {
            while (index < text.length &&
                (text[index].isWhitespace() || text[index] == ',' || text[index] == ';')
            ) {
                index++
            }
        }

        private fun skipWhitespace() {
            while (index < text.length && text[index].isWhitespace()) {
                index++
            }
        }

        private fun peek(): Char? = text.getOrNull(index)

        private fun startsNumber(): Boolean {
            val current = peek() ?: return false
            if (current.isDigit()) {
                return true
            }
            if (current == '.' || current == ',') {
                val next = text.getOrNull(index + 1)
                return next != null && next.isDigit()
            }
            return false
        }

        private fun readNumber(): Double? {
            val start = index
            var digits = 0
            val current = peek()
            if (current == '.' || current == ',') {
                val next = text.getOrNull(index + 1)
                if (next == null || !next.isDigit()) {
                    return null
                }
                index++
                while (index < text.length && text[index].isDigit()) {
                    digits++
                    index++
                }
            } else {
                while (index < text.length && text[index].isDigit()) {
                    digits++
                    index++
                }
                if (digits > 0 &&
                    index < text.length &&
                    (text[index] == '.' || text[index] == ',') &&
                    index + 1 < text.length &&
                    text[index + 1].isDigit()
                ) {
                    index++
                    while (index < text.length && text[index].isDigit()) {
                        digits++
                        index++
                    }
                }
            }
            if (digits == 0) {
                index = start
                return null
            }
            return text.substring(start, index).replace(',', '.').toDoubleOrNull()
        }

        private fun readHemisphere(): Char? {
            val current = peek() ?: return null
            val mapped =
                when (current.uppercaseChar()) {
                    'N', CYRILLIC_NORTH -> 'N'
                    'S', CYRILLIC_SOUTH -> 'S'
                    'E', CYRILLIC_EAST -> 'E'
                    'W', CYRILLIC_WEST -> 'W'
                    else -> return null
                }
            index++
            if (index < text.length && text[index] == '.') {
                index++
            }
            return mapped
        }

        fun readComponent(): Component {
            skipWhitespace()
            var hemisphere = readHemisphere()
            if (hemisphere != null) {
                skipWhitespace()
            }
            var sign: Char? = null
            if (peek() == '+' || peek() == '-') {
                sign = peek()
                index++
                skipWhitespace()
            }
            val degrees = readNumber() ?: fail(CoordinateError.INVALID_FORMAT)
            skipWhitespace()
            var minutes = 0.0
            var seconds = 0.0
            val degreeMark = peek()
            if (degreeMark == '°' || degreeMark == 'º') {
                index++
                val afterDegrees = index
                skipWhitespace()
                if (startsNumber()) {
                    val candidateMinutes = readNumber()
                    if (candidateMinutes != null) {
                        skipWhitespace()
                        val minuteMark = peek()
                        if (minuteMark == '\'' || minuteMark == '′') {
                            if (candidateMinutes >= 60.0) {
                                fail(CoordinateError.INVALID_FORMAT)
                            }
                            minutes = candidateMinutes
                            index++
                            skipWhitespace()
                            if (startsNumber()) {
                                val candidateSeconds = readNumber() ?: 0.0
                                if (candidateSeconds >= 60.0) {
                                    fail(CoordinateError.INVALID_FORMAT)
                                }
                                seconds = candidateSeconds
                                skipWhitespace()
                                val secondMark = peek()
                                if (secondMark == '"' || secondMark == '″') {
                                    index++
                                }
                            }
                        } else {
                            index = afterDegrees
                        }
                    }
                }
            }
            skipWhitespace()
            if (hemisphere == null) {
                val suffix = readHemisphere()
                if (suffix != null) {
                    hemisphere = suffix
                    skipWhitespace()
                }
            }
            val magnitude = degrees + minutes / 60.0 + seconds / 3600.0
            val hemisphereNegative = hemisphere == 'S' || hemisphere == 'W'
            if (hemisphere != null && sign != null) {
                val signNegative = sign == '-'
                if (signNegative != hemisphereNegative) {
                    fail(CoordinateError.CONTRADICTING_HEMISPHERE)
                }
            }
            val negative =
                if (hemisphere != null) {
                    hemisphereNegative
                } else {
                    sign == '-'
                }
            var value = if (negative) -magnitude else magnitude
            if (value == 0.0) {
                value = 0.0
            }
            val axis =
                when (hemisphere) {
                    'N', 'S' -> Axis.LATITUDE
                    'E', 'W' -> Axis.LONGITUDE
                    else -> null
                }
            if (axis == Axis.LATITUDE && abs(value) > 90.0) {
                fail(CoordinateError.LATITUDE_OUT_OF_RANGE)
            }
            if (axis == Axis.LONGITUDE && abs(value) > 180.0) {
                fail(CoordinateError.LONGITUDE_OUT_OF_RANGE)
            }
            return Component(value = value, axis = axis)
        }

        private fun fail(error: CoordinateError): Nothing = throw CoordinateParseFailure(error)
    }
}
