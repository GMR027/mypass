<?php

namespace App\Console\Commands;

use App\Models\Announcement;
use App\Services\AnnouncementService;
use Illuminate\Console\Command;

class SendAnnouncements extends Command
{
    protected $signature = 'mypass:send-announcements {--limit=100 : Destinatarios por lote}';

    protected $description = 'Envía por lotes los avisos pendientes a la campana y Web Push';

    public function handle(AnnouncementService $service): int
    {
        $limit = max(1, (int) $this->option('limit'));

        $announcements = Announcement::query()
            ->whereIn('status', [Announcement::STATUS_QUEUED, Announcement::STATUS_SENDING])
            ->orderBy('id')
            ->get();

        if ($announcements->isEmpty()) {
            $this->info('No hay avisos pendientes.');

            return self::SUCCESS;
        }

        foreach ($announcements as $announcement) {
            $processed = $service->sendBatch($announcement, $limit);
            $announcement->refresh();

            $this->info(sprintf(
                'Aviso #%d: %d procesados, %d enviados, estado %s.',
                $announcement->id,
                $processed,
                $announcement->sent_count,
                $announcement->status,
            ));
        }

        return self::SUCCESS;
    }
}
