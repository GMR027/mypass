<?php

namespace App\Console\Commands;

use App\Models\User;
use Illuminate\Console\Command;

class BackfillLastActive extends Command
{
    protected $signature = 'mypass:backfill-last-active';

    protected $description = 'Rellena last_active_at con la última señal disponible de cada cuenta';

    public function handle(): int
    {
        $updated = 0;

        User::query()
            ->orderBy('id')
            ->chunkById(200, function ($users) use (&$updated): void {
                foreach ($users as $user) {
                    $candidates = array_filter([
                        $user->devices()->max('last_seen_at'),
                        $user->auditEvents()->max('created_at'),
                        $user->updated_at?->toDateTimeString(),
                    ]);

                    if ($candidates === []) {
                        continue;
                    }

                    $user->forceFill(['last_active_at' => max($candidates)])->saveQuietly();
                    $updated++;
                }
            });

        $this->info("Cuentas actualizadas: {$updated}");

        return self::SUCCESS;
    }
}
