<?php

namespace App\Console\Commands;

use App\Services\VaultTrashPurger;
use Illuminate\Console\Command;

class PurgeTrash extends Command
{
    protected $signature = 'mypass:purge-trash';

    protected $description = 'Elimina definitivamente los elementos con más de 30 días en la papelera.';

    public function handle(VaultTrashPurger $purger): int
    {
        $purged = $purger->purge(30);

        $this->info("Elementos eliminados de la papelera: {$purged}");

        return self::SUCCESS;
    }
}
