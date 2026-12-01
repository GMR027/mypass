<?php

namespace App\Services;

use App\Mail\TwoFactorResetMail;
use App\Models\TwoFactorResetToken;
use App\Models\User;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Mail;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;

class TwoFactorResetService
{
    private const TOKEN_TTL_MINUTES = 30;

    public function __construct(private AdminAuditLogger $audit) {}

    public function request(User $admin, User $target): void
    {
        if ($target->two_factor_confirmed_at === null) {
            throw ValidationException::withMessages([
                'two_factor' => __('Este usuario no tiene el segundo factor activado.'),
            ]);
        }

        $plain = Str::random(64);

        DB::transaction(function () use ($admin, $target, $plain): void {
            TwoFactorResetToken::query()
                ->where('user_id', $target->id)
                ->whereNull('used_at')
                ->update(['used_at' => now()]);

            TwoFactorResetToken::create([
                'user_id' => $target->id,
                'requested_by' => $admin->id,
                'token_hash' => hash('sha256', $plain),
                'expires_at' => now()->addMinutes(self::TOKEN_TTL_MINUTES),
            ]);
        });

        Mail::to($target->email)->send(new TwoFactorResetMail(
            $target,
            route('two-factor-reset.show', ['token' => $plain]),
        ));

        $this->audit->log($admin, 'user.two_factor_reset_requested', $target);
    }

    public function find(string $plain): ?TwoFactorResetToken
    {
        return TwoFactorResetToken::query()
            ->with('user')
            ->where('token_hash', hash('sha256', $plain))
            ->first();
    }

    public function consume(string $plain): User
    {
        [$user, $requestedBy] = DB::transaction(function () use ($plain): array {
            $token = TwoFactorResetToken::query()
                ->where('token_hash', hash('sha256', $plain))
                ->lockForUpdate()
                ->first();

            if ($token === null || ! $token->isUsable()) {
                throw ValidationException::withMessages([
                    'token' => __('Este enlace ya venció o fue usado. Pide uno nuevo al administrador.'),
                ]);
            }

            $user = $token->user;
            $requestedBy = $token->requestedBy;

            $user->forceFill([
                'two_factor_secret' => null,
                'two_factor_recovery_codes' => null,
                'two_factor_confirmed_at' => null,
                'remember_token' => null,
            ])->save();

            $user->tokens()->delete();
            DB::table('sessions')->where('user_id', $user->id)->delete();

            $token->forceFill(['used_at' => now()])->save();

            return [$user, $requestedBy];
        });

        if ($requestedBy instanceof User) {
            $this->audit->log($requestedBy, 'user.two_factor_reset_completed', $user);
        }

        AppNotifications::create($user, 'security_alert', [
            'message' => __('Tu segundo factor se desactivó. Vuelve a configurarlo en Seguridad.'),
        ]);

        return $user;
    }
}
