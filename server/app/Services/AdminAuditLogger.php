<?php

namespace App\Services;

use App\Models\AdminAuditLog;
use App\Models\User;
use Illuminate\Http\Request;

class AdminAuditLogger
{
    /**
     * @param  array<string, mixed>  $metadata
     */
    public function log(User $admin, string $action, ?User $target = null, array $metadata = []): AdminAuditLog
    {
        return AdminAuditLog::create([
            'admin_id' => $admin->id,
            'target_user_id' => $target?->id,
            'action' => $action,
            'metadata' => $metadata === [] ? null : $metadata,
            'ip_hash' => $this->ipHash(request()),
            'created_at' => now(),
        ]);
    }

    private function ipHash(?Request $request): ?string
    {
        if (! $request instanceof Request || $request->ip() === null) {
            return null;
        }

        return hash_hmac('sha256', $request->ip(), (string) config('app.key'));
    }
}
