package app.meridian.domain

object UpdateLogic {
    fun isNewer(candidate: Int, current: Int): Boolean = candidate > current

    fun versionFromName(name: String): Int? =
        Regex("^meridian-v([0-9]+)\\.apk$").matchEntire(name)?.groupValues?.get(1)?.toIntOrNull()
}
