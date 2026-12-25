package app.meridian.domain

data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int
) : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val regex = Regex("^v?([0-9]+)\\.([0-9]+)\\.([0-9]+)$")

        fun parse(raw: String): SemVer? {
            val match = regex.matchEntire(raw.trim()) ?: return null
            val major = match.groupValues[1].toIntOrNull() ?: return null
            val minor = match.groupValues[2].toIntOrNull() ?: return null
            val patch = match.groupValues[3].toIntOrNull() ?: return null
            return SemVer(major, minor, patch)
        }
    }
}

sealed class ParsedApkVersion {
    data class Semantic(val version: SemVer) : ParsedApkVersion()
    data class Legacy(val code: Int) : ParsedApkVersion()
}

object UpdateLogic {
    private val semverApkRegex = Regex("^meridian-([0-9]+\\.[0-9]+\\.[0-9]+)\\.apk$")
    private val legacyApkRegex = Regex("^meridian-v([0-9]+)\\.apk$")

    fun isNewer(candidate: Int, current: Int): Boolean = candidate > current

    fun isNewerVersion(candidate: String, current: String): Boolean {
        val candidateVer = SemVer.parse(candidate) ?: return false
        val currentVer = SemVer.parse(current) ?: return false
        return candidateVer > currentVer
    }

    fun isNewerSemVer(candidate: SemVer, current: SemVer): Boolean = candidate > current

    fun versionFromName(name: String): Int? =
        legacyApkRegex.matchEntire(name)?.groupValues?.get(1)?.toIntOrNull()

    fun semVerFromName(name: String): SemVer? {
        val raw = semverApkRegex.matchEntire(name)?.groupValues?.get(1) ?: return null
        return SemVer.parse(raw)
    }

    fun parseApkName(name: String): ParsedApkVersion? {
        semVerFromName(name)?.let { return ParsedApkVersion.Semantic(it) }
        versionFromName(name)?.let { return ParsedApkVersion.Legacy(it) }
        return null
    }
}
