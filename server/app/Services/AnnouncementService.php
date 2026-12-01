<?php

namespace App\Services;

use App\Models\Announcement;
use App\Models\User;
use App\Models\UserNotification;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Support\Str;

class AnnouncementService
{
    public function audienceQuery(string $audience): Builder
    {
        $query = User::query()
            ->whereNotNull('email_verified_at')
            ->whereNull('suspended_at');

        return match ($audience) {
            Announcement::AUDIENCE_ANDROID => $query->whereHas('devices', function (Builder $device): void {
                $device->whereNull('revoked_at')->where('platform', 'android');
            }),
            Announcement::AUDIENCE_WEB_PUSH => $query->whereHas('pushSubscriptions'),
            default => $query,
        };
    }

    public function audienceCount(string $audience): int
    {
        return $this->audienceQuery($audience)->count();
    }

    public function sendBatch(Announcement $announcement, int $limit = 100): int
    {
        if (! $announcement->isSendable()) {
            return 0;
        }

        $users = $this->audienceQuery($announcement->audience)
            ->where('id', '>', $announcement->last_user_id)
            ->where('id', '<=', $announcement->max_user_id)
            ->orderBy('id')
            ->limit(max(1, $limit))
            ->get();

        foreach ($users as $user) {
            $alreadySent = UserNotification::query()
                ->where('user_id', $user->id)
                ->where('type', 'announcement')
                ->where('data->announcement_id', $announcement->id)
                ->exists();

            if ($alreadySent) {
                $announcement->last_user_id = $user->id;

                continue;
            }

            [$title, $body] = $announcement->localizedContent($user->locale);
            $url = $announcement->url;

            try {
                AppNotifications::create($user, 'announcement', [
                    'announcement_id' => $announcement->id,
                    'title' => $title,
                    'body' => $body,
                    'url' => $url,
                ], $title, $body, $url);

                $announcement->sent_count++;
            } catch (\Throwable $error) {
                $announcement->failed_count++;
                $announcement->last_error = Str::limit($error->getMessage(), 500);
                report($error);
            }

            $announcement->last_user_id = $user->id;
        }

        if ($users->count() < max(1, $limit)) {
            $announcement->status = Announcement::STATUS_SENT;
            $announcement->sent_at = now();
        } else {
            $hasMore = $this->audienceQuery($announcement->audience)
                ->where('id', '>', $announcement->last_user_id)
                ->where('id', '<=', $announcement->max_user_id)
                ->exists();

            if ($hasMore) {
                $announcement->status = Announcement::STATUS_SENDING;
            } else {
                $announcement->status = Announcement::STATUS_SENT;
                $announcement->sent_at = now();
            }
        }

        $announcement->save();

        return $users->count();
    }
}
