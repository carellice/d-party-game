package app.dpartygame

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinTest {
    @Test
    fun onlyOnePinOpens() {
        val right = (0..999_999).map { it.toString().padStart(PIN_LENGTH, '0') }.filter(::pinIsRight)
        assertTrue(right.size == 1)
        assertFalse(pinIsRight(""))
    }
}
