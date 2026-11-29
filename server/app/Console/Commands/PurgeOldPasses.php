<?php

namespace App\Console\Commands;

use App\Models\VaultItem;
use Illuminate\Console\Command;

class PurgeOldPasses extends Command
{
    protected $signature = 'mypass:purge-old-passes';

    protected $description = 'Mueve a la papelera los pases vencidos hace más de 6 meses.';

    public function handle(): int
    {
        $cutoff = now()->subMonthsNoOverflow(6)->endOfDay();
        $archived = 0;

        VaultItem::query()
            ->whereIn('type', VaultItem::PASS_TYPES)
            ->whereNull('deleted_at')
            ->where('state', '!=', 'transferred')
            ->whereNotNull('expires_at')
            ->where('expires_at', '<=', $cutoff)
            ->orderBy('id')
            ->chunkById(100, function ($items) use (&$archived): void {
                foreach ($items as $item) {
                    $item->delete();
                    $archived++;
                }
            });

        $this->info("Pases antiguos movidos a la papelera: {$archived}");

        return self::SUCCESS;
    }
}
