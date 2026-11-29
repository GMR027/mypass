package app.mypass

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PassRetentionTest {
    private val today = LocalDate.of(2026, 11, 28)

    private fun item(
        type: String = "ticket",
        state: String = "active",
        expiresAt: String? = null,
        pendingAction: String? = null,
    ): LocalItem {
        return LocalItem(
            id = "item-1",
            type = type,
            state = state,
            encryptedMetadata = "",
            blobId = null,
            version = 1,
            expiresAt = expiresAt,
            localPath = null,
            pendingUpload = true,
            updatedAt = today.toString(),
            pendingAction = pendingAction,
        )
    }

    @Test
    fun archives_passes_expired_more_than_six_months_ago() {
        val pass = item(expiresAt = "2026-05-27")
        assertTrue(PassRetention.shouldArchive(pass, today))
    }

    @Test
    fun keeps_passes_within_the_last_six_months() {
        val pass = item(expiresAt = "2026-06-01")
        assertFalse(PassRetention.shouldArchive(pass, today))
    }

    @Test
    fun ignores_documents_credentials_and_transferred_passes() {
        assertFalse(PassRetention.shouldArchive(item(type = "document", expiresAt = "2026-01-01"), today))
        assertFalse(PassRetention.shouldArchive(item(type = "credential", expiresAt = "2026-01-01"), today))
        assertFalse(PassRetention.shouldArchive(item(state = "transferred", expiresAt = "2026-01-01"), today))
    }

    @Test
    fun ignores_passes_without_an_expiry_date_or_pending_deletion() {
        assertFalse(PassRetention.shouldArchive(item(expiresAt = null), today))
        assertFalse(PassRetention.shouldArchive(item(expiresAt = "2026-01-01", pendingAction = "delete"), today))
    }
}
