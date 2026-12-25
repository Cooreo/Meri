package app.meridian

import app.meridian.domain.ParsedApkVersion
import app.meridian.domain.SemVer
import app.meridian.domain.UpdateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {
    @Test
    fun legacyNumericVersionComparisonHandlesMultiDigit() {
        assertTrue(UpdateLogic.isNewer(10, 2))
        assertFalse(UpdateLogic.isNewer(2, 10))
        assertFalse(UpdateLogic.isNewer(4, 4))
    }

    @Test
    fun semanticVersionComparisonHandlesMultiDigitParts() {
        assertTrue(UpdateLogic.isNewerVersion("2.10.0", "2.9.0"))
        assertTrue(UpdateLogic.isNewerVersion("2.0.1", "2.0.0"))
        assertTrue(UpdateLogic.isNewerVersion("10.0.0", "2.99.99"))
        assertFalse(UpdateLogic.isNewerVersion("2.9.0", "2.10.0"))
        assertFalse(UpdateLogic.isNewerVersion("2.0.0", "2.0.0"))
        assertFalse(UpdateLogic.isNewerVersion("invalid", "2.0.0"))
    }

    @Test
    fun parsesNewAndLegacyApkNames() {
        assertEquals(SemVer(2, 0, 0), UpdateLogic.semVerFromName("meridian-2.0.0.apk"))
        assertEquals(SemVer(2, 10, 3), UpdateLogic.semVerFromName("meridian-2.10.3.apk"))
        assertNull(UpdateLogic.semVerFromName("meridian-v4.apk"))
        assertEquals(4, UpdateLogic.versionFromName("meridian-v4.apk"))
        assertEquals(12, UpdateLogic.versionFromName("meridian-v12.apk"))
        assertNull(UpdateLogic.versionFromName("meridian-2.0.0.apk"))
        assertEquals(ParsedApkVersion.Semantic(SemVer(2, 0, 1)), UpdateLogic.parseApkName("meridian-2.0.1.apk"))
        assertEquals(ParsedApkVersion.Legacy(4), UpdateLogic.parseApkName("meridian-v4.apk"))
        assertNull(UpdateLogic.parseApkName("README.md"))
        assertNull(UpdateLogic.parseApkName("meridian-2.0.apk"))
    }
}
