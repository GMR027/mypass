package app.mypass

import android.content.Context
import java.time.LocalDate

object PassRetention {
    private const val retentionMonths = 6L
    private const val trashDays = 30L

    fun cutoff(today: LocalDate = LocalDate.now()): LocalDate = today.minusMonths(retentionMonths)

    fun shouldArchive(item: LocalItem, today: LocalDate = LocalDate.now()): Boolean {
        if (item.state != "active" || item.type !in setOf("ticket", "card")) {
            return false
        }
        if (item.pendingAction == "delete") {
            return false
        }
        val expiry = parseExpiryDate(item.expiresAt) ?: return false
        return !expiry.isAfter(cutoff(today))
    }

    fun archiveOldPasses(context: Context, today: LocalDate = LocalDate.now()): Int {
        val store = VaultStore(context)
        val token = store.token()
        var archived = 0

        for (item in store.allItems()) {
            if (!shouldArchive(item, today)) {
                continue
            }
            val needsServer = !item.pendingUpload
            store.trashItem(item.id, pending = needsServer)
            if (needsServer && token != null) {
                runCatching { ApiClient.deleteItem(token, item.id) }
                    .onSuccess { store.clearPendingAction(item.id) }
            }
            archived += 1
        }

        return archived
    }

    fun purgeOldTrash(context: Context, today: LocalDate = LocalDate.now()): Int {
        val store = VaultStore(context)
        val token = store.token()
        val cutoff = today.minusDays(trashDays)
        var purged = 0

        for (item in store.allItems()) {
            if (item.state != "trashed") {
                continue
            }
            val deletedAt = parseExpiryDate(item.deletedAt) ?: continue
            if (deletedAt.isAfter(cutoff)) {
                continue
            }
            if (item.pendingAction == "delete") {
                if (token == null) {
                    continue
                }
                val deleted = runCatching { ApiClient.deleteItem(token, item.id) }.isSuccess
                if (!deleted) {
                    continue
                }
                store.clearPendingAction(item.id)
            }
            store.deleteItem(item.id)
            purged += 1
        }

        return purged
    }

    fun cleanup(context: Context, today: LocalDate = LocalDate.now()): Pair<Int, Int> {
        return archiveOldPasses(context, today) to purgeOldTrash(context, today)
    }
}
