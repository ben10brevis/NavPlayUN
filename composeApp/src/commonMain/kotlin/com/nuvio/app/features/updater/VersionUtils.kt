package com.nuvio.app.features.updater

internal data class SemanticVersion(
    val numbers: List<Long>,
    val prerelease: List<String>,
) : Comparable<SemanticVersion> {
    constructor(
        major: Long,
        minor: Long,
        patch: Long,
        build: Long = 0L,
        prerelease: List<String> = emptyList(),
    ) : this(listOf(major, minor, patch, build), prerelease)

    override fun compareTo(other: SemanticVersion): Int {
        val maxSegments = maxOf(numbers.size, other.numbers.size)
        for (index in 0 until maxSegments) {
            val left = numbers.getOrElse(index) { 0L }
            val right = other.numbers.getOrElse(index) { 0L }
            compareValues(left, right).takeIf { it != 0 }?.let { return it }
        }

        if (prerelease.isEmpty() && other.prerelease.isEmpty()) return 0
        if (prerelease.isEmpty()) return 1
        if (other.prerelease.isEmpty()) return -1

        val sharedSize = minOf(prerelease.size, other.prerelease.size)
        for (index in 0 until sharedSize) {
            comparePrereleaseIdentifier(
                prerelease[index],
                other.prerelease[index]
            ).takeIf { it != 0 }?.let { return it }
        }
        return compareValues(prerelease.size, other.prerelease.size)
    }

    private fun comparePrereleaseIdentifier(left: String, right: String): Int {
        val leftNumeric = left.all(Char::isDigit)
        val rightNumeric = right.all(Char::isDigit)

        if (leftNumeric && rightNumeric) {
            val normalizedLeft = left.trimStart('0').ifEmpty { "0" }
            val normalizedRight = right.trimStart('0').ifEmpty { "0" }
            compareValues(normalizedLeft.length, normalizedRight.length)
                .takeIf { it != 0 }
                ?.let { return it }
            return normalizedLeft.compareTo(normalizedRight)
        }
        if (leftNumeric) return -1
        if (rightNumeric) return 1
        return left.compareTo(right)
    }
}

internal object VersionUtils {
    private val versionPattern = Regex(
        "^(\\d+(?:\\.\\d+)+)" +
            "(?:-([0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*))?" +
            "(?:\\+[0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*)?$"
    )

    fun normalize(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.trim().removePrefix("v").removePrefix("V")
    }

    fun parse(raw: String?): SemanticVersion? {
        val match = versionPattern.matchEntire(normalize(raw)) ?: return null
        val parsedNumbers = match.groupValues[1]
            .split('.')
            .map { part -> part.toLongOrNull() ?: return null }
        return SemanticVersion(
            numbers = parsedNumbers,
            prerelease = match.groupValues[2]
                .takeIf(String::isNotEmpty)
                ?.split('.')
                .orEmpty()
        )
    }

    fun isPrerelease(raw: String?): Boolean = parse(raw)?.prerelease?.isNotEmpty() == true

    fun isRemoteNewer(remote: String?, local: String?): Boolean {
        val remoteVersion = parse(remote) ?: return false
        val localVersion = parse(local) ?: return false
        return remoteVersion > localVersion
    }
}
