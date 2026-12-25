package app.meridian

import app.meridian.domain.UpdateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {
    @Test
    fun versionsAreComparedNumerically() {
        assertTrue(UpdateLogic.isNewer(10, 2))
        assertFalse(UpdateLogic.isNewer(2, 10))
        assertFalse(UpdateLogic.isNewer(2, 2))
        assertEquals(10, UpdateLogic.versionFromName("meridian-v10.apk"))
        assertEquals(null, UpdateLogic.versionFromName("meridian-v2.apk.backup"))
    }
}
