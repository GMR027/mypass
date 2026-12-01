<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class Announcement extends Model
{
    public const AUDIENCE_ALL = 'all';

    public const AUDIENCE_ANDROID = 'android';

    public const AUDIENCE_WEB_PUSH = 'web_push';

    public const AUDIENCES = [
        self::AUDIENCE_ALL,
        self::AUDIENCE_ANDROID,
        self::AUDIENCE_WEB_PUSH,
    ];

    public const STATUS_QUEUED = 'queued';

    public const STATUS_SENDING = 'sending';

    public const STATUS_SENT = 'sent';

    public const STATUS_CANCELLED = 'cancelled';

    protected $fillable = [
        'admin_id',
        'title_es',
        'body_es',
        'title_en',
        'body_en',
        'url',
        'audience',
        'status',
        'audience_count',
        'sent_count',
        'failed_count',
        'last_user_id',
        'max_user_id',
        'last_error',
        'sent_at',
    ];

    protected function casts(): array
    {
        return [
            'audience_count' => 'integer',
            'sent_count' => 'integer',
            'failed_count' => 'integer',
            'last_user_id' => 'integer',
            'max_user_id' => 'integer',
            'sent_at' => 'datetime',
        ];
    }

    public function admin(): BelongsTo
    {
        return $this->belongsTo(User::class, 'admin_id');
    }

    public function isSendable(): bool
    {
        return in_array($this->status, [self::STATUS_QUEUED, self::STATUS_SENDING], true);
    }

    public function isCancellable(): bool
    {
        return $this->isSendable();
    }

    /**
     * @return array{0:string,1:string}
     */
    public function localizedContent(?string $locale): array
    {
        $english = str_starts_with((string) $locale, 'en');

        return [
            $english ? $this->title_en : $this->title_es,
            $english ? $this->body_en : $this->body_es,
        ];
    }
}
