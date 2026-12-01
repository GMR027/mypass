<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\AdminAuditLog;
use App\Models\Device;
use App\Models\User;
use App\Models\VaultItem;
use App\Services\AdminAuditLogger;
use App\Services\TwoFactorResetService;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Password;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;
use Illuminate\View\View;
use Throwable;

class UserController extends Controller
{
    public function index(Request $request): View
    {
        $search = is_string($request->query('q')) ? trim($request->query('q')) : '';
        $filter = is_string($request->query('filter')) ? $request->query('filter') : '';
        $allowedFilters = ['unverified', 'no_vault', 'suspended', 'admins'];

        if (! in_array($filter, $allowedFilters, true)) {
            $filter = '';
        }

        $users = User::query()
            ->when($search !== '', function ($query) use ($search): void {
                $query->where(function ($nested) use ($search): void {
                    $nested->where('name', 'like', '%'.$search.'%')
                        ->orWhere('email', 'like', '%'.$search.'%');
                });
            })
            ->when($filter === 'unverified', fn ($query) => $query->whereNull('email_verified_at'))
            ->when($filter === 'no_vault', fn ($query) => $query->whereDoesntHave('keys'))
            ->when($filter === 'suspended', fn ($query) => $query->whereNotNull('suspended_at'))
            ->when($filter === 'admins', fn ($query) => $query->where('is_admin', true))
            ->withCount([
                'devices as active_devices_count' => fn ($query) => $query->whereNull('revoked_at'),
                'items as active_items_count' => fn ($query) => $query->whereNull('deleted_at'),
            ])
            ->withSum('blobs as storage_bytes', 'size')
            ->withExists('keys as has_vault')
            ->withExists(['keys as email_recovery_enabled' => fn ($query) => $query->whereNotNull('email_recovery_secret')])
            ->latest('id')
            ->paginate(25)
            ->withQueryString();

        return view('admin.users.index', [
            'users' => $users,
            'search' => $search,
            'filter' => $filter,
        ]);
    }

    public function show(User $user): View
    {
        $user->load(['devices' => fn ($query) => $query->orderByDesc('last_seen_at'), 'keys']);
        $user->loadCount([
            'devices as active_devices_count' => fn ($query) => $query->whereNull('revoked_at'),
            'items as active_items_count' => fn ($query) => $query->whereNull('deleted_at'),
            'contacts as contacts_count',
        ]);

        $itemCounts = $user->items()
            ->whereNull('deleted_at')
            ->selectRaw('type, count(*) as total')
            ->groupBy('type')
            ->pluck('total', 'type');

        $recentAudit = AdminAuditLog::query()
            ->with('admin')
            ->where('target_user_id', $user->id)
            ->latest('id')
            ->limit(10)
            ->get();

        return view('admin.users.show', [
            'user' => $user,
            'hasVault' => $user->keys !== null,
            'emailRecoveryEnabled' => $user->keys?->emailRecoveryEnabled() ?? false,
            'storageBytes' => (int) $user->blobs()->sum('size'),
            'itemCounts' => $itemCounts,
            'itemTypes' => VaultItem::TYPES,
            'recentAudit' => $recentAudit,
            'isSelf' => auth()->id() === $user->id,
        ]);
    }

    public function resendVerification(User $user, AdminAuditLogger $audit): RedirectResponse
    {
        if ($user->hasVerifiedEmail()) {
            return back()->withErrors(['user' => __('Esa cuenta ya tiene el correo verificado.')]);
        }

        $user->sendEmailVerificationNotification();
        $audit->log(auth()->user(), 'user.verification_resent', $user);

        return back()->with('status', __('Correo de verificación reenviado.'));
    }

    public function sendPasswordReset(User $user, AdminAuditLogger $audit): RedirectResponse
    {
        $status = Password::broker()->sendResetLink(['email' => $user->email]);
        $audit->log(auth()->user(), 'user.password_reset_sent', $user, ['status' => $status]);

        if ($status === Password::RESET_LINK_SENT) {
            return back()->with('status', __('Enlace de restablecimiento enviado.'));
        }

        return back()->withErrors(['user' => __($status)]);
    }

    public function requestTwoFactorReset(
        User $user,
        TwoFactorResetService $service,
        AdminAuditLogger $audit,
    ): RedirectResponse {
        try {
            $service->request(auth()->user(), $user);
        } catch (ValidationException $exception) {
            throw $exception;
        } catch (Throwable $error) {
            report($error);
            $audit->log(auth()->user(), 'user.two_factor_reset_failed', $user, [
                'error' => Str::limit($error->getMessage(), 300),
            ]);

            return back()->withErrors(['two_factor' => __('No se pudo enviar el correo. Intenta de nuevo.')]);
        }

        return back()->with('status', __('Enviamos al usuario un enlace para desactivar su segundo factor.'));
    }

    public function revokeSessions(User $user, AdminAuditLogger $audit): RedirectResponse
    {
        $user->tokens()->delete();
        DB::table('sessions')->where('user_id', $user->id)->delete();
        $user->forceFill(['remember_token' => null])->save();

        $audit->log(auth()->user(), 'user.sessions_revoked', $user);

        return back()->with('status', __('Sesiones y tokens cerrados.'));
    }

    public function revokeDevice(User $user, Device $device, AdminAuditLogger $audit): RedirectResponse
    {
        abort_unless($device->user_id === $user->id, 404);

        $device->forceFill(['revoked_at' => now()])->save();

        $audit->log(auth()->user(), 'user.device_revoked', $user, [
            'device' => $device->name,
            'platform' => $device->platform,
        ]);

        return back()->with('status', __('Dispositivo revocado.'));
    }

    public function suspend(Request $request, User $user, AdminAuditLogger $audit): RedirectResponse
    {
        $data = $request->validate([
            'reason' => ['required', 'string', 'max:500'],
        ]);

        if ($user->id === auth()->id()) {
            return back()->withErrors(['user' => __('No puedes suspender tu propia cuenta.')]);
        }

        if ($user->isAdmin()) {
            return back()->withErrors(['user' => __('No puedes suspender a otro administrador.')]);
        }

        if ($user->isSuspended()) {
            return back()->withErrors(['user' => __('La cuenta ya está suspendida.')]);
        }

        $user->forceFill(['suspended_at' => now()])->save();
        $user->tokens()->delete();
        DB::table('sessions')->where('user_id', $user->id)->delete();
        $user->forceFill(['remember_token' => null])->save();

        $audit->log(auth()->user(), 'user.suspended', $user, ['reason' => $data['reason']]);

        return back()->with('status', __('Cuenta suspendida.'));
    }

    public function reactivate(User $user, AdminAuditLogger $audit): RedirectResponse
    {
        if (! $user->isSuspended()) {
            return back()->withErrors(['user' => __('La cuenta no está suspendida.')]);
        }

        $user->forceFill(['suspended_at' => null])->save();
        $audit->log(auth()->user(), 'user.reactivated', $user);

        return back()->with('status', __('Cuenta reactivada.'));
    }
}
