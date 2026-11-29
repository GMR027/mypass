<?php

namespace App\Services;

use App\Models\Blob;
use App\Models\VaultItem;
use Illuminate\Support\Facades\Storage;

class VaultTrashPurger
{
    public function purge(int $days = 30): int
    {
        $purged = 0;

        VaultItem::query()
            ->onlyTrashed()
            ->where('deleted_at', '<=', now()->subDays($days))
            ->orderBy('id')
            ->chunkById(100, function ($items) use (&$purged): void {
                foreach ($items as $item) {
                    $blobId = $item->blob_id;
                    $userId = $item->user_id;
                    $item->forceDelete();
                    $this->deleteBlobIfUnused($userId, $blobId);
                    $purged++;
                }
            });

        return $purged;
    }

    private function deleteBlobIfUnused(int $userId, ?string $blobId): void
    {
        if ($blobId === null) {
            return;
        }

        $referenced = VaultItem::withTrashed()
            ->where('user_id', $userId)
            ->where('blob_id', $blobId)
            ->exists();

        if ($referenced) {
            return;
        }

        $blob = Blob::query()->where('user_id', $userId)->find($blobId);
        if ($blob === null) {
            return;
        }

        Storage::disk('local')->delete($blob->path);
        $blob->delete();
    }
}
