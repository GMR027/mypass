package app.mypass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ExpiryNotificationTest {
    @Test
    fun uses_different_keys_for_upcoming_and_expired_notifications() {
        val soon = expirySystemNotificationKey("pass-1", "2026-11-30", 2)
        val expired = expirySystemNotificationKey("pass-1", "2026-11-30", -1)

        assertNotEquals(soon, expired)
        assertEquals("expiry-notify:pass-1:2026-11-30:soon", soon)
        assertEquals("expiry-notify:pass-1:2026-11-30:expired", expired)
    }

    @Test
    fun changing_the_expiry_date_creates_a_new_key() {
        val first = expirySystemNotificationKey("pass-1", "2026-11-30", 2)
        val second = expirySystemNotificationKey("pass-1", "2026-12-15", 17)

        assertNotEquals(first, second)
    }
}
