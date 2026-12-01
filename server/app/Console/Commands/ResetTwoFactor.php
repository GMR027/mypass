<?php

namespace App\Console\Commands;

use App\Models\TwoFactorResetToken;
use App\Models\User;
use App\Services\AuditLogger;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\DB;

class ResetTwoFactor extends Command
{
    protected $signature = 'mypass:user:reset-2fa
                            {email : Correo de la cuenta}
                            {--force : No pedir confirmación}';

    protected $description = 'Desactiva el segundo factor de una cuenta desde la consola';

    public function handle(AuditLogger $audit): int
    {
        $email = strtolower(trim((string) $this->argument('email')));
        $user = User::query()->where('email', $email)->first();

        if ($user === null) {
            $this->error("No existe una cuenta con el correo {$email}.");

            return self::FAILURE;
        }

        if ($user->two_factor_confirmed_at === null) {
            $this->warn('Esa cuenta no tiene el segundo factor activado.');

            return self::SUCCESS;
        }

        if (! $this->option('force') && ! $this->confirm("¿Desactivar el segundo factor de {$user->email}?", false)) {
            $this->info('Sin cambios.');

            return self::SUCCESS;
        }

        $user->forceFill([
            'two_factor_secret' => null,
            'two_factor_recovery_codes' => null,
            'two_factor_confirmed_at' => null,
            'remember_token' => null,
        ])->save();

        $user->tokens()->delete();
        DB::table('sessions')->where('user_id', $user->id)->delete();

        TwoFactorResetToken::query()
            ->where('user_id', $user->id)
            ->whereNull('used_at')
            ->update(['used_at' => now()]);

        $audit->log($user, 'two_factor_reset_cli');
        $this->info("Segundo factor desactivado para {$user->email}.");

        return self::SUCCESS;
    }
}
