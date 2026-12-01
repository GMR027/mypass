<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Announcement;
use App\Models\Blob;
use App\Models\User;
use App\Models\VaultItem;
use Illuminate\View\View;

class DashboardController extends Controller
{
    public function index(): View
    {
        $since = now()->subDays(30);

        $recentUsers = User::query()
            ->withExists('keys as has_vault')
            ->withSum('blobs as storage_bytes', 'size')
            ->latest('id')
            ->limit(8)
            ->get();

        $recentAnnouncements = Announcement::query()
            ->with('admin')
            ->latest('id')
            ->limit(5)
            ->get();

        $statusLabels = [
            Announcement::STATUS_QUEUED => __('En cola'),
            Announcement::STATUS_SENDING => __('Enviando'),
            Announcement::STATUS_SENT => __('Enviado'),
            Announcement::STATUS_CANCELLED => __('Cancelado'),
        ];

        return view('admin.dashboard', [
            'totalUsers' => User::query()->count(),
            'verifiedUsers' => User::query()->whereNotNull('email_verified_at')->count(),
            'newUsers' => User::query()->where('created_at', '>=', $since)->count(),
            'activeUsers' => User::query()->where('last_active_at', '>=', $since)->count(),
            'suspendedUsers' => User::query()->whereNotNull('suspended_at')->count(),
            'adminUsers' => User::query()->where('is_admin', true)->count(),
            'storageBytes' => (int) Blob::query()->sum('size'),
            'itemCount' => VaultItem::query()->whereNull('deleted_at')->count(),
            'sentAnnouncements' => Announcement::query()->where('status', Announcement::STATUS_SENT)->count(),
            'recentUsers' => $recentUsers,
            'recentAnnouncements' => $recentAnnouncements,
            'statusLabels' => $statusLabels,
        ]);
    }
}
